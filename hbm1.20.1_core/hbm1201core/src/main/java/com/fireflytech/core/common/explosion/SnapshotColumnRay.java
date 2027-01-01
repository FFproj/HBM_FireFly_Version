package com.fireflytech.core.common.explosion;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import com.fireflytech.core.common.config.Config;

import java.util.ArrayList;
import java.util.Comparator;

/**
 * Experimental version-independent column solver: capture → solve → apply.
 *
 * <p>This is the {@code 分析/411} snapshot architecture, reduced to a benchmarkable prototype:
 * the hot loop never calls {@code level.getBlockState}. The blast sphere is captured once into
 * {@link SubChunkSnapshot} palettes on the server thread, the column solver reads plain arrays,
 * and only the final removal list is written back (the apply phase remains version-specific by
 * nature, but is output-sensitive: one {@code setBlock} per removed block).</p>
 *
 * <p>Like {@link ColumnNukeRay}, the crater is ball/bowl shaped, not the MK5 ray crater. The
 * purpose is to measure how much of the ray cost is the version-specific block read.</p>
 */
final class SnapshotColumnRay extends NukeRay {

    private final ServerLevel level;
    private final int posX;
    private final int posY;
    private final int posZ;
    private final int radius;
    private final int strength;
    private final int radiusSq;
    private final int nlimit;
    private final int minBuildHeight;

    private final Long2ObjectOpenHashMap<SubChunkSnapshot> snapshots =
        new Long2ObjectOpenHashMap<>();
    private final ArrayList<Long> subChunks = new ArrayList<>();
    private final LongArrayList removals = new LongArrayList();
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    private int captureCursor;
    private int removalCursor;
    private boolean captureComplete;
    private boolean solveComplete;
    /** Hot-loop section cache: one map lookup per 16 vertical blocks instead of per block. */
    private long cachedKey = Long.MIN_VALUE;
    private SubChunkSnapshot cachedSnapshot = SubChunkSnapshot.EMPTY;

    private int n = 1;
    private int lastposX;
    private int lastposZ;

    private int columnsProcessed;
    private int blocksRemoved;
    private long blockReads;
    private long snapshotNanos;
    private long solveNanos;
    private int collectTicks;
    private long collectNanos;
    private long destroyNanos;
    private int destroyTicks;
    private long maxDestroyTickNanos;

    SnapshotColumnRay(ServerLevel level, int x, int y, int z, int strength, int radius) {
        this.level = level;
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.strength = strength;
        this.radius = radius;
        this.radiusSq = radius * radius;
        this.nlimit = radiusSq * 4;
        this.minBuildHeight = level.getMinBuildHeight();
        collectSubChunks();
    }

    private void collectSubChunks() {
        int chunkRadius = (radius + 15) >> 4;
        int minSection = Math.max(0,
            (posY - radius - minBuildHeight) >> 4);
        int maxSection = Math.min(level.getSectionsCount() - 1,
            (posY + radius - minBuildHeight) >> 4);
        long margin = radius + 16L;
        long marginSq = margin * margin;

        for (int chunkX = (posX >> 4) - chunkRadius; chunkX <= (posX >> 4) + chunkRadius;
             chunkX++) {
            for (int chunkZ = (posZ >> 4) - chunkRadius; chunkZ <= (posZ >> 4) + chunkRadius;
                 chunkZ++) {
                for (int sectionY = minSection; sectionY <= maxSection; sectionY++) {
                    long dx = (chunkX << 4) + 8L - posX;
                    long dy = minBuildHeight + (sectionY << 4) + 8L - posY;
                    long dz = (chunkZ << 4) + 8L - posZ;
                    if (dx * dx + dy * dy + dz * dz <= marginSq) {
                        subChunks.add(pack(chunkX, sectionY, chunkZ));
                    }
                }
            }
        }
        subChunks.sort(Comparator.comparingLong(this::subChunkDistance));
    }

    private long subChunkDistance(long key) {
        long dx = (unpackX(key) << 4) + 8L - posX;
        long dy = minBuildHeight + (unpackY(key) << 4) + 8L - posY;
        long dz = (unpackZ(key) << 4) + 8L - posZ;
        return dx * dx + dy * dy + dz * dz;
    }

    @Override
    void collectTick(int maxRays) {
        if (isComplete()) return;
        long start = System.nanoTime();
        long deadline = start + Config.explosionMsPerTick * 1_000_000L;
        boolean capturing = !captureComplete;

        if (!captureComplete) {
            while (captureCursor < subChunks.size() && System.nanoTime() < deadline) {
                long key = subChunks.get(captureCursor++);
                snapshots.put(key, SubChunkSnapshot.capture(level,
                    unpackX(key), unpackZ(key), unpackY(key)));
            }
            if (captureCursor >= subChunks.size()) captureComplete = true;
        } else if (!solveComplete) {
            long solveStart = System.nanoTime();
            int processed = 0;
            int limit = Math.max(1, maxRays);
            while (!solveComplete && processed < limit && System.nanoTime() < deadline) {
                breakColumn(lastposX, lastposZ);
                advanceSpiral();
                processed++;
                columnsProcessed++;
                if (n > nlimit) solveComplete = true;
            }
            solveNanos += System.nanoTime() - solveStart;
        }

        long elapsed = System.nanoTime() - start;
        if (capturing) snapshotNanos += elapsed;
        collectNanos += elapsed;
        collectTicks++;
    }

