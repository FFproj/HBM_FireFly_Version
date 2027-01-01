package com.fireflytech.core.api.heat;

/**
 * A block entity that stores heat (TU) and lets neighbours pull it out. Mirrors the old mod's
 * {@code api.hbm.tile.IHeatSource}: heat is deliberately <em>not</em> a network — consumers scan
 * their adjacent blocks and call {@link #useUpHeat(int)} directly. Units are TU (integer).
 */
public interface IHeatSource {

    /** Heat currently stored, in TU. */
    int getHeatStored();

    /** Removes up to {@code heat} TU. Implementations must clamp at zero. */
    void useUpHeat(int heat);
}
