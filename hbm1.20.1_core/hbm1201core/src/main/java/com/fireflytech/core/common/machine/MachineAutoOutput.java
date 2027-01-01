package com.fireflytech.core.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import com.fireflytech.core.api.machine.MachineHost;

/**
 * Pushes machine outputs into adjacent blocks (分析/242 §1.4). Callers choose the slots/tank;
 * the helpers try all six neighbours and simulate before extracting, so nothing is voided when
 * the target refuses the transfer.
 */
public final class MachineAutoOutput {

    private MachineAutoOutput() {
    }

    /** Moves items from the given output slots into adjacent item handlers. Returns items moved. */
    public static int items(Level level, BlockPos pos, IItemHandler inventory, int... outputSlots) {
        if (level == null || inventory == null || outputSlots == null) return 0;
        int moved = 0;
        for (Direction direction : Direction.values()) {
            IItemHandler target = targetItems(level, pos, direction);
            if (target == null) continue;
            for (int slot : outputSlots) {
                if (slot < 0 || slot >= inventory.getSlots()) continue;
                ItemStack available = inventory.extractItem(slot, 64, true);
                if (available.isEmpty()) continue;
                ItemStack remainder = ItemHandlerHelper.insertItem(target, available, true);
                int accepted = available.getCount() - remainder.getCount();
                if (accepted <= 0) continue;
                ItemStack extracted = inventory.extractItem(slot, accepted, false);
                ItemStack left = ItemHandlerHelper.insertItem(target, extracted, false);
                if (!left.isEmpty()) inventory.insertItem(slot, left, false);
                moved += extracted.getCount() - left.getCount();
            }
        }
        return moved;
    }

    /** Drains the tank into adjacent fluid handlers. Returns mB moved. */
    public static int fluid(Level level, BlockPos pos, IFluidHandler tank) {
        if (level == null || tank == null) return 0;
        int moved = 0;
        for (Direction direction : Direction.values()) {
            IFluidHandler target = targetFluid(level, pos, direction);
            if (target == null) continue;
            FluidStack available = tank.drain(1_000, IFluidHandler.FluidAction.SIMULATE);
            if (available.isEmpty()) continue;
            int accepted = target.fill(available, IFluidHandler.FluidAction.SIMULATE);
            if (accepted <= 0) continue;
            FluidStack drained = tank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
            int filled = target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            if (filled < drained.getAmount()) {
                tank.fill(new FluidStack(drained.getFluid(), drained.getAmount() - filled),
                    IFluidHandler.FluidAction.EXECUTE);
            }
            moved += filled;
        }
        return moved;
    }

    /** Pushes buffered FE into adjacent receivers. Returns FE moved. */
    public static int energy(MachineHost host, long maxAmount) {
        Level level = host == null ? null : host.getLevel();
        if (level == null || level.isClientSide || maxAmount <= 0) return 0;
        long moved = 0;
        for (Direction direction : Direction.values()) {
            BlockEntity be = level.getBlockEntity(host.getBlockPos().relative(direction));
            if (be == null) continue;
            IEnergyStorage target = be.getCapability(ForgeCapabilities.ENERGY,
                direction.getOpposite()).orElse(null);
            if (target == null || !target.canReceive()) continue;
            long available = Math.min(maxAmount - moved, host.getEnergyStoredLong());
            if (available <= 0) break;
            int accepted = target.receiveEnergy((int) Math.min(Integer.MAX_VALUE, available), true);
            if (accepted <= 0) continue;
            long taken = host.extractEnergyLong(accepted);
            if (taken <= 0) continue;
            int filled = target.receiveEnergy((int) Math.min(Integer.MAX_VALUE, taken), false);
            moved += filled;
        }
        return (int) Math.min(Integer.MAX_VALUE, moved);
    }

    private static IItemHandler targetItems(Level level, BlockPos pos, Direction direction) {
        BlockEntity be = level.getBlockEntity(pos.relative(direction));
        if (be == null) return null;
        return be.getCapability(ForgeCapabilities.ITEM_HANDLER,
            direction.getOpposite()).orElse(null);
    }

    private static IFluidHandler targetFluid(Level level, BlockPos pos, Direction direction) {
        BlockEntity be = level.getBlockEntity(pos.relative(direction));
        if (be == null) return null;
        return be.getCapability(ForgeCapabilities.FLUID_HANDLER,
            direction.getOpposite()).orElse(null);
    }
}
