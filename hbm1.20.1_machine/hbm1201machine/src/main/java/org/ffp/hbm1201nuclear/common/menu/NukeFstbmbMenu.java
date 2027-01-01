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
import org.ffp.hbm1201nuclear.common.blockentity.NukeFstbmbBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Old {@code ContainerNukeFstbmb} (176x222): balefire egg at (17,36), battery at (53,36), the
 * player inventory starts at y=140.
 */
public class NukeFstbmbMenu extends AbstractContainerMenu {

    public static final int COMPONENT_SLOTS = NukeFstbmbBlockEntity.SLOTS;

    private final BlockPos pos;
    private final ContainerLevelAccess access;
    private final Container container;

    public NukeFstbmbMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    public NukeFstbmbMenu(int containerId, Inventory inventory, NukeFstbmbBlockEntity bomb) {
        this(containerId, inventory, bomb.items(), bomb.getBlockPos());
    }

    public NukeFstbmbMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, resolve(inventory, pos), pos);
    }

    private NukeFstbmbMenu(int containerId, Inventory inventory, Container container,
                           BlockPos pos) {
        super(ModMenus.NUKE_FSTBMB.get(), containerId);
        this.container = container;
        this.pos = pos;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        addSlot(new Slot(container, NukeFstbmbBlockEntity.EGG, 17, 36));
        addSlot(new Slot(container, NukeFstbmbBlockEntity.BATTERY, 53, 36));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        }
    }

    public BlockPos pos() {
        return pos;
    }

    private static Container resolve(Inventory inventory, BlockPos pos) {
        BlockEntity be = inventory.player.level().getBlockEntity(pos);
        if (be instanceof NukeFstbmbBlockEntity bomb) return bomb.items();
        return new SimpleContainer(COMPONENT_SLOTS);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return result;
        ItemStack stack = slot.getItem();
        result = stack.copy();

        if (index < COMPONENT_SLOTS) {
            if (!moveItemStackTo(stack, COMPONENT_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, COMPONENT_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.NUKE_FSTBMB.get());
    }
}
