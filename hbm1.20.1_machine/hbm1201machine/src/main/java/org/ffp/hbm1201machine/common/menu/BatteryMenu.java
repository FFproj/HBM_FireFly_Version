package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.BatteryBehavior;
import org.jetbrains.annotations.Nullable;

/** Shared menu for the old {@code MachineBattery} family (2 item slots + energy/redstone bar). */
public class BatteryMenu extends BaseMenu {

    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int MACHINE_SLOTS = 2;
    public static final int BUTTON_RED_LOW = 0;
    public static final int BUTTON_RED_HIGH = 1;
    public static final int BUTTON_PRIORITY = 2;

    private final MachineBlockEntity be;
    @Nullable
    private final BatteryBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle redLow;
    private final MenuDataBuilder.Handle redHigh;
    private final MenuDataBuilder.Handle priority;
    private final MenuDataBuilder.Handle mode;

    public BatteryMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public BatteryMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.BATTERY.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof BatteryBehavior battery ? battery : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(BatteryBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.redLow = builder.intValue(() -> behavior == null ? 0 : behavior.redLow());
        this.redHigh = builder.intValue(() -> behavior == null ? 0 : behavior.redHigh());
        this.priority = builder.intValue(
            () -> behavior == null ? 0 : behavior.priority().ordinal());
        this.mode = builder.intValue(() -> behavior == null ? 0 : behavior.mode());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, INPUT_SLOT, 26, 17));
        addSlot(new SlotItemHandler(machineInventory, OUTPUT_SLOT, 26, 53));
        addPlayerInventory(inventory, 84, 142);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        switch (id) {
            case BUTTON_RED_LOW -> behavior.cycleLow();
            case BUTTON_RED_HIGH -> behavior.cycleHigh();
            case BUTTON_PRIORITY -> behavior.cyclePriority();
            default -> {
                return false;
            }
        }
        be.setChanged();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() {
        return longAt(data, energy.index());
    }

    public long capacity() {
        return be.getMaxEnergyStoredLong();
    }

    public int redLow() {
        return data.get(redLow.index());
    }

    public int redHigh() {
        return data.get(redHigh.index());
    }

    public int priority() {
        return data.get(priority.index());
    }

    public int mode() {
        return data.get(mode.index());
    }
}
