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
import org.ffp.hbm1201nuclear.common.menu.NukeCustomMenu;
import org.ffp.hbm1201nuclear.common.nuke.CustomNukeData;

/**
 * Old {@code TileEntityNukeCustom}: 27 rod slots. The stage levels are recomputed from the
 * contents, so the GUI and the detonation always see the same numbers.
 */
public class NukeCustomBlockEntity extends BlockEntity implements Container, MenuProvider {

    public static final int SLOTS = 27;

    private final SimpleContainer items = new SimpleContainer(SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void setChanged() {
            NukeCustomBlockEntity.this.setChanged();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack removed = super.removeItem(slot, amount);
            setChanged();
            return removed;
        }
    };

    public NukeCustomBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NUKE_CUSTOM.get(), pos, state);
    }

    public Container items() {
        return items;
    }

    public void clear() {
        items.clearContent();
        setChanged();
    }

    /** Old {@code getNukeAdj()} and friends, recomputed on demand. */
    public CustomNukeData.Stats stats() {
        return CustomNukeData.compute(items);
    }

    /** Old {@code isFalling}: one of the slots holds the falling upgrade. */
    public boolean isFalling() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (items.getItem(slot).is(ModItems.CUSTOM_FALL.get())) return true;
        }
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201nuclear.nuke_custom");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new NukeCustomMenu(containerId, inventory, this);
    }

    // --- Container: the old tile was ISidedInventory with insertion denied; implementing the
    // interface only exposes the slots (e.g. to /item replace or the GUI), canPlaceItem keeps
    // hopper automation out exactly like the old canInsertItem=false. ---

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
