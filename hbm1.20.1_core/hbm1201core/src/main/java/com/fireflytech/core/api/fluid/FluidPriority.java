package com.fireflytech.core.api.fluid;

/**
 * Receiver priority for the HBM fluid net, mirroring the old mod's
 * {@code IFluidReceiverMK2.getFluidPriority()}. Higher priorities are served first when the
 * component cannot satisfy every receiver; receivers of the same priority share proportionally to
 * their demand. Foreign {@code IFluidHandler}s are treated as {@link #NORMAL}.
 */
public enum FluidPriority {

    LOWEST,
    LOW,
    NORMAL,
    HIGH,
    HIGHEST;

    /** True if this priority should be served before {@code other}. */
    public boolean isAbove(FluidPriority other) {
        return this.ordinal() > other.ordinal();
    }
}
