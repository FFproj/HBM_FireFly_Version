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
import org.ffp.hbm1201machine.common.machine.behavior.TapeDriveBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerTapeDrive} (176x186): 2x6 drive slots at (35,27), inventory at (8,104). */
public class TapeDriveMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = TapeDriveBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final TapeDriveBehavior behavior;
    private final IItemHandler machineInventory;

    public TapeDriveMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public TapeDriveMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.TAPE_DRIVE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof TapeDriveBehavior drive ? drive : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 6; col++) {
                addSlot(new SlotItemHandler(machineInventory, col + row * 6,
                    35 + col * 18, 27 + row * 18));
            }
        }
        addPlayerInventory(inventory, 104, 162);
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
        } else {
            moved = moveItemStackTo(stack, 0, MACHINE_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
