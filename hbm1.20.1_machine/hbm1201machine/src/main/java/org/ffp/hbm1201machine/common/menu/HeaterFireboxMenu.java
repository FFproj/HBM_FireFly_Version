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
import org.ffp.hbm1201machine.common.machine.behavior.HeaterFireboxBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the solid-fuel firebox: two fuel slots + heat/burn bars. */
public class HeaterFireboxMenu extends BaseMenu {

    public static final int SLOT_COUNT = 2;

    private final MachineBlockEntity be;
    @Nullable
    private final HeaterFireboxBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle burn;
    private final MenuDataBuilder.Handle maxBurn;
    private final MenuDataBuilder.Handle burnHeat;
    private final MenuDataBuilder.Handle on;

    public HeaterFireboxMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public HeaterFireboxMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.HEATER_FIREBOX.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof HeaterFireboxBehavior firebox ? firebox : null;
        if (this.behavior != null) this.behavior.onMenuOpened();
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.heat = builder.longValue(() -> behavior == null ? 0L : behavior.heat());
        this.burn = builder.intValue(() -> behavior == null ? 0 : behavior.burnTime());
        this.maxBurn = builder.intValue(() -> behavior == null ? 0 : behavior.maxBurnTime());
        this.burnHeat = builder.intValue(() -> behavior == null ? 0 : behavior.burnHeat());
        this.on = builder.intValue(() -> behavior != null && behavior.isOn() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);
        addSlot(new SlotItemHandler(machineInventory, 0, 44, 27));
        addSlot(new SlotItemHandler(machineInventory, 1, 62, 27));
        addPlayerInventory(inventory, 86, 144);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public void removed(Player player) {
        if (behavior != null) behavior.onMenuClosed();
        super.removed(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved = index < SLOT_COUNT
            ? moveItemStackTo(stack, SLOT_COUNT, slots.size(), true)
            : moveItemStackTo(stack, 0, SLOT_COUNT, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long heat() {
        return longAt(data, heat.index());
    }

    public int burnTime() {
        return data.get(burn.index());
    }

    public int maxBurnTime() {
        return Math.max(1, data.get(maxBurn.index()));
    }

    public int burnHeat() {
        return data.get(burnHeat.index());
    }

    public boolean isOn() {
        return data.get(on.index()) != 0;
    }
}
