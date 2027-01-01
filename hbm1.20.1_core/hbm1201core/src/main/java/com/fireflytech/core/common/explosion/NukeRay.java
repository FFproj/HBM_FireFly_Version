package com.fireflytech.core.common.explosion;

/**
 * Common surface of the crater collectors.
 *
 * <p>{@link LegacyNukeRay} is the old single-threaded {@code ExplosionNukeRayBatched};
 * {@link LegacyNukeRayParallel} snapshots the blast area and traces the same rays on worker
 * threads (old {@code ExplosionNukeRayParallelized} structure). Both produce the same tips and
 * the same nearest-first chunk order, so the crater is identical and only the wall-clock/TPS
 * profile differs. {@code LegacyNukeRay.streaming} is the same batched ray set without the tip
 * cache: it removes blocks while tracing and keeps only the lazy per-section originals, which is
 * how blasts above the parallel snapshot cap (the full Tsar) get an immediate crater.</p>
 */
abstract class NukeRay {

    /** Runs one collection slice. The parallel implementation may ignore the ray count. */
    abstract void collectTick(int maxRays);

    /** Removes whole chunks nearest first until the deadline passes. */
    abstract void destroyTick(long deadlineNanos);

    abstract boolean isComplete();

    abstract void cancel();

    abstract int raysCollected();

    abstract int raysTotal();

    abstract int chunksProcessed();

    abstract int blocksRemoved();

    abstract int collectTicks();

    abstract long collectNanos();

    abstract int destroyTicks();

    abstract long destroyNanos();

    abstract long maxDestroyTickNanos();

    /** Milliseconds spent building block snapshots (parallel only; 0 for batched). */
    abstract long snapshotNanos();

    /** Milliseconds the worker threads spent tracing rays (parallel only; 0 for batched). */
    abstract long traceNanos();

    /**
     * Block-state reads performed by the collector. Ray collectors do not count individual
     * reads (their cost is already visible in the phase timings); the experimental column
     * collector reports them so the benchmark can compare work rather than only wall time.
     */
    long blockReads() {
        return 0;
    }

    /** Collector-specific counters for the {@code [nuke] profile} line. */
    String traceStats() {
        return "";
    }
}
