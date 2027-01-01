package org.ffp.hbm1201machine.common.menu;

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
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.PumpElectricBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Menu for the electric water pump: water amount, FE buffer and running state. No item slots.
 * Both buffers exceed the 16-bit data-slot range (water up to 1,000,000 mB), so each is split
 * across two indices; the capacities are static and read from the client-side instances directly.
 */
public class PumpElectricMenu extends BaseMenu {

    /** Slot 0 is the battery; player slots follow. */
    public static final int BATTERY_SLOT = 0;

    private final MachineBlockEntity be;
    @Nullable
    private final PumpElectricBehavior behavior;
    private final IItemHandler batteryInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle water;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle running;

    public PumpElectricMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public PumpElectricMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.PUMP_ELECTRIC.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof PumpElectricBehavior pump ? pump : null;
        this.batteryInventory = behavior != null ? behavior.batteryInventory() : new ItemStackHandler(1);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.water = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);
        addSlot(new SlotItemHandler(batteryInventory, 0, 8, 17));
        addPlayerInventory(inventory);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == BATTERY_SLOT) {
            if (!moveItemStackTo(stack, BATTERY_SLOT + 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if (batteryInventory.isItemValid(BATTERY_SLOT, stack)) {
            if (!moveItemStackTo(stack, BATTERY_SLOT, BATTERY_SLOT + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Synced battery stack (client and server read the same slot). */
    public ItemStack batteryStack() {
        return getSlot(BATTERY_SLOT).getItem();
    }

    public int water() {
        return (int) longAt(data, water.index());
    }

    public int waterCapacity() {
        return behavior == null ? 0 : behavior.tank().getCapacity();
    }

    public long energy() {
        return longAt(data, energy.index());
    }

    public long energyMax() {
        return be.getMaxEnergyStoredLong();
    }

    public boolean isRunning() {
        return data.get(running.index()) != 0;
    }

    public double waterRatio() {
        int capacity = waterCapacity();
        return capacity <= 0 ? 0.0 : (double) water() / (double) capacity;
    }

    public double energyRatio() {
        long max = energyMax();
        return max <= 0 ? 0.0 : (double) energy() / (double) max;
    }

}
