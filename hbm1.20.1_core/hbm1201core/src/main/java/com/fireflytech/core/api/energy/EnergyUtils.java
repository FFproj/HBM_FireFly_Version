package com.fireflytech.core.api.energy;

import net.minecraftforge.energy.IEnergyStorage;

/** FE transfer helpers shared across machines, cables and storage. */
public final class EnergyUtils {

    private EnergyUtils() {}

    /** Push energy from {@code from} to {@code to}, up to {@code amount}. Returns transferred FE. */
    public static int transfer(IEnergyStorage from, IEnergyStorage to, int amount) {
        if (from == null || to == null || amount <= 0) return 0;
        int extracted = from.extractEnergy(amount, true);
        if (extracted <= 0) return 0;
        int received = to.receiveEnergy(extracted, false);
        if (received > 0) from.extractEnergy(received, false);
        return received;
    }

    /** Fill a storage from an external source, respecting its receive limit. */
    public static int fill(IEnergyStorage to, int amount) {
        return to == null ? 0 : to.receiveEnergy(amount, false);
    }

    /** Drain a storage to an external sink, respecting its extract limit. */
    public static int drain(IEnergyStorage from, int amount) {
        return from == null ? 0 : from.extractEnergy(amount, false);
    }

    /** Fractional fill level in [0, 1] for GUI rendering. */
    public static double fillRatio(IEnergyStorage storage) {
        int max = storage.getMaxEnergyStored();
        return max <= 0 ? 0.0 : (double) storage.getEnergyStored() / max;
    }
}
