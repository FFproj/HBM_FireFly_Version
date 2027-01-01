package org.ffp.hbm1201nuclear.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201nuclear.common.blockentity.NukeN2BlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old {@code ContainerNukeN2} (176x222): twelve charge slots in a 3×4 grid on the right side.
 */
public class NukeN2Menu extends AbstractContainerMenu {

    public static final int COMPONENT_SLOTS = NukeN2BlockEntity.SLOTS;

    private final Container nukeN2;
    private final ContainerLevelAccess access;

    public NukeN2Menu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    public NukeN2Menu(int containerId, Inventory inventory, NukeN2BlockEntity nukeN2) {
        this(containerId, inventory, nukeN2.items(), nukeN2.getBlockPos());
    }

    public NukeN2Menu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, resolve(inventory, pos), pos);
    }

    private NukeN2Menu(int containerId, Inventory inventory, Container container, BlockPos pos) {
        super(ModMenus.NUKE_N2.get(), containerId);
        this.nukeN2 = container;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(container, row * 3 + col, 98 + col * 18, 36 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        }
    }

    private static Container resolve(Inventory inventory, BlockPos pos) {
        BlockEntity be = inventory.player.level().getBlockEntity(pos);
        if (be instanceof NukeN2BlockEntity nukeN2) return nukeN2.items();
        return new SimpleContainer(COMPONENT_SLOTS);
    }

    /** Client-side readiness read from the synced slots. */
    public boolean isReady() {
        for (int slot = 0; slot < COMPONENT_SLOTS; slot++) {
            if (!slotItem(slot).is(ModItems.N2_CHARGE.get())) return false;
        }
        return true;
    }

    /** Number of slots holding an N² charge, used by the old rising charge bar. */
    public int chargeCount() {
        int count = 0;
        for (int slot = 0; slot < COMPONENT_SLOTS; slot++) {
            if (slotItem(slot).is(ModItems.N2_CHARGE.get())) count++;
        }
        return count;
    }

    public ItemStack slotItem(int index) {
        return getSlot(index).getItem();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < COMPONENT_SLOTS) {
            if (!moveItemStackTo(stack, COMPONENT_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Old container refused shift-inserting into the mine.
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.NUKE_N2.get());
    }

    public Container container() {
        return nukeN2;
    }
}
