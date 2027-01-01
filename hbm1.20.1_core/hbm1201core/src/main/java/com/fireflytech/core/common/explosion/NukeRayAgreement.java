package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Debug helper: runs the batched and the parallel collector on the same terrain and compares the
 * per-ray tips. Both engines are supposed to be interchangeable, so a mismatch is a bug.
 */
public final class NukeRayAgreement {

    private NukeRayAgreement() {}

    public static String compare(ServerLevel level, BlockPos center, int radius) {
        int strength = 2 * radius;

        LegacyNukeRay batched = new LegacyNukeRay(level, center.getX(), center.getY(),
            center.getZ(), strength, radius);
        int guard = 0;
        while (!batched.collectionComplete() && guard++ < 10_000) {
            batched.collectTick(10_000_000);
        }

        LegacyNukeRayParallel parallel = new LegacyNukeRayParallel(level, center.getX(),
            center.getY(), center.getZ(), strength, radius);
        guard = 0;
        while (!parallel.collectionComplete() && guard++ < 5_000) {
            parallel.collectTick(1);
            try {
                Thread.sleep(1L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        long[] a = batched.debugTipHashes();
        long[] b = parallel.debugTipHashes();
        if (java.util.Arrays.equals(a, b)) return "agree entries=" + a.length;

        int shared = Math.min(a.length, b.length);
        int first = -1;
        for (int i = 0; i < shared; i++) {
            if (a[i] != b[i]) {
                first = i;
                break;
            }
        }
        return "MISMATCH batched=" + a.length + " parallel=" + b.length
            + " firstDiff=" + first
            + (first >= 0
                ? " hash=" + a[first] + "/" + b[first]
                : "");
    }

    /** Blocks removed by the cache-everything collector on the terrain at {@code center}. */
    public static int batchedCraterBlocks(ServerLevel level, BlockPos center, int radius) {
        LegacyNukeRay ray = new LegacyNukeRay(level, center.getX(), center.getY(),
            center.getZ(), 2 * radius, radius);
        int guard = 0;
        while (!ray.collectionComplete() && guard++ < 10_000) {
            ray.collectTick(10_000_000);
        }
        guard = 0;
        while (!ray.isComplete() && guard++ < 100_000) {
            ray.destroyTick(System.nanoTime() + 50_000_000L);
        }
        int blocks = ray.blocksRemoved();
        ray.cancel();
        return blocks;
    }

    /** Streaming-collector result: how many blocks fell before the spiral finished, and the total. */
    public static final class CraterCheck {
        public final int early;
        public final int total;

        CraterCheck(int early, int total) {
            this.early = early;
            this.total = total;
        }
    }

    /**
     * Runs the streaming collector (the full-Tsar fallback) on the terrain at {@code center}.
     * {@code early} is the block count after the first ticks, while the spiral is still being
     * traced; it must be positive or the crater did not stream.
     */
    public static CraterCheck streamingCrater(ServerLevel level, BlockPos center, int radius) {
        LegacyNukeRay ray = LegacyNukeRay.streaming(level, center.getX(), center.getY(),
            center.getZ(), 2 * radius, radius);
        int early = 0;
        int guard = 0;
        while (!ray.isComplete() && guard++ < 100_000) {
            ray.collectTick(64);
            ray.destroyTick(System.nanoTime() + 5_000_000L);
            if (early == 0 && ray.blocksRemoved() > 0 && !ray.collectionComplete()) {
                early = ray.blocksRemoved();
            }
        }
        int total = ray.blocksRemoved();
        ray.cancel();
        return new CraterCheck(early, total);
    }
}
