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
import org.ffp.hbm1201machine.common.machine.behavior.AutocrafterBehavior;
import org.jetbrains.annotations.Nullable;

/** Auto-crafter menu (old {@code ContainerAutocrafter}: 21 machine slots, 176x240 GUI). */
public class AutocrafterMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = AutocrafterBehavior.SLOT_COUNT;
    public static final int BUTTON_NEXT_RECIPE = 0;

    private final MachineBlockEntity be;
    @Nullable
    private final AutocrafterBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle recipeCount;
    private final MenuDataBuilder.Handle recipeIndex;

    public AutocrafterMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public AutocrafterMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.AUTOCRAFTER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof AutocrafterBehavior autocrafter ? autocrafter : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(AutocrafterBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.recipeCount = builder.intValue(
            () -> behavior == null ? 0 : behavior.recipeCount());
        this.recipeIndex = builder.intValue(
            () -> behavior == null ? 0 : behavior.recipeIndex());
        this.data = builder.build();
        addDataSlots(data);

        for (int i = 0; i < 9; i++) {
            int x = 44 + (i % 3) * 18;
            int y = 22 + (i / 3) * 18;
            addSlot(new GhostSlot(machineInventory, AutocrafterBehavior.TEMPLATE_START + i, x, y, true));
        }
        addSlot(new GhostSlot(machineInventory, AutocrafterBehavior.PREVIEW, 116, 40, false));
        for (int i = 0; i < 9; i++) {
            int x = 44 + (i % 3) * 18;
            int y = 86 + (i / 3) * 18;
            addSlot(new SlotItemHandler(machineInventory, AutocrafterBehavior.GRID_START + i, x, y));
        }
        addSlot(new OutputSlot(machineInventory, AutocrafterBehavior.OUTPUT, 116, 104));
        addSlot(new SlotItemHandler(machineInventory, AutocrafterBehavior.BATTERY, 17, 99));
        addPlayerInventory(inventory, 158);
    }

    public long power() {
        return longAt(data, power.index());
    }

    public int recipeCount() {
        return data.get(recipeCount.index());
    }

    public int recipeIndex() {
        return data.get(recipeIndex.index());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_NEXT_RECIPE || behavior == null) return false;
        behavior.nextRecipe();
        return true;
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
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, AutocrafterBehavior.BATTERY,
                AutocrafterBehavior.BATTERY + 1, false);
        } else {
            moved = moveItemStackTo(stack, AutocrafterBehavior.GRID_START,
                AutocrafterBehavior.OUTPUT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Template slots can be filled but not taken; the preview slot is fully read-only. */
    private static final class GhostSlot extends SlotItemHandler {
        private final boolean editable;

        private GhostSlot(IItemHandler handler, int index, int x, int y, boolean editable) {
            super(handler, index, x, y);
            this.editable = editable;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return editable;
        }
    }

    private static final class OutputSlot extends SlotItemHandler {
        private OutputSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

}
