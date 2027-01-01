package org.ffp.hbm1201nuclear.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.menu.NukePrototypeMenu;

/**
 * Old {@code TileEntityNukePrototype}: fourteen slots.
 *
 * <p>Four SAS-3 cells in slots 0, 1, 12 and 13; two uranium quad rods in 2/3 and 10/11; two lead
 * quad rods in 4/5 and 8/9; two neptunium-237 quad rods in 6/7. The order matters and is kept
 * verbatim from the old {@code isReady()}.</p>
 */
public class NukePrototypeBlockEntity extends BlockEntity implements Container, MenuProvider {

    public static final int SLOTS = 14;

    private final SimpleContainer items = new SimpleContainer(SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void setChanged() {
            NukePrototypeBlockEntity.this.setChanged();
        }
    };

    public NukePrototypeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NUKE_PROTOTYPE.get(), pos, state);
    }

    public Container items() {
        return items;
    }

    public void clear() {
        items.clearContent();
        setChanged();
    }

    /** Old {@code isReady}: every slot filled with the exact component. */
    public boolean isReady() {
        return isSas3(0) && isSas3(1)
            && isRod(2, ModItems.ROD_QUAD_URANIUM.get())
            && isRod(3, ModItems.ROD_QUAD_URANIUM.get())
            && isRod(4, ModItems.ROD_QUAD_LEAD.get()) && isRod(5, ModItems.ROD_QUAD_LEAD.get())
            && isRod(6, ModItems.ROD_QUAD_NP237.get()) && isRod(7, ModItems.ROD_QUAD_NP237.get())
            && isRod(8, ModItems.ROD_QUAD_LEAD.get()) && isRod(9, ModItems.ROD_QUAD_LEAD.get())
            && isRod(10, ModItems.ROD_QUAD_URANIUM.get())
            && isRod(11, ModItems.ROD_QUAD_URANIUM.get())
            && isSas3(12) && isSas3(13);
    }

    private boolean isSas3(int slot) {
        return items.getItem(slot).is(
            org.ffp.hbm1201resource.common.init.ModItems.CELL_SAS3.get());
    }

    private boolean isRod(int slot, net.minecraft.world.item.Item rod) {
        return items.getItem(slot).is(rod);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201nuclear.nuke_prototype");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new NukePrototypeMenu(containerId, inventory, this);
    }

    // --- Container ---

    @Override
    public int getContainerSize() {
        return items.getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return items.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return items.removeItem(slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return items.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.setItem(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
            && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        items.clearContent();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.createTag());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.fromTag(tag.getList("Items", Tag.TAG_COMPOUND));
    }
}