    @Override
    void destroyTick(long deadlineNanos) {
        if (!solveComplete) return;
        long start = System.nanoTime();
        while (removalCursor < removals.size() && System.nanoTime() < deadlineNanos) {
            long packed = removals.getLong(removalCursor++);
            cursor.set(BlockPos.getX(packed), BlockPos.getY(packed), BlockPos.getZ(packed));
            level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
            blocksRemoved++;
        }
        long elapsed = System.nanoTime() - start;
        destroyNanos += elapsed;
        destroyTicks++;
        if (elapsed > maxDestroyTickNanos) maxDestroyTickNanos = elapsed;
    }

    private void advanceSpiral() {
        int shell = (int) Math.floor((Math.sqrt(n) + 1.0D) / 2.0D);
        int shell2 = shell * 2;
        if (shell2 == 0) {
            n = nlimit + 1;
            return;
        }
        int leg = (int) Math.floor((n - (shell2 - 1) * (shell2 - 1)) / (double) shell2);
        int element = (n - (shell2 - 1) * (shell2 - 1)) - shell2 * leg - shell + 1;
        lastposX = leg == 0 ? shell : leg == 1 ? -element : leg == 2 ? -shell : element;
        lastposZ = leg == 0 ? element : leg == 1 ? shell : leg == 2 ? -element : -shell;
        n++;
    }

    private void breakColumn(int x, int z) {
        int distanceSq = x * x + z * z;
        if (distanceSq > radiusSq) return;

        int half = (int) Math.sqrt(radiusSq - distanceSq);
        int top = posY + half;
        int bottom = posY - half;
        int worldX = posX + x;
        int worldZ = posZ + z;

        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, worldX, worldZ) - 1;
        int start = Math.min(posY, surface);
        int visibleTop = Math.min(top, surface);

        float res = strength;
        for (int y = start; y >= bottom && res > 0.0F; y--) {
            res = carve(worldX, y, worldZ, res);
        }
        for (int y = start + 1; y <= visibleTop && res > 0.0F; y++) {
            res = carve(worldX, y, worldZ, res);
        }
    }

    private float carve(int x, int y, int z, float res) {
        long key = pack(x >> 4, (y - minBuildHeight) >> 4, z >> 4);
        if (key != cachedKey) {
            cachedKey = key;
            SubChunkSnapshot found = snapshots.get(key);
            cachedSnapshot = found == null ? SubChunkSnapshot.EMPTY : found;
        }
        SubChunkSnapshot snapshot = cachedSnapshot;
        blockReads++;
        if (snapshot == SubChunkSnapshot.EMPTY) return res;

        BlockState state = snapshot.get(x & 15, y & 15, z & 15);
        if (state.isAir()) return res;

        if (!(state.getBlock() instanceof LiquidBlock)) {
            float resistance = state.is(Blocks.SANDSTONE) ? 6.0F
                : state.is(Blocks.OBSIDIAN) ? 18.0F
                : snapshot.resistanceAt(x & 15, y & 15, z & 15);
            double fac = (1.0D - Math.min(1.0D, Math.abs(y - posY) / (double) radius)) * 7.0D;
            res -= (float) Math.pow(resistance, 7.5D - fac);
            if (res <= 0.0F) return res;
        }

        removals.add(BlockPos.asLong(x, y, z));
        return res;
    }

    @Override
    boolean isComplete() {
        return solveComplete && removalCursor >= removals.size();
    }

    @Override
    void cancel() {
        captureComplete = true;
        solveComplete = true;
        removals.clear();
        removalCursor = 0;
    }

    @Override
    int raysCollected() {
        return columnsProcessed;
    }

    @Override
    int raysTotal() {
        return nlimit;
    }

    @Override
    int chunksProcessed() {
        return snapshots.size();
    }

    @Override
    int blocksRemoved() {
        return blocksRemoved;
    }

    @Override
    int collectTicks() {
        return collectTicks;
    }

    @Override
    long collectNanos() {
        return collectNanos;
    }

    @Override
    int destroyTicks() {
        return destroyTicks;
    }

    @Override
    long destroyNanos() {
        return destroyNanos;
    }

    @Override
    long maxDestroyTickNanos() {
        return maxDestroyTickNanos;
    }

    @Override
    long snapshotNanos() {
        return snapshotNanos;
    }

    @Override
    long traceNanos() {
        return solveNanos;
    }

    @Override
    long blockReads() {
        return blockReads;
    }

    private static long pack(int chunkX, int sectionY, int chunkZ) {
        return ((long) (sectionY & 0x3FF) << 52)
            | (((long) chunkX & 0x3FFFFFF) << 26)
            | ((long) chunkZ & 0x3FFFFFF);
    }

    private static int unpackX(long key) {
        long v = (key >>> 26) & 0x3FFFFFFL;
        return (int) (v << 38 >> 38);
    }

    private static int unpackY(long key) {
        long v = (key >>> 52) & 0x3FFL;
        return (int) (v << 54 >> 54);
    }

    private static int unpackZ(long key) {
        long v = key & 0x3FFFFFFL;
        return (int) (v << 38 >> 38);
    }
}
