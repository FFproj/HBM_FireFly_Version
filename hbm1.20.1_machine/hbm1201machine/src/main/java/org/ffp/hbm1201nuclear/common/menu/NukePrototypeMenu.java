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
import org.ffp.hbm1201nuclear.common.blockentity.NukePrototypeBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Old {@code ContainerNukePrototype} (176x166): fourteen slots in the prototype's layout.
 *
 * <p>Shift-click only moves items out of the bomb, exactly like the old container.</p>
 */
public class NukePrototypeMenu extends AbstractContainerMenu {

    public static final int SLOTS = NukePrototypeBlockEntity.SLOTS;

    /** Old slot coordinates: {x, y} per slot index. */
    private static final int[][] SLOT_XY = {
        {8, 35}, {26, 35}, {44, 26}, {44, 44}, {62, 26}, {62, 44}, {80, 26},
        {80, 44}, {98, 26}, {98, 44}, {116, 26}, {116, 44}, {134, 35}, {152, 35}
    };

    private final Container container;
    private final ContainerLevelAccess access;

    public NukePrototypeMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    public NukePrototypeMenu(int containerId, Inventory inventory, NukePrototypeBlockEntity be) {
        this(containerId, inventory, be.items(), be.getBlockPos());
    }

    public NukePrototypeMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, resolve(inventory, pos), pos);
    }

    private NukePrototypeMenu(int containerId, Inventory inventory, Container container,
                              BlockPos pos) {
        super(org.ffp.hbm1201machine.common.init.ModMenus.NUKE_PROTOTYPE.get(), containerId);
        this.container = container;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        for (int i = 0; i < SLOTS; i++) {
            addSlot(new Slot(container, i, SLOT_XY[i][0], SLOT_XY[i][1]));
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
        if (be instanceof NukePrototypeBlockEntity prototype) return prototype.items();
        return new SimpleContainer(SLOTS);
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
        return stillValid(access, player, ModBlocks.NUKE_PROTOTYPE.get());
    }

    public Container container() {
        return container;
    }
}
