package com.fireflytech.core.common.capability;

import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Dedicated capability provider exposing an {@link IEnergyStorage} as the native
 * {@link ForgeCapabilities#ENERGY} capability. Kept separate from the block entity
 * per code-structure spec §7.2 (one provider per attachment, no provider logic in the BE).
 *
 * <p>The optional is recreated lazily after {@link #invalidate()}, so a machine can refresh its
 * capability views on a face/filter change without losing the energy capability for good.
 */
public final class EnergyStorageProvider implements ICapabilityProvider {

    private final IEnergyStorage storage;
    private LazyOptional<IEnergyStorage> energyOptional = LazyOptional.empty();

    public EnergyStorageProvider(IEnergyStorage storage) {
        this.storage = storage;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap != ForgeCapabilities.ENERGY) return LazyOptional.empty();
        if (!energyOptional.isPresent()) energyOptional = LazyOptional.of(() -> storage);
        return energyOptional.cast();
    }

    public void invalidate() {
        energyOptional.invalidate();
        energyOptional = LazyOptional.empty();
    }
}
