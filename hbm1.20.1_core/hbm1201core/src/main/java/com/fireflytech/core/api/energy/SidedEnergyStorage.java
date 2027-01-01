package com.fireflytech.core.api.energy;

import net.minecraftforge.energy.IEnergyStorage;

/**
 * Per-face view of an energy storage (分析/243 P2b): receive-only, extract-only or both.
 * Mirrors {@code SidedItemHandler}/{@code SidedFluidHandler}; the capability provider hands one
 * out per face when the player configured an IN/OUT mode.
 */
public final class SidedEnergyStorage implements IEnergyStorage {

    private final IEnergyStorage delegate;
    private final boolean receive;
    private final boolean extract;

    public SidedEnergyStorage(IEnergyStorage delegate, boolean receive, boolean extract) {
        this.delegate = delegate;
        this.receive = receive;
        this.extract = extract;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return receive ? delegate.receiveEnergy(maxReceive, simulate) : 0;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return extract ? delegate.extractEnergy(maxExtract, simulate) : 0;
    }

    @Override
    public int getEnergyStored() {
        return delegate.getEnergyStored();
    }

    @Override
    public int getMaxEnergyStored() {
        return delegate.getMaxEnergyStored();
    }

    @Override
    public boolean canExtract() {
        return extract && delegate.canExtract();
    }

    @Override
    public boolean canReceive() {
        return receive && delegate.canReceive();
    }
}
