package com.fireflytech.core.common.machine;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import com.fireflytech.core.api.fluid.InternalFluidHandler;
import com.fireflytech.core.api.machine.MachineHost;

/**
 * Reusable item↔tank and item↔FE transfers (分析/242 §1.4). All helpers simulate first so a
 * refused transfer never voids fluid or energy.
 *
 * <p><strong>Container handling:</strong> Forge resolves {@code IFluidHandlerItem} on the stack
 * instance, but implementations (vanilla buckets, HBM canisters) replace their <em>internal</em>
 * container instead of mutating the caller's {@link ItemStack}. The transfer helpers therefore
 * run on a one-item copy and return {@link ContainerTransfer#container()} — callers must place
 * that stack in the output slot and shrink the input slot by one. The earlier {@code int}
 * signatures discarded {@code getContainer()} and duplicated containers.
 *
 * <p>The {@code preview*} variants execute the item side on a throwaway copy and leave the tank
 * untouched, so a caller can check output-slot space before committing.
 */
public final class MachineItemInteractions {

    private MachineItemInteractions() {
    }

    /** Result of a container↔tank transfer. */
    public record ContainerTransfer(int amount, ItemStack container) {
        public static final ContainerTransfer NONE = new ContainerTransfer(0, ItemStack.EMPTY);

        public boolean moved() {
            return amount > 0;
        }
    }

    /** Empties up to {@code maxAmount} mB from the container into the tank. */
    public static ContainerTransfer fillTankFromContainer(ItemStack container, IFluidHandler tank,
                                                          int maxAmount) {
        return fillTank(container, tank, maxAmount);
    }

    /** Dry run of {@link #fillTankFromContainer}: the tank is not modified. */
    public static ContainerTransfer previewFillTankFromContainer(ItemStack container,
                                                                 IFluidHandler tank,
                                                                 int maxAmount) {
        return fillTank(container, tank, maxAmount, false);
    }

    /** Fills up to {@code maxAmount} mB of the container from the tank. */
    public static ContainerTransfer drainTankToContainer(ItemStack container, IFluidHandler tank,
                                                         int maxAmount) {
        return drainTank(container, tank, maxAmount);
    }

    /** Dry run of {@link #drainTankToContainer}: the tank is not modified. */
    public static ContainerTransfer previewDrainTankToContainer(ItemStack container,
                                                                IFluidHandler tank,
                                                                int maxAmount) {
        return drainTank(container, tank, maxAmount, false);
    }

    private static ContainerTransfer fillTank(ItemStack container, IFluidHandler tank, int maxAmount) {
        return fillTank(container, tank, maxAmount, true);
    }

    private static ContainerTransfer fillTank(ItemStack container, IFluidHandler tank, int maxAmount,
                                              boolean execute) {
        if (container == null || container.isEmpty() || tank == null || maxAmount <= 0) {
            return ContainerTransfer.NONE;
        }
        ItemStack single = container.copyWithCount(1);
        IFluidHandlerItem item = single.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
            .orElse(null);
        if (item == null) return ContainerTransfer.NONE;
        FluidStack available = item.drain(maxAmount, IFluidHandler.FluidAction.SIMULATE);
        if (available.isEmpty()) return ContainerTransfer.NONE;
        int accepted = fill(tank, available, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) return ContainerTransfer.NONE;
        // Always execute on the throwaway copy: that is also how preview learns getContainer().
        FluidStack drained = item.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return ContainerTransfer.NONE;
        int moved = drained.getAmount();
        if (execute) {
            moved = fill(tank, drained, IFluidHandler.FluidAction.EXECUTE);
            if (moved < drained.getAmount()) {
                item.fill(new FluidStack(drained.getFluid(), drained.getAmount() - moved),
                    IFluidHandler.FluidAction.EXECUTE);
            }
        }
        return new ContainerTransfer(moved, item.getContainer());
    }

    private static ContainerTransfer drainTank(ItemStack container, IFluidHandler tank, int maxAmount) {
        return drainTank(container, tank, maxAmount, true);
    }

    private static ContainerTransfer drainTank(ItemStack container, IFluidHandler tank, int maxAmount,
                                               boolean execute) {
        if (container == null || container.isEmpty() || tank == null || maxAmount <= 0) {
            return ContainerTransfer.NONE;
        }
        ItemStack single = container.copyWithCount(1);
        IFluidHandlerItem item = single.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
            .orElse(null);
        if (item == null) return ContainerTransfer.NONE;
        FluidStack available = drain(tank, maxAmount, IFluidHandler.FluidAction.SIMULATE);
        if (available.isEmpty()) return ContainerTransfer.NONE;
        int accepted = item.fill(available, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) return ContainerTransfer.NONE;
        if (!execute) {
            int simulated = item.fill(new FluidStack(available.getFluid(), accepted),
                IFluidHandler.FluidAction.EXECUTE);
            return simulated <= 0
                ? ContainerTransfer.NONE : new ContainerTransfer(simulated, item.getContainer());
        }
        FluidStack drained = drain(tank, accepted, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return ContainerTransfer.NONE;
        int moved = item.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        if (moved < drained.getAmount()) {
            fill(tank, new FluidStack(drained.getFluid(), drained.getAmount() - moved),
                IFluidHandler.FluidAction.EXECUTE);
        }
        return moved <= 0
            ? ContainerTransfer.NONE : new ContainerTransfer(moved, item.getContainer());
    }

    /** HBM tanks use their internal surface (no external pressure gate); foreign tanks stay public. */
    private static int fill(IFluidHandler tank, FluidStack resource, IFluidHandler.FluidAction action) {
        if (tank instanceof InternalFluidHandler internal) {
            return internal.fillInternal(resource, action);
        }
        return tank.fill(resource, action);
    }

    private static FluidStack drain(IFluidHandler tank, int maxAmount,
                                    IFluidHandler.FluidAction action) {
        if (tank instanceof InternalFluidHandler internal) {
            return internal.drainInternal(maxAmount, action);
        }
        return tank.drain(maxAmount, action);
    }

    /** Moves FE from the machine buffer into an energy item. Returns FE moved. */
    public static int chargeItem(MachineHost host, ItemStack stack, int maxAmount) {
        if (host == null || stack == null || stack.isEmpty() || maxAmount <= 0) return 0;
        IEnergyStorage storage = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (storage == null || !storage.canReceive()) return 0;
        int accepted = storage.receiveEnergy(maxAmount, true);
        if (accepted <= 0) return 0;
        long available = host.extractEnergyLong(accepted);
        if (available <= 0) return 0;
        return storage.receiveEnergy((int) Math.min(Integer.MAX_VALUE, available), false);
    }

    /** Moves FE from an energy item into the machine buffer. Returns FE moved. */
    public static int dischargeItem(MachineHost host, ItemStack stack, int maxAmount) {
        if (host == null || stack == null || stack.isEmpty() || maxAmount <= 0) return 0;
        IEnergyStorage storage = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (storage == null || !storage.canExtract()) return 0;
        int extracted = storage.extractEnergy(maxAmount, true);
        if (extracted <= 0) return 0;
        long accepted = host.receiveEnergyLong(extracted);
        if (accepted <= 0) return 0;
        return storage.extractEnergy((int) Math.min(Integer.MAX_VALUE, accepted), false);
    }
}
