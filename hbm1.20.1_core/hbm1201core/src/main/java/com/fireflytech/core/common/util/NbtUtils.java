package com.fireflytech.core.common.util;

import net.minecraft.nbt.CompoundTag;
import com.fireflytech.core.api.energy.EnergyStorage64;
import com.fireflytech.core.api.energy.HbmEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/** NBT helpers for the core. */
public final class NbtUtils {

    private NbtUtils() {}

    // --- energy (64-bit; long-backed storages persist their full value) ---
    public static void writeEnergy(HbmEnergyStorage storage, CompoundTag tag, String key) {
        tag.putLong(key, storage.getEnergyStoredLong());
    }

    public static void readEnergy(HbmEnergyStorage storage, CompoundTag tag, String key) {
        long saved = tag.getLong(key);
        if (saved <= 0) return;
        // Saved energy is authoritative: do not route it through the external receiver rate, or a
        // large buffer (10M FE powered condenser etc.) is silently capped at maxReceive on load.
        if (storage instanceof EnergyStorage64 storage64) {
            storage64.addEnergyInternal(saved);
        } else {
            storage.receiveEnergyLong(saved, false);
        }
    }

    // --- fluid ---
    public static void writeFluid(IFluidHandler storage, CompoundTag tag, String key) {
        if (storage.getTanks() == 0) return;
        FluidStack stack = storage.getFluidInTank(0);
        if (!stack.isEmpty()) tag.put(key, stack.writeToNBT(new CompoundTag()));
    }

    public static void readFluid(IFluidHandler storage, CompoundTag tag, String key) {
        if (!tag.contains(key)) return;
        FluidStack stack = FluidStack.loadFluidStackFromNBT(tag.getCompound(key));
        if (!stack.isEmpty()) storage.fill(stack, FluidAction.EXECUTE);
    }
}
