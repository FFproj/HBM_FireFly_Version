package com.fireflytech.core.api.fluid;

/**
 * Direction a network endpoint declares for itself (分析/212).
 *
 * <p>This is the network-facing authority: an {@link #INPUT} endpoint is only ever a receiver,
 * an {@link #OUTPUT} endpoint is only ever a provider. {@link #UNSPECIFIED} is reserved for
 * foreign blocks whose capability must still be probed (and for legacy HBM blocks that have not
 * declared a role yet).
 */
public enum FluidPortRole {

    UNSPECIFIED,
    INPUT,
    OUTPUT,
    BOTH;

    public boolean allowsFill() {
        return this == INPUT || this == BOTH;
    }

    public boolean allowsDrain() {
        return this == OUTPUT || this == BOTH;
    }

    /** Role implied by structural fill/drain permission ({@code false/false} = {@link #UNSPECIFIED}). */
    public static FluidPortRole of(boolean fill, boolean drain) {
        if (fill && drain) return BOTH;
        if (fill) return INPUT;
        if (drain) return OUTPUT;
        return UNSPECIFIED;
    }

    /**
     * Intersection of two restrictions: the result only keeps the directions both allow (分析/215
     * S2). Combines a tank's {@code Mode} with a port's per-face {@code FluidSideMode}, so an
     * output tank's port never advertises fill capacity.
     */
    public FluidPortRole intersect(FluidPortRole other) {
        return of(allowsFill() && other.allowsFill(), allowsDrain() && other.allowsDrain());
    }
}
