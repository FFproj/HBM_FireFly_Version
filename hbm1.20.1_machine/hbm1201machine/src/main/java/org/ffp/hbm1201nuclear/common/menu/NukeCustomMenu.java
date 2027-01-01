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
import org.ffp.hbm1201nuclear.common.blockentity.NukeCustomBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.nuke.CustomNukeData;

/**
 * Old {@code ContainerNukeCustom} (176x222): 27 rod slots in a 9×3 grid.
 *
 * <p>The old container allowed shift-inserting items into the bomb as well, because every item is
 * data-driven rather than slot-typed.</p>
 */
public class NukeCustomMenu extends AbstractContainerMenu {

    public static final int SLOTS = NukeCustomBlockEntity.SLOTS;

    private final Container container;
    private final ContainerLevelAccess access;

    public NukeCustomMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    public NukeCustomMenu(int containerId, Inventory inventory, NukeCustomBlockEntity be) {
        this(containerId, inventory, be.items(), be.getBlockPos());
    }

    public NukeCustomMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, resolve(inventory, pos), pos);
    }

    private NukeCustomMenu(int containerId, Inventory inventory, Container container,
                           BlockPos pos) {
        super(org.ffp.hbm1201machine.common.init.ModMenus.NUKE_CUSTOM.get(), containerId);
        this.container = container;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(container, row * 9 + col, 8 + col * 18, 18 + row * 18));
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
        if (be instanceof NukeCustomBlockEntity custom) return custom.items();
        return new SimpleContainer(SLOTS);
    }

    public CustomNukeData.Stats stats() {
        return CustomNukeData.compute(container);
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
        if (index < SLOTS) {
            if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!moveItemStackTo(stack, 0, SLOTS, false)) {
                return ItemStack.EMPTY;
            }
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
        return stillValid(access, player, ModBlocks.NUKE_CUSTOM.get());
    }

    public Container container() {
        return container;
    }
}
