package com.fireflytech.core.common.explosion;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/**
 * Faithful port of the old {@code ExplosionNukeRayBatched}.
 *
 * <p>Two phases, exactly like 1.7.10:</p>
 * <ol>
 *   <li><b>collect</b> — {@code collectTip(count)} walks {@code count} generalized spiral points.
 *       Each point casts one ray from the blast centre; the ray spends its {@code strength} budget
 *       on every block it meets ({@code res -= pow(resistance, 7.5 - fac)}) and caches the last
 *       block it could still destroy as that ray's tip, filed under every chunk the ray touched.
 *       No blocks are changed in this phase.</li>
 *   <li><b>destroy</b> — once all rays are collected, {@code processChunk()} removes the debris of
 *       the nearest chunk first (Manhattan chunk distance), then the next one, until the per-tick
 *       millisecond budget runs out. Each chunk's rays are re-marched and every non-air block on
 *       the way to the tip is set to air; the tip itself uses flag 3, the rest flag 2.</li>
 * </ol>
 *
 * <p><b>Streaming mode (2026-11-16, 分析/439).</b> {@link #streaming} keeps the same rays, the same
 * tips and the same removed-block set, but removes the blocks <i>while</i> the spiral is still
 * being traced, so the crater grows from the first tick instead of appearing after the whole cache
 * is built. That is the fallback for blasts too large for the parallel collector's full-area
 * snapshots (the full Tsar, R=500, ~7.9M rays). Tracing must still see the pre-blast terrain, so
 * every section that loses its first block is captured into an immutable {@link SubChunkSnapshot}
 * before that write; later rays read the captured state. This is the same snapshot the parallel
 * collector uses, just lazy and per touched section instead of a full-area copy (a full R=500
 * snapshot would be ~1&nbsp;GB).</p>
 *
 * <p>Quirks preserved on purpose: the local {@code length = ceil(strength)} shadows the ray cap in
 * the {@code fac} formula (craters end up deeper than a unit-strength formula would), liquids never
 * spend strength, sandstone behaves like stone and obsidian like three stones, and every qualifying
 * step allocates a fresh tip object even though only the last one survives.</p>
 */
final class LegacyNukeRay extends NukeRay {

    /** Old {@code ExplosionNukeRayBatched.FloatTriplet}: the cached tip of one ray. */
    private static final class Tip {
        final float x;
        final float y;
        final float z;

