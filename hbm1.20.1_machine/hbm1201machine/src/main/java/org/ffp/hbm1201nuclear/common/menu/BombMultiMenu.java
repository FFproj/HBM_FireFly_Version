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
import org.ffp.hbm1201nuclear.common.blockentity.BombMultiBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Old {@code ContainerBombMulti} (176x166): six single-item slots in two rows.
 *
 * <p>The old container only allowed shift-clicking <em>out</em> of the bomb; shift-clicking the
 * player inventory did nothing. That is kept verbatim. Plain slots are used so the GUI can still
 * insert items even though the tile refuses automation inserts.</p>
 */
public class BombMultiMenu extends AbstractContainerMenu {

    public static final int SLOTS = BombMultiBlockEntity.SLOTS;

    private final Container container;
    private final ContainerLevelAccess access;

    public BombMultiMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    public BombMultiMenu(int containerId, Inventory inventory, BombMultiBlockEntity be) {
        this(containerId, inventory, be.items(), be.getBlockPos());
    }

    public BombMultiMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, resolve(inventory, pos), pos);
    }

    private BombMultiMenu(int containerId, Inventory inventory, Container container,
                          BlockPos pos) {
        super(org.ffp.hbm1201machine.common.init.ModMenus.BOMB_MULTI.get(), containerId);
        this.container = container;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        // Old layout: x = 44/62/80, y = 26/44. Any item may be placed by hand; the tile's
        // canPlaceItem=false only keeps automation out (the menu holds the SimpleContainer).
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(container, row * 3 + col, 44 + col * 18, 26 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
    }

    private static Container resolve(Inventory inventory, BlockPos pos) {
        BlockEntity be = inventory.player.level().getBlockEntity(pos);
        if (be instanceof BombMultiBlockEntity multi) return multi.items();
        return new SimpleContainer(SLOTS);
    }

    public int primaryType() {
        return BombMultiBlockEntity.typeOf(container.getItem(2));
    }

    public int secondaryType() {
        return BombMultiBlockEntity.typeOf(container.getItem(5));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index >= SLOTS) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) {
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
        return stillValid(access, player, ModBlocks.BOMB_MULTI.get());
    }

    public Container container() {
        return container;
    }
}
