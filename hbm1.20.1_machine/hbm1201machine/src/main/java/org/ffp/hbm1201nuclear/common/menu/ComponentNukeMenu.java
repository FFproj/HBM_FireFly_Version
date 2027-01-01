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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock;
import org.ffp.hbm1201nuclear.common.blockentity.ComponentNukeBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ComponentNukeSpecs;
import org.ffp.hbm1201nuclear.common.nuke.ComponentNukeSpec;

/**
 * Shared container for the classic component-filling warheads. Slot coordinates and the player
 * inventory offset are taken from {@link ComponentNukeSpec}, so the five old containers
 * (Gadget/Man/Mike/Fleija/Solinium) need no duplicated class.
 *
 * <p>Like the old containers, shift-click only moves components out of the bomb.</p>
 */
public class ComponentNukeMenu extends AbstractContainerMenu {

    private final Container container;
    private final ComponentNukeSpec spec;
    private final Block block;
    private final ContainerLevelAccess access;

    public ComponentNukeMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    public ComponentNukeMenu(int containerId, Inventory inventory, ComponentNukeBlockEntity nuke) {
        this(containerId, inventory, nuke.getBlockPos(), nuke.spec(), nuke.items(),
            nuke.getBlockState().getBlock());
    }

    public ComponentNukeMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, pos,
            blockAt(inventory, pos) instanceof ComponentNukeBlock nuke
                ? nuke.spec() : ComponentNukeSpecs.FALLBACK,
            containerAt(inventory, pos),
            blockAt(inventory, pos));
    }

    private ComponentNukeMenu(int containerId, Inventory inventory, BlockPos pos,
                              ComponentNukeSpec spec, Container container, Block block) {
        super(ModMenus.COMPONENT_NUKE.get(), containerId);
        this.container = container;
        this.spec = spec;
        this.block = block;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        for (int i = 0; i < spec.slots(); i++) {
            addSlot(new Slot(container, i, spec.slotX(i), spec.slotY(i)));
        }
        int inventoryY = spec.inventoryY();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9,
                    8 + col * 18, inventoryY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, inventoryY + 58));
        }
    }

    public ComponentNukeSpec spec() {
        return spec;
    }

    /** Client-side readiness read from the synced slot stacks. */
    public boolean isReady() {
        return spec.isReady(this::slotItem);
    }

    /** Client-side "filled" read from the synced slot stacks. */
    public boolean isFilled() {
        return spec.isFilled(this::slotItem);
    }

    public ItemStack slotItem(int index) {
        return getSlot(index).getItem();
    }

    private static Block blockAt(Inventory inventory, BlockPos pos) {
        Block block = inventory.player.level().getBlockState(pos).getBlock();
        return block == null ? Blocks.AIR : block;
    }

    private static Container containerAt(Inventory inventory, BlockPos pos) {
        BlockEntity be = inventory.player.level().getBlockEntity(pos);
        if (be instanceof ComponentNukeBlockEntity nuke) return nuke.items();
        return new SimpleContainer(inventory.player.level().getBlockState(pos).getBlock()
            instanceof ComponentNukeBlock nuke ? nuke.spec().slots() : 0);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < spec.slots()) {
            if (!moveItemStackTo(stack, spec.slots(), slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Old containers refused shift-inserting into the bomb.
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
        return stillValid(access, player, block);
    }

    public Container container() {
        return container;
    }
}
