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
import org.ffp.hbm1201nuclear.common.blockentity.NukeBoyBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old {@code ContainerNukeBoy}: five component slots at (26/44/62/80/98, 36) and the player
 * inventory. Shift-click only moves components out of the bomb, exactly like the old container.
 */
public class NukeBoyMenu extends AbstractContainerMenu {

    public static final int COMPONENT_SLOTS = NukeBoyBlockEntity.SLOTS;

    private final Container nukeBoy;
    private final ContainerLevelAccess access;

    public NukeBoyMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    public NukeBoyMenu(int containerId, Inventory inventory, NukeBoyBlockEntity nukeBoy) {
        this(containerId, inventory, nukeBoy.items(), nukeBoy.getBlockPos());
    }

    public NukeBoyMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, resolve(inventory, pos), pos);
    }

    private NukeBoyMenu(int containerId, Inventory inventory, Container container, BlockPos pos) {
        super(ModMenus.NUKE_BOY.get(), containerId);
        this.nukeBoy = container;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        for (int i = 0; i < COMPONENT_SLOTS; i++) {
            addSlot(new Slot(container, i, 26 + i * 18, 36));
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
        if (be instanceof NukeBoyBlockEntity nukeBoy) return nukeBoy.items();
        return new SimpleContainer(COMPONENT_SLOTS);
    }

    /** Client-side readiness read from the synced slots (the container itself is empty there). */
    public boolean isReady() {
        return slotItem(0).is(ModItems.BOY_SHIELDING.get())
            && slotItem(1).is(ModItems.BOY_TARGET.get())
            && slotItem(2).is(ModItems.BOY_BULLET.get())
            && slotItem(3).is(ModItems.BOY_PROPELLANT.get())
            && slotItem(4).is(ModItems.BOY_IGNITER.get());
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
            // Old container refused shift-inserting into the bomb.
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
        return stillValid(access, player, ModBlocks.NUKE_BOY.get());
    }

    public Container container() {
        return nukeBoy;
    }
}
