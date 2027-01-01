package org.ffp.hbm1201machine.common.machine.behavior;

import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.BatteryItem;
import org.ffp.hbm1201machine.common.menu.BatterySocketMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Battery socket, ported from old {@code TileEntityBatterySocket}. The battery item is the buffer:
 * the socket has no FE storage of its own, and bridges the item's charge to the six neighbouring
 * energy handlers (cables or machine buffers) each tick.
 *
 * <ul>
 *   <li>one slot, accepts any item with an {@code IEnergyStorage} capability;</li>
 *   <li>{@code redLow}/{@code redHigh} pick input / buffer / output / none from the redstone
 *       signal; defaults are input (0) and output (2), like the old tile;</li>
 *   <li>the 20-tick moving average delta is kept for the GUI tooltip;</li>
 *   <li>the old schrabidium discharge explosion is intentionally not ported yet.</li>
 * </ul>
 */
public final class BatterySocketBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_battery_socket";

    public static final int SLOT_COUNT = 1;
    public static final int MODE_INPUT = 0;
    public static final int MODE_BUFFER = 1;
    public static final int MODE_OUTPUT = 2;
    public static final int MODE_NONE = 3;

    /** First-pass 1x1 shell: bridge the six direct neighbours (the old 3x3 shell is deferred). */
    private static final int[][] CONNECTIONS = {
        {-1, 0, 0}, {1, 0, 0}, {0, 0, -1}, {0, 0, 1}, {0, -1, 0}, {0, 1, 0}
    };

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Old {@code canExtractItem}: output may release an empty battery, input a full one. */
    private final IItemHandler sided = new IItemHandler() {
        @Override public int getSlots() { return SLOT_COUNT; }
        @Override public @NotNull ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }
        @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack,
                                                       boolean simulate) {
            return inventory.insertItem(slot, stack, simulate);
        }
        @Override public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty() || !canExtract(stack)) return ItemStack.EMPTY;
            return inventory.extractItem(slot, amount, simulate);
        }
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return inventory.isItemValid(slot, stack);
        }
    };

    private int redLow = MODE_INPUT;
    private int redHigh = MODE_OUTPUT;
    private int lastMode = MODE_INPUT;
    private boolean dirty;

    private final long[] log = new long[20];
    private long delta;
    private long previousCharge;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int redLow() {
        return redLow;
    }

    public int redHigh() {
        return redHigh;
    }

    public long delta() {
        return delta;
    }

    public int charge() {
        return chargeOf(inventory.getStackInSlot(0));
    }

    public int maxCharge() {
        return maxOf(inventory.getStackInSlot(0));
    }

    public int mode(boolean powered) {
        return powered ? redHigh : redLow;
    }

    public void cycleLow() {
        redLow = (redLow + 1) & 3;
        dirty = true;
    }

    public void cycleHigh() {
        redHigh = (redHigh + 1) & 3;
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        ItemStack stack = inventory.getStackInSlot(0);
        IEnergyStorage battery = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        int mode = mode(level.hasNeighborSignal(be.getBlockPos()));
        lastMode = mode;
        boolean moved = false;

        if (battery != null && mode != MODE_NONE) {
            if (mode == MODE_INPUT || mode == MODE_BUFFER) {
                moved |= pull(level, be.getBlockPos(), battery);
            }
            if (mode == MODE_OUTPUT || mode == MODE_BUFFER) {
                moved |= push(level, be.getBlockPos(), battery);
            }
        }

        long charge = battery == null ? 0L : battery.getEnergyStored();
        long avg = (charge + previousCharge) / 2L;
        delta = avg - log[0];
        System.arraycopy(log, 1, log, 0, log.length - 1);
        log[log.length - 1] = avg;
        previousCharge = charge;

        if (moved || dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Take FE from neighbouring handlers into the battery item, up to its receive rate. */
    private static boolean pull(Level level, BlockPos pos, IEnergyStorage battery) {
        int budget = battery.receiveEnergy(Integer.MAX_VALUE, true);
        if (budget <= 0) return false;
        boolean moved = false;
        for (int[] offset : CONNECTIONS) {
            if (budget <= 0) break;
            IEnergyStorage other = neighbour(level, pos, offset);
            if (other == null || !other.canExtract()) continue;
            int available = other.extractEnergy(budget, true);
            if (available <= 0) continue;
            int accepted = Math.min(available, battery.receiveEnergy(available, true));
            if (accepted <= 0) continue;
            int taken = other.extractEnergy(accepted, false);
            int stored = battery.receiveEnergy(taken, false);
            budget -= stored;
            moved |= stored > 0;
        }
        return moved;
    }

    /** Push FE from the battery item into neighbouring handlers, up to its extract rate. */
    private static boolean push(Level level, BlockPos pos, IEnergyStorage battery) {
        int budget = battery.extractEnergy(Integer.MAX_VALUE, true);
        if (budget <= 0) return false;
        boolean moved = false;
        for (int[] offset : CONNECTIONS) {
            if (budget <= 0) break;
            IEnergyStorage other = neighbour(level, pos, offset);
            if (other == null || !other.canReceive()) continue;
            int wanted = Math.min(budget, other.receiveEnergy(budget, true));
            if (wanted <= 0) continue;
            int available = battery.extractEnergy(wanted, true);
            if (available <= 0) continue;
            int taken = battery.extractEnergy(available, false);
            int accepted = other.receiveEnergy(taken, false);
            if (accepted < taken) battery.receiveEnergy(taken - accepted, false);
            budget -= accepted;
            moved |= accepted > 0;
        }
        return moved;
    }

    private static @Nullable IEnergyStorage neighbour(Level level, BlockPos pos, int[] offset) {
        BlockEntity be = level.getBlockEntity(pos.offset(offset[0], offset[1], offset[2]));
        if (be == null) return null;
        return be.getCapability(ForgeCapabilities.ENERGY).orElse(null);
    }

    /** Only the battery item itself is released by automation; the player can always take it. */
    private boolean canExtract(ItemStack stack) {
        IEnergyStorage battery = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (battery == null) return true;
        return (lastMode == MODE_OUTPUT && battery.getEnergyStored() == 0)
            || (lastMode == MODE_INPUT
                && battery.getEnergyStored() >= battery.getMaxEnergyStored());
    }

    private static int chargeOf(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.ENERGY)
            .map(IEnergyStorage::getEnergyStored).orElse(0);
    }

    private static int maxOf(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.ENERGY)
            .map(IEnergyStorage::getMaxEnergyStored).orElse(0);
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory,
                                            MachineHost be) {
        return new BatterySocketMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("redLow", redLow);
        tag.putInt("redHigh", redHigh);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        redLow = tag.getInt("redLow");
        redHigh = tag.getInt("redHigh");
        if (redLow < 0 || redLow > 3) redLow = MODE_INPUT;
        if (redHigh < 0 || redHigh > 3) redHigh = MODE_OUTPUT;
    }
}
