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
import org.ffp.hbm1201machine.common.machine.behavior.FilingCabinetBehavior;

/** Eight slots in a 2x4 grid, matching the old ContainerFileCabinet. */
public class FilingCabinetMenu extends BaseMenu {

    private final MachineBlockEntity be;
    private final IItemHandler machineInventory;

    public FilingCabinetMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FilingCabinetMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FILING_CABINET.get(), windowId);
        this.be = be;
        this.machineInventory = be.behavior() instanceof FilingCabinetBehavior cabinet
            ? cabinet.inventory() : new ItemStackHandler(FilingCabinetBehavior.SLOTS);

        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 4; col++) {
                addSlot(new SlotItemHandler(machineInventory, col + row * 4,
                    53 + col * 18, 18 + row * 36));
            }
        }
        addPlayerInventory(inventory, 88, 146);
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
        if (index < FilingCabinetBehavior.SLOTS) {
            moved = moveItemStackTo(stack, FilingCabinetBehavior.SLOTS, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, FilingCabinetBehavior.SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
