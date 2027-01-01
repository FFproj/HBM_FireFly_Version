package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.common.menu.BaseMenu;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.SatDockBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerSatDock}: 15 take-only cargo slots at 62..134 / 17,35,53 plus the chip slot
 * at (26,35); 176x168 panel.
 */
public class SatDockMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = SatDockBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final SatDockBehavior behavior;
    private final IItemHandler machineInventory;

    public SatDockMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SatDockMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.SAT_DOCK.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof SatDockBehavior dock ? dock : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(SatDockBehavior.SLOT_COUNT);
        for (int i = 0; i < SatDockBehavior.OUTPUT_SLOTS; i++) {
            int x = 62 + (i % 5) * 18;
            int y = 17 + (i / 5) * 18;
            addSlot(new OutputSlot(machineInventory, i, x, y));
        }
        addSlot(new ChipSlot(machineInventory, SatDockBehavior.CHIP_SLOT, 26, 35));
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
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // Only the chip slot accepts player items; cargo slots are take-only.
            if (!moveItemStackTo(stack, SatDockBehavior.CHIP_SLOT, MACHINE_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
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

    private static final class ChipSlot extends SlotItemHandler {
        private ChipSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !stack.isEmpty() && stack.getItem() instanceof ISatChip;
        }
    }
}
