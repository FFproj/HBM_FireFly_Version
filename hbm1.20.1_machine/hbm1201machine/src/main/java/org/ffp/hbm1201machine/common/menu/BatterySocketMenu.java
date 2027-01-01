package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.BatterySocketBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerBatterySocket}: one battery slot at (35,35), player inventory at 99/157.
 * GUI 176x181; the low/high mode buttons sit at y=16 and y=52.
 */
public class BatterySocketMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = BatterySocketBehavior.SLOT_COUNT;
    public static final int BUTTON_LOW = 0;
    public static final int BUTTON_HIGH = 1;

    private final MachineBlockEntity be;
    @Nullable
    private final BatterySocketBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle charge;
    private final MenuDataBuilder.Handle maxCharge;
    private final MenuDataBuilder.Handle delta;
    private final MenuDataBuilder.Handle redLow;
    private final MenuDataBuilder.Handle redHigh;

    public BatterySocketMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public BatterySocketMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.BATTERY_SOCKET.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof BatterySocketBehavior socket ? socket : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.charge = builder.intValue(() -> behavior == null ? 0 : behavior.charge());
        this.maxCharge = builder.intValue(() -> behavior == null ? 0 : behavior.maxCharge());
        this.delta = builder.intValue(() -> behavior == null ? 0
            : (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, behavior.delta())));
        this.redLow = builder.intValue(() -> behavior == null ? 0 : behavior.redLow());
        this.redHigh = builder.intValue(() -> behavior == null ? 2 : behavior.redHigh());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, 0, 35, 35));
        addPlayerInventory(inventory, 99, 157);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == BUTTON_LOW) {
            behavior.cycleLow();
            return true;
        }
        if (id == BUTTON_HIGH) {
            behavior.cycleHigh();
            return true;
        }
        return false;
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
        } else {
            moved = moveItemStackTo(stack, 0, MACHINE_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int charge() {
        return data.get(charge.index());
    }

    public int maxCharge() {
        return data.get(maxCharge.index());
    }

    public int delta() {
        return data.get(delta.index());
    }

    public int redLow() {
        return data.get(redLow.index());
    }

    public int redHigh() {
        return data.get(redHigh.index());
    }
}
