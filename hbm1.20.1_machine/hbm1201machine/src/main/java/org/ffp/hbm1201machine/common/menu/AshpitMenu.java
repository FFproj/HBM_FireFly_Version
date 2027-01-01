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
import com.fireflytech.core.common.menu.BaseMenu;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.AshpitBehavior;

/** Old {@code ContainerAshpit}: five take-only ash slots, 176x168 panel. */
public class AshpitMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = AshpitBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @org.jetbrains.annotations.Nullable
    private final AshpitBehavior behavior;
    private final IItemHandler machineInventory;

    public AshpitMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public AshpitMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ASHPIT.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof AshpitBehavior ashpit ? ashpit : null;
        if (this.behavior != null) this.behavior.onMenuOpened();
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(AshpitBehavior.SLOT_COUNT);
        for (int i = 0; i < AshpitBehavior.SLOT_COUNT; i++) {
            addSlot(new OutputSlot(machineInventory, i, 44 + i * 18, 27));
        }
        addPlayerInventory(inventory, 86);
    }

    @Override
    public void removed(Player player) {
        if (behavior != null) behavior.onMenuClosed();
        super.removed(player);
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
        if (index >= MACHINE_SLOTS) return ItemStack.EMPTY; // ash slots are output-only
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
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
}
