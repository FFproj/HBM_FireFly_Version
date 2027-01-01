package com.fireflytech.core.api.rbmk;

/**
 * A column that can take heat out of the reactor (cooler, heat exchanger, boiler).
 * The manager calls columns in deterministic order and distributes heat only as far as
 * {@link #maxHeatPerTick()} allows.
 */
public interface RbmkHeatSink {

    /**
     * Accepts up to {@code heat}.
     *
     * @return the amount actually accepted, in the reactor's heat unit
     */
    double acceptHeat(double heat, RbmkReactorView view);

    /** Upper bound the sink accepts per tick; {@code 0} disables the sink. */
    double maxHeatPerTick();
}
