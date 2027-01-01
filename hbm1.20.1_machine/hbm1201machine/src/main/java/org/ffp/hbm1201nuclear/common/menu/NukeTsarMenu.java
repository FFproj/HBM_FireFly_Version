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
import org.ffp.hbm1201nuclear.common.blockentity.NukeTsarBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old {@code ContainerNukeTsar} (256x233): four lens arrays in a row, the plutonium core above
 * them and the optional Tsar core on the right.
 */
public class NukeTsarMenu extends AbstractContainerMenu {

    public static final int COMPONENT_SLOTS = NukeTsarBlockEntity.SLOTS;

    private final Container nukeTsar;
    private final ContainerLevelAccess access;

    public NukeTsarMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    public NukeTsarMenu(int containerId, Inventory inventory, NukeTsarBlockEntity nukeTsar) {
        this(containerId, inventory, nukeTsar.items(), nukeTsar.getBlockPos());
    }

    public NukeTsarMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, resolve(inventory, pos), pos);
    }

    private NukeTsarMenu(int containerId, Inventory inventory, Container container, BlockPos pos) {
        super(ModMenus.NUKE_TSAR.get(), containerId);
        this.nukeTsar = container;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        // Old ContainerNukeTsar slot order: lenses 0-3, man core 4, tsar core 5.
        addSlot(new Slot(container, NukeTsarBlockEntity.LENS_0, 48, 101));
        addSlot(new Slot(container, NukeTsarBlockEntity.LENS_1, 66, 101));
        addSlot(new Slot(container, NukeTsarBlockEntity.LENS_2, 84, 101));
        addSlot(new Slot(container, NukeTsarBlockEntity.LENS_3, 102, 101));
        addSlot(new Slot(container, NukeTsarBlockEntity.MAN_CORE, 55, 51));
        addSlot(new Slot(container, NukeTsarBlockEntity.TSAR_CORE, 138, 101));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 48 + col * 18, 151 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 48 + col * 18, 209));
        }
    }

    private static Container resolve(Inventory inventory, BlockPos pos) {
        BlockEntity be = inventory.player.level().getBlockEntity(pos);
        if (be instanceof NukeTsarBlockEntity nukeTsar) return nukeTsar.items();
        return new SimpleContainer(COMPONENT_SLOTS);
    }

    /** Client-side readiness read from the synced slots. */
    public boolean isReady() {
        return isLenses() && slotItem(NukeTsarBlockEntity.MAN_CORE).is(ModItems.MAN_CORE.get());
    }

    /** Client-side "filled" read from the synced slots. */
    public boolean isFilled() {
        return isReady()
            && slotItem(NukeTsarBlockEntity.TSAR_CORE).is(ModItems.TSAR_CORE.get());
    }

    private boolean isLenses() {
        for (int slot = NukeTsarBlockEntity.LENS_0; slot <= NukeTsarBlockEntity.LENS_3; slot++) {
            if (!slotItem(slot).is(ModItems.EXPLOSIVE_LENSES.get())) return false;
        }
        return true;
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
        return stillValid(access, player, ModBlocks.NUKE_TSAR.get());
    }

    public Container container() {
        return nukeTsar;
    }
}
