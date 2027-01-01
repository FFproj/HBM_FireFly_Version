package com.fireflytech.core.api.energy;

/**
 * Receiver priority for the HBM energy net, mirroring the old mod's
 * {@code IEnergyReceiverMK2.ConnectionPriority}. When a component cannot satisfy every receiver,
 * higher priorities are filled first; receivers of the same priority share proportionally to
 * their demand. Plain Forge {@code IEnergyStorage} instances (other mods) are treated as
 * {@link #NORMAL}.
 */
public enum EnergyPriority {

    LOWEST,
    LOW,
    NORMAL,
    HIGH,
    HIGHEST;

    /** True if this priority should be served before {@code other}. */
    public boolean isAbove(EnergyPriority other) {
        return this.ordinal() > other.ordinal();
    }
}