        Tip(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private final ServerLevel level;
    private final int posX;
    private final int posY;
    private final int posZ;
    /** Old {@code strength}: the resistance budget of one ray (2 × blast radius). */
    private final int strength;
    /** Old {@code this.length}: how far a ray may march (= blast radius). */
    private final int length;
    /** Old local {@code length = ceil(strength)}: the {@code fac} denominator (2 × radius). */
    private final int localLength;

    private final HashMap<Long, List<Tip>> perChunk = new HashMap<>();
    private final ArrayList<Long> orderedChunks = new ArrayList<>();
    private int orderedIndex;

    private final int gspNumMax;
    private int gspNum = 1;
    private double gspX = Math.PI;
    private double gspY;
    private boolean collectComplete;

    // --- streaming mode (full-Tsar fallback) ----------------------------------
    private final boolean streaming;
    private final int minBuildHeight;
    private final int sectionCount;
    /** Original terrain of every section that lost a block, captured on its first write. */
    private final Long2ObjectOpenHashMap<SubChunkSnapshot> originals = new Long2ObjectOpenHashMap<>();
    /** Positions traced but not yet set to air, in trace order (deduplicated by {@link #queued}). */
    private final LongArrayList pendingBlocks = new LongArrayList();
    /** The last block of every traced ray: written with flag 3 like the old {@code handleTip}. */
    private final LongArrayList pendingTips = new LongArrayList();
    private final LongOpenHashSet queued = new LongOpenHashSet();
    private int pendingIndex;
    private int pendingTipIndex;
    /** Chunk columns that lost blocks (diagnostics; the batched path counts chunk passes). */
    private final LongOpenHashSet streamedChunks = new LongOpenHashSet();

    // Diagnostics for the performance log.
    private int raysCollected;
    private int collectTicks;
    private long collectNanos;
    private int destroyTicks;
    private long destroyNanos;
    private long maxDestroyTickNanos;
    private int chunksProcessed;
    private int blocksRemoved;

    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    LegacyNukeRay(ServerLevel level, int x, int y, int z, int strength, int length) {
        this(level, x, y, z, strength, length, false);
    }

    /**
     * Streaming variant: identical rays and tips, but blocks are removed while the spiral is
     * still being traced. Used when the parallel collector cannot afford a full-area snapshot
     * (the scheduler picks this above {@code LegacyNukeRayParallel.MAX_RAYS}).
     */
    static LegacyNukeRay streaming(ServerLevel level, int x, int y, int z, int strength,
                                   int length) {
        return new LegacyNukeRay(level, x, y, z, strength, length, true);
    }

    private LegacyNukeRay(ServerLevel level, int x, int y, int z, int strength, int length,
                          boolean streaming) {
        this.level = level;
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.strength = strength;
        this.length = length;
        this.localLength = (int) Math.ceil((double) strength);
        this.gspNumMax = (int) (2.5D * Math.PI * Math.pow(this.strength, 2));
        this.streaming = streaming;
        this.minBuildHeight = level.getMinBuildHeight();
        this.sectionCount = level.getSectionsCount();
    }

    /**
     * Old {@code collectTip(int count)}: processes at most {@code count} spiral points and caches
     * their tips. No time limit — the old {@code cacheChunksTick} ignored its millisecond argument.
     */
    void collectTick(int count) {
        if (collectComplete) return;
        long start = System.nanoTime();
        int amountProcessed = 0;

        while (gspNumMax >= gspNum) {
            double dx = Math.sin(gspX) * Math.cos(gspY);
            double dz = Math.sin(gspX) * Math.sin(gspY);
            double dy = Math.cos(gspX);

            float res = strength;
            Tip lastPos = null;
            // Streaming never builds the tip cache: a full Tsar would cache ~8M tips into ~10
            // per-chunk lists (~1 GB). It queues the removed positions instead.
            HashSet<Long> chunkCoords = streaming ? null : new HashSet<>();
            // Streaming holds the most recent removable block: it is the ray's tip, and the old
            // destroy loop marches only up to the tip's float distance (which can round to less
            // than the tip's own step). Earlier blocks are queued as soon as the next one wins.
            long heldPos = 0L;
            int heldIndex = 0;
            float heldX = 0.0F;
            float heldY = 0.0F;
            float heldZ = 0.0F;
            boolean hasHeld = false;

            for (int i = 0; i < localLength; i++) {
                if (i > length) break;

                float x0 = (float) (posX + dx * i);
                float y0 = (float) (posY + dy * i);
                float z0 = (float) (posZ + dz * i);

                int iX = Mth.floor(x0);
                int iY = Mth.floor(y0);
                int iZ = Mth.floor(z0);

                double fac = 100.0D - (double) i / (double) localLength * 100.0D;
                fac *= 0.07D;

                BlockState state;
                SubChunkSnapshot snapshot = null;
                if (streaming) {
                    // Captured sections return the terrain from before the first write, so the
                    // streaming pass sees exactly what the cache-everything pass would.
                    snapshot = capturedAt(iX, iY, iZ);
                    state = snapshot != null
                        ? snapshot.get(iX & 15, iY & 15, iZ & 15)
                        : level.getBlockState(cursor.set(iX, iY, iZ));
                } else {
                    state = level.getBlockState(cursor.set(iX, iY, iZ));
                }

                // Old: liquids never subtract resistance (rays tunnel through water).
                if (!(state.getBlock() instanceof LiquidBlock)) {
                    float resistance = streaming
                        ? resistanceAt(state, iX, iY, iZ, snapshot)
                        : masqueradeResistance(state);
                    res -= (float) Math.pow(resistance, 7.5D - fac);
                }

                if (res > 0.0F && !state.isAir()) {
                    if (streaming) {
                        // The old engine deduplicated a chunk pass with a HashSet; the whole
                        // stream needs the same, or the shared blocks near the origin would be
                        // queued once per ray (7.9M times for the full Tsar).
                        if (hasHeld) enqueue(heldPos);
                        heldPos = BlockPos.asLong(iX, iY, iZ);
                        heldIndex = i;
                        heldX = x0;
                        heldY = y0;
                        heldZ = z0;
                        hasHeld = true;
                    } else {
                        // Old allocated one FloatTriplet per passing block and kept only the last.
                        lastPos = new Tip(x0, y0, z0);
                        chunkCoords.add(ChunkPos.asLong(iX >> 4, iZ >> 4));
                    }
                }

                if (res <= 0.0F || i + 1 >= length || i == localLength - 1) break;
            }

            if (streaming) {
                if (hasHeld && heldIndex < tipDistance(heldX, heldY, heldZ)) {
                    enqueue(heldPos);
                    pendingTips.add(heldPos);
                }
            } else {
                for (long key : chunkCoords) {
                    // Old adds the same tip object to every chunk the ray touched.
                    perChunk.computeIfAbsent(key, k -> new ArrayList<>()).add(lastPos);
                }
            }

            generateGspUp();
            raysCollected++;
            amountProcessed++;
            if (amountProcessed >= count) {
                collectTicks++;
                collectNanos += System.nanoTime() - start;
                return;
            }
        }

        if (!streaming) {
            orderedChunks.addAll(perChunk.keySet());
            orderedChunks.sort(Comparator.comparingInt(this::chunkDistance));
        }
        collectComplete = true;
        collectTicks++;
        collectNanos += System.nanoTime() - start;
    }

    /**
     * Old {@code destructionTick(int time)}: removes whole chunks until the deadline passes. The
     * deadline is only checked between chunks, exactly like the old loop. In streaming mode the
     * blocks traced so far are removed instead, under the same millisecond budget.
     */
    void destroyTick(long deadlineNanos) {
        if (!streaming && !collectComplete) return;
        long start = System.nanoTime();
        if (streaming) {
            applyPending(deadlineNanos);
        } else {
            while (orderedIndex < orderedChunks.size() && System.nanoTime() < deadlineNanos) {
                processChunk();
            }
        }
        long elapsed = System.nanoTime() - start;
        destroyTicks++;
        destroyNanos += elapsed;
        if (elapsed > maxDestroyTickNanos) maxDestroyTickNanos = elapsed;
    }

    // --- streaming removal -----------------------------------------------------

    /**
     * Applies the traced blocks under the tick budget. Tips are written first so they keep the old
     * flag-3 ({@code handleTip}) neighbour update; the plain copies then find air and do nothing.
     */
    private void applyPending(long deadlineNanos) {
        while (pendingTipIndex < pendingTips.size() && System.nanoTime() < deadlineNanos) {
            apply(pendingTips.getLong(pendingTipIndex++), true);
        }
        while (pendingIndex < pendingBlocks.size() && System.nanoTime() < deadlineNanos) {
            apply(pendingBlocks.getLong(pendingIndex++), false);
        }
        if (pendingIndex >= pendingBlocks.size() && pendingTipIndex >= pendingTips.size()) {
            if (!pendingBlocks.isEmpty()) {
                pendingBlocks.clear();
                pendingIndex = 0;
            }
            if (!pendingTips.isEmpty()) {
                pendingTips.clear();
                pendingTipIndex = 0;
            }
        }
    }

    private void apply(long packed, boolean tip) {
        int x = BlockPos.getX(packed);
        int y = BlockPos.getY(packed);
        int z = BlockPos.getZ(packed);

        // Capture the untouched section before the first write into it: later rays read this copy,
        // so the streaming crater matches the cache-everything crater exactly.
        int sectionY = (y - minBuildHeight) >> 4;
        if (sectionY >= 0 && sectionY < sectionCount) {
            long key = pack(x >> 4, sectionY, z >> 4);
            if (!originals.containsKey(key)) {
                originals.put(key, SubChunkSnapshot.capture(level, x >> 4, z >> 4, sectionY));
            }
        }

        cursor.set(x, y, z);
        // A block may be queued by several rays; only the write that sees a solid block counts.
        if (!level.getBlockState(cursor).isAir()) {
            blocksRemoved++;
        }
        level.setBlock(cursor, Blocks.AIR.defaultBlockState(), tip ? 3 : 2);
    }

    /** Queues a block once; the old engine deduplicated each chunk pass the same way. */
    private void enqueue(long packed) {
        if (queued.add(packed)) {
            pendingBlocks.add(packed);
            streamedChunks.add(ChunkPos.asLong(
                BlockPos.getX(packed) >> 4, BlockPos.getZ(packed) >> 4));
        }
    }

    /** Old destroy {@code vec.lengthVector()}: float distance from the centre to the tip. */
    private double tipDistance(float x, float y, float z) {
        double dx = x - posX;
        double dy = y - posY;
        double dz = z - posZ;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Captured pre-blast section at this position, or null when it was never written. */
    private SubChunkSnapshot capturedAt(int x, int y, int z) {
        int sectionY = (y - minBuildHeight) >> 4;
        if (sectionY < 0 || sectionY >= sectionCount) return null;
        return originals.get(pack(x >> 4, sectionY, z >> 4));
    }

    private float resistanceAt(BlockState state, int x, int y, int z,
                               SubChunkSnapshot snapshot) {
        if (state.is(Blocks.SANDSTONE)) return 6.0F;
        if (state.is(Blocks.OBSIDIAN)) return 18.0F;
        if (snapshot != null) return snapshot.resistanceAt(x & 15, y & 15, z & 15);
        return state.getExplosionResistance(level, cursor.set(x, y, z), null);
    }

    /** Old {@code processChunk()}: destroys everything on this chunk's ray segments. */
    private void processChunk() {
        long coord = orderedChunks.get(orderedIndex);
        List<Tip> list = perChunk.get(coord);
        HashSet<BlockPos> toRem = new HashSet<>();
        HashSet<BlockPos> toRemTips = new HashSet<>();
        int chunkX = ChunkPos.getX(coord);
        int chunkZ = ChunkPos.getZ(coord);

        // Old jump-ahead: skip the part of each ray that is obviously not in this chunk.
        int enter = (int) (Math.min(Math.abs(posX - (chunkX << 4)),
            Math.abs(posZ - (chunkZ << 4)))) - 16;
        enter = Math.max(enter, 0);

        if (list != null) {
            for (Tip triplet : list) {
                float x = triplet.x;
                float y = triplet.y;
                float z = triplet.z;

                double vecX = x - posX;
                double vecY = y - posY;
                double vecZ = z - posZ;
                double vecLength = Math.sqrt(vecX * vecX + vecY * vecY + vecZ * vecZ);
                if (vecLength < 1.0E-9D) continue;

                double pX = vecX / vecLength;
                double pY = vecY / vecLength;
                double pZ = vecZ / vecLength;

                int tipX = Mth.floor(x);
                int tipY = Mth.floor(y);
                int tipZ = Mth.floor(z);

                boolean inChunk = false;
                for (int i = enter; i < vecLength; i++) {
                    int x0 = Mth.floor(posX + pX * i);
                    int y0 = Mth.floor(posY + pY * i);
                    int z0 = Mth.floor(posZ + pZ * i);

                    if (x0 >> 4 != chunkX || z0 >> 4 != chunkZ) {
                        if (inChunk) break;
                        continue;
                    }
                    inChunk = true;

                    if (!level.getBlockState(cursor.set(x0, y0, z0)).isAir()) {
                        BlockPos pos = new BlockPos(x0, y0, z0);
                        if (x0 == tipX && y0 == tipY && z0 == tipZ) toRemTips.add(pos);
                        toRem.add(pos);
                    }
                }
            }
        }

        for (BlockPos pos : toRem) {
            blocksRemoved++;
            // Old handleTip uses flag 3 (neighbour update), every other block flag 2.
            if (toRemTips.contains(pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            } else {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }

        perChunk.remove(coord);
        orderedIndex++;
        chunksProcessed++;
    }

    /** Old {@code masqueradeResistance}. Stone resistance is 6 in 1.20.1. */
    private float masqueradeResistance(BlockState state) {
        if (state.is(Blocks.SANDSTONE)) return 6.0F;
        if (state.is(Blocks.OBSIDIAN)) return 18.0F;
        return state.getExplosionResistance(level, cursor, null);
    }

    /** Old {@code generateGspUp}: one step of the generalized golden spiral. */
    private void generateGspUp() {
        if (gspNum < gspNumMax) {
            int k = gspNum + 1;
            double hk = -1.0D + 2.0D * (k - 1.0D) / (gspNumMax - 1.0D);
            gspX = Math.acos(Mth.clamp(hk, -1.0D, 1.0D));
            double ring = Math.sqrt(1.0D - hk * hk);
            if (ring > 1.0E-9D) {
                gspY = (gspY + 3.6D / Math.sqrt(gspNumMax) / ring) % (Math.PI * 2.0D);
            }
        } else {
            gspX = 0.0D;
            gspY = 0.0D;
        }
        gspNum++;
    }

    private int chunkDistance(long key) {
        int chunkX = ChunkPos.getX(key);
        int chunkZ = ChunkPos.getZ(key);
        return Math.abs((posX >> 4) - chunkX) + Math.abs((posZ >> 4) - chunkZ);
    }

    /** Section key packing, same layout as the parallel collector (26/10/26 bits). */
    private static long pack(int chunkX, int sectionY, int chunkZ) {
        return ((long) (sectionY & 0x3FF) << 52)
            | (((long) chunkX & 0x3FFFFFF) << 26)
            | ((long) chunkZ & 0x3FFFFFF);
    }

    boolean isComplete() {
        if (streaming) {
            return collectComplete && pendingIndex >= pendingBlocks.size()
                && pendingTipIndex >= pendingTips.size();
        }
        return collectComplete && orderedIndex >= orderedChunks.size();
    }

    /** Debug/selftest: whether the tip cache is final. */
    boolean collectionComplete() {
        return collectComplete;
    }

    /**
     * Debug/selftest: sorted multiset of tip hashes, comparable across collectors. The streaming
     * variant does not keep a tip cache (that is the point of it), so the agreement check must
     * keep using the cache-everything constructor.
     */
    long[] debugTipHashes() {
        if (streaming) return new long[0];
        ArrayList<Long> hashes = new ArrayList<>();
        for (List<Tip> list : perChunk.values()) {
            for (Tip tip : list) {
                long hash = Float.floatToIntBits(tip.x);
                hash = hash * 31 + Float.floatToIntBits(tip.y);
                hash = hash * 31 + Float.floatToIntBits(tip.z);
                hashes.add(hash);
            }
        }
        long[] values = new long[hashes.size()];
        for (int i = 0; i < values.length; i++) values[i] = hashes.get(i);
        Arrays.sort(values);
        return values;
    }

    void cancel() {
        perChunk.clear();
        orderedChunks.clear();
        orderedIndex = 0;
        collectComplete = true;
        originals.clear();
        pendingBlocks.clear();
        pendingTips.clear();
        queued.clear();
        streamedChunks.clear();
        pendingIndex = 0;
        pendingTipIndex = 0;
    }

    // --- diagnostics ----------------------------------------------------------

    int raysCollected() {
        return raysCollected;
    }

    int raysTotal() {
        return gspNumMax;
    }

    int chunksProcessed() {
        return streaming ? streamedChunks.size() : chunksProcessed;
    }

    int chunksPlanned() {
        return orderedChunks.size();
    }

    int blocksRemoved() {
        return blocksRemoved;
    }

    int collectTicks() {
        return collectTicks;
    }

    long collectNanos() {
        return collectNanos;
    }

    int destroyTicks() {
        return destroyTicks;
    }

    long destroyNanos() {
        return destroyNanos;
    }

    long maxDestroyTickNanos() {
        return maxDestroyTickNanos;
    }

    @Override
    String traceStats() {
        if (!streaming) return "";
        return "streamSections=" + originals.size()
            + " pending=" + (pendingBlocks.size() - pendingIndex)
            + "/" + (pendingTips.size() - pendingTipIndex)
            + " queue=" + queued.size();
    }

    @Override
    public long snapshotNanos() {
        return 0L;
    }

    @Override
    public long traceNanos() {
        return 0L;
    }
}
