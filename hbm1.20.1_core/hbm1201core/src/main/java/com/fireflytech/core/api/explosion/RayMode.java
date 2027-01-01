package com.fireflytech.core.api.explosion;

/**
 * Crater algorithm for non-nuclear scheduled blasts. Nuclear blasts ({@code NUKE}/{@code BALEFIRE})
 * always use the column/ring engine; this only changes experimental and small blasts.
 */
public enum RayMode {

    /**
     * Old {@code ExplosionNukeRayParallelized}: section snapshots are copied on the server thread
     * under the tick budget, the rays are traced on a worker pool. The crater is identical to
     * {@link #BATCHED}; only the TPS profile differs.
     */
    PARALLEL,

    /** Old {@code ExplosionNukeRayBatched} on the server thread (exact old pacing). */
    BATCHED,

    /**
     * EXPERIMENTAL: ring-ordered vertical column carve (no ray collection). The crater is
     * ball/bowl shaped and not identical to the ray crater.
     */
    COLUMN,

    /**
     * EXPERIMENTAL: the same column carve, but the world is captured into sub-chunk snapshots
     * first; the solver reads only plain arrays. Only the apply phase touches the world.
     */
    SNAPSHOT
}
