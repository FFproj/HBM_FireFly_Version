package com.fireflytech.core.api.energy;

import net.minecraftforge.energy.IEnergyStorage;

/**
 * Stable energy abstraction for all HBM content modules.
 *
 * <p>Backed by native Forge Energy (FE) — no voltage, no tiers. Content code should
 * depend on this interface (or {@link IEnergyStorage}) rather than any private energy
 * class, so the core can evolve the abstraction (rate limits, priority, loss, etc.)
 * without breaking modules.
 */
public interface HbmEnergyStorage extends IEnergyStorage {

    /** Human-readable name of this storage (used by tooltips/GUI). */
    default String name() {
        return "energy";
    }

    /** True if the storage can neither receive nor extract. */
    default boolean isPassive() {
        return !canReceive() && !canExtract();
    }

    /**
     * Moves up to {@code amount} FE from {@code from} into this storage.
     * Returns the amount actually transferred.
     */
    default int receiveFrom(IEnergyStorage from, int amount, boolean simulate) {
        if (from == null) return 0;
        int extracted = from.extractEnergy(amount, true);
        int received = receiveEnergy(extracted, simulate);
        if (!simulate && received > 0) {
            from.extractEnergy(received, false);
        }
        return received;
    }

    /**
     * Moves up to {@code amount} FE from this storage into {@code to}.
     * Returns the amount actually transferred.
     */
    default int extractTo(IEnergyStorage to, int amount, boolean simulate) {
        if (to == null) return 0;
        int extracted = extractEnergy(amount, true);
        int received = to.receiveEnergy(extracted, simulate);
        if (!simulate && received > 0) {
            extractEnergy(received, false);
        }
        return received;
    }

    // --- 64-bit internal energy (nuclear-scale storage) ---

    /** Internal stored energy as {@code long}; defaults to the int FE view for non-long storages. */
    default long getEnergyStoredLong() {
        return getEnergyStored();
    }

    /** Internal capacity as {@code long}; defaults to the int FE view for non-long storages. */
    default long getMaxEnergyStoredLong() {
        return getMaxEnergyStored();
    }

    /**
     * Long-precision receive. Defaults to the int FE path (clamped at {@link Integer#MAX_VALUE});
     * {@link EnergyStorage64} overrides with real long math.
     */
    default long receiveEnergyLong(long amount, boolean simulate) {
        return receiveEnergy((int) Math.min(amount, Integer.MAX_VALUE), simulate);
    }

    /** Long-precision extract; see {@link #receiveEnergyLong}. */
    default long extractEnergyLong(long amount, boolean simulate) {
        return extractEnergy((int) Math.min(amount, Integer.MAX_VALUE), simulate);
    }

    // --- network scheduling (HBM semantics on top of FE) ---

    /**
     * Receiver priority used by the energy net when demand exceeds supply. Plain Forge storages
     * are {@link EnergyPriority#NORMAL}; HBM machines can override this.
     */
    default EnergyPriority getPriority() {
        return EnergyPriority.NORMAL;
    }

    /** Maximum energy this storage may emit per net settlement (long; defaults to max extract). */
    default long getProviderSpeedLong() {
        return getMaxEnergyStoredLong();
    }

    /** Maximum energy this storage may accept per net settlement (long; defaults to max receive). */
    default long getReceiverSpeedLong() {
        return getMaxEnergyStoredLong();
    }
}
