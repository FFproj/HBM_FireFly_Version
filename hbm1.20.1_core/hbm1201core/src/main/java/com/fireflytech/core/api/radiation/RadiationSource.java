package com.fireflytech.core.api.radiation;

/**
 * A block or machine that emits radiation into the field, the 1.20.1 counterpart of the old
 * implicit "blocks register their own contamination" pattern.
 *
 * <p>The engine collects sources during its field pass and adds
 * {@link #emissionPerPass()} µSv at the source position (which then spreads/decays normally).
 * Values are per emission pass, not per tick, so the content module can decide the cadence.</p>
 */
public interface RadiationSource {

    /** µSv added to the field per emission pass. */
    double emissionPerPass();

    /** Whether the source is currently active (unloaded cores, switched-off machines). */
    default boolean isEmitting() {
        return true;
    }
}
