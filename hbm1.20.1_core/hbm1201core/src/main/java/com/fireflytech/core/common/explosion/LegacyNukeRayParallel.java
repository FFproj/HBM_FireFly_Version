package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.logging.LogUtils;
import com.fireflytech.core.common.config.Config;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Worker-threaded collection, structured after the old {@code ExplosionNukeRayParallelized}:
 * the server thread copies 16³ block snapshots under a millisecond budget, a work-stealing pool
 * traces the server's generalized spiral rays against those snapshots, and the server thread
 * removes the cached chunks nearest-first exactly like {@link LegacyNukeRay}.
 *
 * <p><b>Streaming crater (2026-11-15).</b> The old engine cached every ray before it removed a
 * single block, so a radius-200 blast showed nothing for the whole collection phase. Here the
 * workers publish their tips every {@link #PUBLISH_RAYS} rays, and each tick the server thread
 * merges the new tips and removes the nearest chunks that have tips — while the remaining rays
 * are still being traced. The final crater is identical (the tips are computed against immutable
 * snapshots, never against the already-damaged world); only the order of the air writes changes,
 * which is what makes the crater grow visibly instead of appearing all at once.</p>
 *
 * <p>Rays, tips and the resistance budget are identical to the batched engine (same spiral, same
 * "add the tip to every chunk the ray crossed" rule), so switching this on changes only where the
 * CPU time is spent, not the crater. 1.7.10 let the old workers read chunks directly; 1.20.1
 * chunks are not thread-safe, hence the snapshot phase. Snapshots are immutable once published
 * through the concurrent map.</p>
 */
final class LegacyNukeRayParallel extends NukeRay {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Guard used by the scheduler: above this the full-area snapshots (plus the 3×8-byte direction
     * table) no longer fit comfortably in memory (R=500 would need ~1 GB of sections). Larger
     * blasts fall back to {@link LegacyNukeRay#streaming}, which keeps the same rays without the
     * snapshot or the tip cache.
     */
    static final int MAX_RAYS = 4_000_000;

    /** Margin (blocks) when choosing sections to snapshot; rays round differently by a block. */
    private static final int SNAPSHOT_MARGIN = 16;

    /**
     * Rays a worker traces before handing its tips to the server thread. Small enough that the
     * first crater blocks appear almost immediately, large enough that the per-batch hash maps
     * stay negligible.
     */
    private static final int PUBLISH_RAYS = 1024;

    /** Old {@code ExplosionNukeRayBatched.FloatTriplet}: the cached tip of one ray. */
    private static final class Tip {
        float x;
        float y;
        float z;

        void set(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    /** Tips traced by one worker since its last publish; owned by the server thread after poll. */
    private static final class TipBatch {
        final HashMap<Long, ArrayList<Tip>> byChunk;

        TipBatch(HashMap<Long, ArrayList<Tip>> byChunk) {
            this.byChunk = byChunk;
        }
    }

    /** Tips of one chunk that have not been applied yet. */
    private static final class ChunkTips {
        final ArrayList<Tip> tips = new ArrayList<>();
    }

    private final ServerLevel level;
    private final int posX;
    private final int posY;
    private final int posZ;
    private final int strength;
    private final int length;
    private final int localLength;
    private final int gspNumMax;
    private final int minBuildHeight;
    private final int sectionCount;

    // --- directions (same spiral sequence as the batched engine) ---------------
    private final double[] dirX;
    private final double[] dirY;
    private final double[] dirZ;
    private int dirCursor;
    private int gspNum = 1;
    private double gspX = Math.PI;
    private double gspY;
    private boolean directionsReady;

    // --- snapshots -------------------------------------------------------------
    private final ArrayList<Long> subChunks;
    private int subChunkCursor;
    private final ConcurrentHashMap<Long, SubChunkSnapshot> snapshots = new ConcurrentHashMap<>();
    private boolean snapshotsReady;
    private long snapshotNanos;

    // --- workers ---------------------------------------------------------------
    private ExecutorService pool;
    private final AtomicInteger taskIndex = new AtomicInteger();
    private final AtomicInteger workersDone = new AtomicInteger();
    private int workerCount;
    private boolean workersStarted;
    private long traceStartNanos;
    private long traceNanos;

    // --- streaming crater ------------------------------------------------------
    /** Batches published by the workers, drained by the server thread in {@link #destroyTick}. */
    private final ConcurrentLinkedQueue<TipBatch> batches = new ConcurrentLinkedQueue<>();
    /** Server thread only: tips per chunk that still have to be applied. */
    private final HashMap<Long, ChunkTips> chunkTips = new HashMap<>();
    /** Server thread only: chunks with pending tips, nearest first. */
    private final PriorityQueue<Long> pendingChunks = new PriorityQueue<>(
        Comparator.comparingInt(this::chunkDistance).thenComparingLong(Long::longValue));
    private final HashSet<Long> queuedChunks = new HashSet<>();
    /** Server thread only: every chunk that ever received a tip (stable diagnostic counter). */
    private final HashSet<Long> touchedChunks = new HashSet<>();
    private boolean collectComplete;

    // --- diagnostics -----------------------------------------------------------
    private final AtomicLong statSteps = new AtomicLong();
    private final AtomicLong statSectionSwitches = new AtomicLong();
    private final AtomicLong statAirJumps = new AtomicLong();
    private final AtomicLong statAirJumpSteps = new AtomicLong();
    private final AtomicLong statPowCalls = new AtomicLong();
    private final AtomicLong statTips = new AtomicLong();
    private final AtomicLong statWorkNanos = new AtomicLong();
    private int collectTicks;
    private long collectNanos;
    private int destroyTicks;
    private long destroyNanos;
    private long maxDestroyTickNanos;
    private int chunkPasses;
    private int blocksRemoved;

    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    LegacyNukeRayParallel(ServerLevel level, int x, int y, int z, int strength, int length) {
        this.level = level;
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.strength = strength;
        this.length = length;
        this.localLength = (int) Math.ceil((double) strength);
        this.gspNumMax = (int) (2.5D * Math.PI * Math.pow(this.strength, 2));
        this.minBuildHeight = level.getMinBuildHeight();
        this.sectionCount = level.getSectionsCount();

        this.dirX = new double[gspNumMax];
        this.dirY = new double[gspNumMax];
        this.dirZ = new double[gspNumMax];
        this.subChunks = collectSubChunks();
    }

    // --- collection ------------------------------------------------------------

    @Override
    public void collectTick(int ignored) {
        if (collectComplete) return;
        long start = System.nanoTime();
        long deadline = start + Config.explosionMsPerTick * 1_000_000L;

        if (!directionsReady) generateDirections(deadline);
        if (!snapshotsReady) {
            long snapshotStart = System.nanoTime();
            captureSnapshots(deadline);
            snapshotNanos += System.nanoTime() - snapshotStart;
        }
        if (directionsReady && snapshotsReady && !workersStarted) startWorkers();

        if (workersStarted && workersDone.get() >= workerCount) finalizeCollection();

        collectTicks++;
        collectNanos += System.nanoTime() - start;
    }

    /** Old {@code generateGspUp}, unrolled into a direction table. */
    private void generateDirections(long deadline) {
        while (dirCursor < gspNumMax && System.nanoTime() < deadline) {
            dirX[dirCursor] = Math.sin(gspX) * Math.cos(gspY);
            dirZ[dirCursor] = Math.sin(gspX) * Math.sin(gspY);
            dirY[dirCursor] = Math.cos(gspX);
            dirCursor++;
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
        if (dirCursor >= gspNumMax) directionsReady = true;
    }

    /**
     * Every section whose centre lies inside the blast sphere plus a margin. Ordered nearest
     * first so the snapshot phase spends its budget where the rays need it first.
     */
    private ArrayList<Long> collectSubChunks() {
        ArrayList<Long> keys = new ArrayList<>();
        int chunkRadius = (length + 15) >> 4;
        int minChunkX = (posX >> 4) - chunkRadius;
        int maxChunkX = (posX >> 4) + chunkRadius;
        int minChunkZ = (posZ >> 4) - chunkRadius;
        int maxChunkZ = (posZ >> 4) + chunkRadius;
        int minSection = Math.max(0, (posY - length - minBuildHeight) >> 4);
        int maxSection = Math.min(sectionCount - 1, (posY + length - minBuildHeight) >> 4);
        long margin = length + SNAPSHOT_MARGIN;
        long marginSq = margin * margin;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                for (int sectionY = minSection; sectionY <= maxSection; sectionY++) {
                    long dx = (chunkX << 4) + 8 - posX;
                    long dy = minBuildHeight + (sectionY << 4) + 8 - posY;
                    long dz = (chunkZ << 4) + 8 - posZ;
                    if (dx * dx + dy * dy + dz * dz <= marginSq) {
                        keys.add(pack(chunkX, sectionY, chunkZ));
                    }
                }
            }
        }
        keys.sort(Comparator.comparingLong(this::subChunkDistance));
        return keys;
    }

    private long subChunkDistance(long key) {
        long dx = (unpackX(key) << 4) + 8 - posX;
        long dy = minBuildHeight + (unpackY(key) << 4) + 8 - posY;
        long dz = (unpackZ(key) << 4) + 8 - posZ;
        return dx * dx + dy * dy + dz * dz;
    }

    private void captureSnapshots(long deadline) {
        while (subChunkCursor < subChunks.size() && System.nanoTime() < deadline) {
            long key = subChunks.get(subChunkCursor++);
            snapshots.put(key, SubChunkSnapshot.capture(level,
                unpackX(key), unpackZ(key), unpackY(key)));
        }
        if (subChunkCursor >= subChunks.size()) snapshotsReady = true;
    }

    private void startWorkers() {
        int configured = Config.explosionWorkers;
        int workers = Math.max(1, configured > 0 ? configured
            : Integer.getInteger("hbm.nuke.workers",
                Runtime.getRuntime().availableProcessors() - 1));
        this.workerCount = workers;
        LOGGER.info(
            "[nuke] workers={} cpus={}", workers, Runtime.getRuntime().availableProcessors());
        traceStartNanos = System.nanoTime();
        pool = Executors.newFixedThreadPool(workers, runnable -> {
            Thread thread = new Thread(runnable, "hbm-nuke-ray");
            thread.setDaemon(true);
            return thread;
        });
        for (int i = 0; i < workers; i++) {
            pool.execute(new Worker());
        }
        workersStarted = true;
    }

    private final class Worker implements Runnable {
        long[] chunkKeys = new long[32];
        long lastKey = Long.MIN_VALUE;
        SubChunkSnapshot lastSnapshot = SubChunkSnapshot.EMPTY;
        /** Tips since the last publish; handed to the server thread and replaced. */
        HashMap<Long, ArrayList<Tip>> local = new HashMap<>();
        /** Diagnostic counters: where the trace time actually goes. */
        long steps;
        long sectionSwitches;
        long airJumps;
        long airJumpSteps;
        long powCalls;
        long tips;

        @Override
        public void run() {
            long workStart = System.nanoTime();
            try {
                int index;
                int sincePublish = 0;
                while (!Thread.currentThread().isInterrupted()
                    && (index = taskIndex.getAndIncrement()) < gspNumMax) {
                    trace(index);
                    if (++sincePublish >= PUBLISH_RAYS) {
                        publish();
                        sincePublish = 0;
                    }
                }
            } finally {
                publish();
                statWorkNanos.addAndGet(System.nanoTime() - workStart);
                statSteps.addAndGet(steps);
                statSectionSwitches.addAndGet(sectionSwitches);
                statAirJumps.addAndGet(airJumps);
                statAirJumpSteps.addAndGet(airJumpSteps);
                statPowCalls.addAndGet(powCalls);
                statTips.addAndGet(tips);
                workersDone.incrementAndGet();
            }
        }

        /**
         * Publishes the tips traced so far. The tip objects are never mutated after the ray that
         * created them returns, and the queue provides the happens-before edge, so the server
         * thread can read them without further synchronization.
         */
        private void publish() {
            if (local.isEmpty()) return;
            batches.add(new TipBatch(local));
            local = new HashMap<>();
        }

        private void trace(int index) {
            double dx = dirX[index];
            double dy = dirY[index];
            double dz = dirZ[index];

            float res = strength;
            Tip tip = null;
            int keyCount = 0;

            for (int i = 0; i < localLength; i++) {
                if (i > length) break;
                steps++;

                float x0 = (float) (posX + dx * i);
                float y0 = (float) (posY + dy * i);
                float z0 = (float) (posZ + dz * i);

                int iX = Mth.floor(x0);
                int iY = Mth.floor(y0);
                int iZ = Mth.floor(z0);

                double fac = 100.0D - (double) i / (double) localLength * 100.0D;
                fac *= 0.07D;

                BlockState state = stateAt(iX, iY, iZ);

                // An all-air section cannot change res or the tip, so the ray may jump
                // straight to its exit. Exact, and it removes most of the cost of the
                // half-sphere of rays that only travel through air.
                if (state.isAir() && lastSnapshot == SubChunkSnapshot.EMPTY) {
                    int jump = emptySectionExit(iX, iY, iZ, dx, dy, dz, i);
                    if (jump > 1) {
                        airJumps++;
                        airJumpSteps += jump;
                        i += jump - 1;
                        continue;
                    }
                }

                // Old: liquids never subtract resistance (rays tunnel through water).
                if (!(state.getBlock() instanceof LiquidBlock)) {
                    powCalls++;
                    res -= (float) Math.pow(resistanceAt(state, iX, iY, iZ), 7.5D - fac);
                }

                if (res > 0.0F && !state.isAir()) {
                    if (tip == null) tip = new Tip();
                    tip.set(x0, y0, z0);
                    long chunkKey = ChunkPos.asLong(iX >> 4, iZ >> 4);
                    if (keyCount == chunkKeys.length) {
                        chunkKeys = Arrays.copyOf(chunkKeys, chunkKeys.length * 2);
                    }
                    if (!contains(chunkKeys, keyCount, chunkKey)) {
                        chunkKeys[keyCount++] = chunkKey;
                    }
                }

                if (res <= 0.0F || i + 1 >= length || i == localLength - 1) break;
            }

            if (tip != null) {
                tips++;
                Tip result = tip;
                for (int k = 0; k < keyCount; k++) {
                    local.computeIfAbsent(chunkKeys[k], ignoredKey -> new ArrayList<>())
                        .add(result);
                }
            }
        }

        private BlockState stateAt(int x, int y, int z) {
            int sectionY = (y - minBuildHeight) >> 4;
            long key = pack(x >> 4, sectionY, z >> 4);
            if (key != lastKey) {
                lastKey = key;
                sectionSwitches++;
                SubChunkSnapshot snapshot = snapshots.get(key);
                lastSnapshot = snapshot == null ? SubChunkSnapshot.EMPTY : snapshot;
            }
            return lastSnapshot.get(x & 15, y & 15, z & 15);
        }

        /** Old {@code masqueradeResistance}; the level-aware value was captured with the block. */
        private float resistanceAt(BlockState state, int x, int y, int z) {
            if (state.is(Blocks.SANDSTONE)) return 6.0F;
            if (state.is(Blocks.OBSIDIAN)) return 18.0F;
            return lastSnapshot.resistanceAt(x & 15, y & 15, z & 15);
        }

        /**
         * Steps until the ray leaves the current section, minus one for float rounding. Every
         * block inside an all-air section is air, so skipping them cannot change res or the tip.
         */
        private int emptySectionExit(int x, int y, int z, double dx, double dy, double dz, int i) {
            double exit = Double.POSITIVE_INFINITY;
            exit = axisExit(exit, dx, posX + dx * i, x);
            exit = axisExit(exit, dy, posY + dy * i, y);
            exit = axisExit(exit, dz, posZ + dz * i, z);
            if (exit == Double.POSITIVE_INFINITY) return 1;
            return Math.max(1, (int) Math.ceil(exit) - 1);
        }

        private double axisExit(double best, double dir, double pos, int block) {
            if (dir > 1.0E-9D) {
                return Math.min(best, ((block & ~15) + 16 - pos) / dir);
            }
            if (dir < -1.0E-9D) {
                return Math.min(best, (pos - (block & ~15)) / -dir);
            }
            return best;
        }
    }

    private static boolean contains(long[] values, int size, long value) {
        for (int i = 0; i < size; i++) {
            if (values[i] == value) return true;
        }
        return false;
    }

    private void finalizeCollection() {
        // The workers publish their last batch before they count as done, so everything is in the
        // queue by now; move it into the chunk bins before declaring collection complete.
        drainBatches();
        collectComplete = true;
        traceNanos = System.nanoTime() - traceStartNanos;
        LOGGER.info(
            "[nuke] workers={} cpus={} work={}ms traceClosedAt={}ms",
            workerCount, Runtime.getRuntime().availableProcessors(),
            statWorkNanos.get() / 1_000_000L, traceNanos / 1_000_000L);
        snapshots.clear(); // the destruction phase reads the live world
        if (pool != null) pool.shutdown();
    }

    // --- destruction (streaming, identical tips to the batched engine) ---------

    @Override
    public void destroyTick(long deadlineNanos) {
        long start = System.nanoTime();
        drainBatches();
        while (!pendingChunks.isEmpty() && System.nanoTime() < deadlineNanos) {
            Long coord = pendingChunks.poll();
            if (coord == null) break;
            queuedChunks.remove(coord);
            ChunkTips tips = chunkTips.remove(coord);
            if (tips != null) processChunk(coord, tips.tips);
        }
        long elapsed = System.nanoTime() - start;
        destroyTicks++;
        destroyNanos += elapsed;
        if (elapsed > maxDestroyTickNanos) maxDestroyTickNanos = elapsed;
    }

    /** Moves every published worker batch into the per-chunk bins and the distance queue. */
    private void drainBatches() {
        TipBatch batch;
        while ((batch = batches.poll()) != null) {
            for (HashMap.Entry<Long, ArrayList<Tip>> entry : batch.byChunk.entrySet()) {
                long key = entry.getKey();
                ChunkTips chunk = chunkTips.get(key);
                if (chunk == null) {
                    chunk = new ChunkTips();
                    chunkTips.put(key, chunk);
                    touchedChunks.add(key);
                }
                chunk.tips.addAll(entry.getValue());
                if (queuedChunks.add(key)) pendingChunks.add(key);
            }
        }
    }

    /**
     * Old {@code processChunk()}: destroys everything on the given chunk's ray segments. With
     * streaming this runs once per published batch that touches the chunk, so a block removed by
     * an earlier pass is simply air and is skipped — the final terrain is identical to the
     * cache-everything engine.
     */
    private void processChunk(long coord, List<Tip> list) {
        HashSet<BlockPos> toRem = new HashSet<>();
        HashSet<BlockPos> toRemTips = new HashSet<>();
        int chunkX = ChunkPos.getX(coord);
        int chunkZ = ChunkPos.getZ(coord);

        int enter = (int) (Math.min(Math.abs(posX - (chunkX << 4)),
            Math.abs(posZ - (chunkZ << 4)))) - 16;
        enter = Math.max(enter, 0);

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

        for (BlockPos pos : toRem) {
            blocksRemoved++;
            if (toRemTips.contains(pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            } else {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }

        chunkPasses++;
    }

    private int chunkDistance(long key) {
        int chunkX = ChunkPos.getX(key);
        int chunkZ = ChunkPos.getZ(key);
        return Math.abs((posX >> 4) - chunkX) + Math.abs((posZ >> 4) - chunkZ);
    }

    // --- lifecycle -------------------------------------------------------------

    @Override
    public boolean isComplete() {
        return collectComplete && batches.isEmpty() && pendingChunks.isEmpty();
    }

    /** Debug/selftest: whether the tip cache is final (workers drained). */
    boolean collectionComplete() {
        return collectComplete;
    }

    /** Debug/selftest: sorted multiset of tip hashes, comparable across collectors. */
    long[] debugTipHashes() {
        drainBatches();
        ArrayList<Long> hashes = new ArrayList<>();
        for (ChunkTips chunk : chunkTips.values()) {
            for (Tip tip : chunk.tips) {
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

    @Override
    public void cancel() {
        collectComplete = true;
        batches.clear();
        chunkTips.clear();
        pendingChunks.clear();
        queuedChunks.clear();
        snapshots.clear();
        if (pool != null && !pool.isShutdown()) {
            pool.shutdownNow();
        }
    }

    // --- sub-chunk key packing -------------------------------------------------

    private static long pack(int chunkX, int sectionY, int chunkZ) {
        return ((long) (sectionY & 0x3FF) << 52)
            | (((long) chunkX & 0x3FFFFFF) << 26)
            | ((long) chunkZ & 0x3FFFFFF);
    }

    private static int unpackX(long key) {
        long value = (key >>> 26) & 0x3FFFFFFL; // 26-bit signed chunk x
        return (int) (value << 38 >> 38);
    }

    private static int unpackY(long key) {
        long value = (key >>> 52) & 0x3FFL; // 10-bit signed section index
        return (int) (value << 54 >> 54);
    }

    private static int unpackZ(long key) {
        long value = key & 0x3FFFFFFL; // 26-bit signed chunk z
        return (int) (value << 38 >> 38);
    }

    // --- diagnostics -----------------------------------------------------------

    /** Extra counters for the profile log: where the trace time goes. */
    @Override
    public String traceStats() {
        return "steps=" + statSteps.get()
            + " sections=" + statSectionSwitches.get()
            + " airjumps=" + statAirJumps.get() + "/" + statAirJumpSteps.get()
            + " pow=" + statPowCalls.get()
            + " tips=" + statTips.get()
            + " chunkpasses=" + chunkPasses;
    }

    @Override
    public int raysCollected() {
        return workersStarted ? Math.min(gspNumMax, taskIndex.get()) : dirCursor;
    }

    @Override
    public int raysTotal() {
        return gspNumMax;
    }

    @Override
    public int chunksProcessed() {
        return touchedChunks.size();
    }

    @Override
    public int blocksRemoved() {
        return blocksRemoved;
    }

    @Override
    public int collectTicks() {
        return collectTicks;
    }

    @Override
    public long collectNanos() {
        return collectNanos;
    }

    @Override
    public int destroyTicks() {
        return destroyTicks;
    }

    @Override
    public long destroyNanos() {
        return destroyNanos;
    }

    @Override
    public long maxDestroyTickNanos() {
        return maxDestroyTickNanos;
    }

    @Override
    public long snapshotNanos() {
        return snapshotNanos;
    }

    @Override
    public long traceNanos() {
        return traceNanos;
    }
}
