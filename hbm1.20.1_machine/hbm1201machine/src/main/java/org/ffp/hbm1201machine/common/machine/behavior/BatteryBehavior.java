package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.energy.EnergyPriority;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.api.machine.SidedItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.BatteryMenu;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Multi-capacity energy buffer, ported from old {@code TileEntityMachineBattery}. One behaviour
 * serves potato/1M/50M/25G/1T batteries; capacity and transfer rates come from the machine
 * definition.
 *
 * <ul>
 *   <li>slot 0 discharges an item into the buffer, slot 1 charges an item from the buffer;</li>
 *   <li>redstone off selects {@code redLow}, redstone on selects {@code redHigh}:
 *       0 input, 1 buffer, 2 output, 3 nothing;</li>
 *   <li>provider speed = capacity/600, receiver speed = capacity/200;</li>
 *   <li>automation: DOWN both slots, UP slot 0, horizontal sides slot 1; a slot-0 battery may
 *       only be pulled when empty, a slot-1 battery only when full.</li>
 * </ul>
 */
public class BatteryBehavior implements MachineBehavior {

    public static final List<String> MACHINES = List.of(
        "machine_battery_potato",
        "machine_battery",
        "machine_lithium_battery",
        "machine_schrabidium_battery",
        "machine_dineutronium_battery"
    );

    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int SLOT_COUNT = 2;

    public static final int MODE_INPUT = 0;
    public static final int MODE_BUFFER = 1;
    public static final int MODE_OUTPUT = 2;
    public static final int MODE_NONE = 3;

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

    private final SidedItemHandler sided = buildSided();

    private SidedItemHandler buildSided() {
        SidedItemHandler.Builder b = SidedItemHandler.builder(inventory)
            .insert(Direction.DOWN, INPUT_SLOT, OUTPUT_SLOT)
            .extract(Direction.DOWN, INPUT_SLOT, OUTPUT_SLOT)
            .insert(Direction.UP, INPUT_SLOT)
            .extract(Direction.UP, INPUT_SLOT);
        for (Direction side : Direction.values()) {
            if (!side.getAxis().isHorizontal()) continue;
            b.insert(side, OUTPUT_SLOT).extract(side, OUTPUT_SLOT);
        }
        return b.build();
    }

    private int redLow = MODE_INPUT;
    private int redHigh = MODE_OUTPUT;
    private EnergyPriority priority = EnergyPriority.LOW;
    private int mode = MODE_INPUT;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int redLow() {
        return redLow;
    }

    public int redHigh() {
        return redHigh;
    }

    public EnergyPriority priority() {
        return priority;
    }

    public int mode() {
        return mode;
    }

    /** Unpowered I/O mode cycle: input -> buffer -> output -> none. */
    public void cycleLow() {
        redLow = (clampMode(redLow) + 1) & 3;
        dirty = true;
    }

    /** Powered I/O mode cycle: input -> buffer -> output -> none. */
    public void cycleHigh() {
        redHigh = (clampMode(redHigh) + 1) & 3;
        dirty = true;
    }

    /** Priority cycle: LOW -> NORMAL -> HIGH -> LOW (LOWEST/HIGHEST are not selectable). */
    public void cyclePriority() {
        priority = switch (priority) {
            case LOW -> EnergyPriority.NORMAL;
            case NORMAL -> EnergyPriority.HIGH;
            default -> EnergyPriority.LOW;
        };
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        if (priority == EnergyPriority.LOWEST || priority == EnergyPriority.HIGHEST) {
            priority = EnergyPriority.LOW;
        }
        int low = clampMode(redLow);
        int high = clampMode(redHigh);
        mode = level.hasNeighborSignal(be.getBlockPos()) ? high : low;
        be.setEnergyAccess(mode == MODE_INPUT || mode == MODE_BUFFER,
            mode == MODE_OUTPUT || mode == MODE_BUFFER);
        be.setEnergyPriority(priority);

        boolean changed = dischargeItem(be);
        changed |= chargeItem(be);
        if (changed) be.setChanged();
    }

    private boolean dischargeItem(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(INPUT_SLOT);
        if (stack.isEmpty()) return false;
        long space = be.getMaxEnergyStoredLong() - be.getEnergyStoredLong();
        if (space <= 0) return false;
        int moved = MachineItemInteractions.dischargeItem(
            be, stack, (int) Math.min(space, Integer.MAX_VALUE));
        if (moved <= 0) return false;
        inventory.setStackInSlot(INPUT_SLOT, stack);
        return true;
    }

    private boolean chargeItem(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(OUTPUT_SLOT);
        if (stack.isEmpty()) return false;
        long available = be.getEnergyStoredLong();
        if (available <= 0) return false;
        int moved = MachineItemInteractions.chargeItem(
            be, stack, (int) Math.min(available, Integer.MAX_VALUE));
        if (moved <= 0) return false;
        inventory.setStackInSlot(OUTPUT_SLOT, stack);
        return true;
    }

    private static int clampMode(int mode) {
        return mode < 0 || mode > MODE_NONE ? MODE_INPUT : mode;
    }

    private boolean canPull(int slot, ItemStack stack) {
        IEnergyStorage storage = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (storage == null) return false;
        if (slot == INPUT_SLOT) return storage.getEnergyStored() <= 0;
        if (slot == OUTPUT_SLOT) return storage.getEnergyStored() >= storage.getMaxEnergyStored();
        return false;
    }

    @Override
    public ItemStackHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        IItemHandler base = sided.forSide(side);
        // No declared access on this face: expose no capability (分析/243).
        if (base == null) return null;
        if (side == null) return base;
        return new IItemHandler() {
            @Override public int getSlots() { return base.getSlots(); }
            @Override public @NotNull ItemStack getStackInSlot(int slot) { return base.getStackInSlot(slot); }
            @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                return base.insertItem(slot, stack, simulate);
            }
            @Override public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                return canPull(slot, base.getStackInSlot(slot))
                    ? base.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
            @Override public int getSlotLimit(int slot) { return base.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return base.isItemValid(slot, stack);
            }
        };
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new BatteryMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("redLow", redLow);
        tag.putInt("redHigh", redHigh);
        tag.putByte("priority", (byte) priority.ordinal());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        redLow = clampMode(tag.getInt("redLow"));
        redHigh = clampMode(tag.getInt("redHigh"));
        int p = tag.contains("priority") ? tag.getByte("priority") : EnergyPriority.LOW.ordinal();
        priority = p >= 0 && p < EnergyPriority.values().length
            ? EnergyPriority.values()[p] : EnergyPriority.LOW;
    }
}
