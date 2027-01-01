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
import org.ffp.hbm1201nuclear.common.menu.NukeN2Menu;

/**
 * Old {@code TileEntityNukeN2}: twelve large explosive charges. The mine is armed only when every
 * slot holds an {@code n2_charge}; the old block has no second "filled" tier.
 */
public class NukeN2BlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOTS = 12;

    private final SimpleContainer items = new SimpleContainer(SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            NukeN2BlockEntity.this.setChanged();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack removed = super.removeItem(slot, amount);
            setChanged();
            return removed;
        }
    };

    public NukeN2BlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NUKE_N2.get(), pos, state);
    }

    public Container items() {
        return items;
    }

    public void clear() {
        items.clearContent();
        setChanged();
    }

    /** Old {@code TileEntityNukeN2#isReady}: all twelve slots must hold an N² charge. */
    public boolean isReady() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!items.getItem(slot).is(ModItems.N2_CHARGE.get())) return false;
        }
        return true;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201nuclear.nuke_n2");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new NukeN2Menu(containerId, inventory, this);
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
