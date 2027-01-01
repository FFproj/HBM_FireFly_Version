package com.fireflytech.core.api.network;

/**
 * The domain a {@link NetworkKey} belongs to.
 *
 * <p>{@link #GAS} is reserved for a future dedicated gas network (pressure/density-aware). Gases
 * currently use {@link #FLUID}; see {@code 分析/18_老版气体系统与未来气体预留.md}. The generic
 * graph/registry already supports the extra kind, so adding gas transport later does not require
 * changing the network contracts.
 */
public enum NodeKind {
    ENERGY,
    FLUID,
    /**
     * One untyped fluid topology per dimension (分析/536 P0): pipes and fluid terminals register
     * once, without a fluid. Settlement discovers the fluids on each component and then runs the
     * same per-fluid, per-pressure allocation as {@link #FLUID}. {@link #FLUID} stays for the
     * legacy per-fluid graphs and is still settled for compatibility.
     */
    FLUID_TOPOLOGY,
    ITEM,
    CONNECTIVITY,
    /** Reserved: dedicated gas topology. Not used by current content. */
    GAS
}
