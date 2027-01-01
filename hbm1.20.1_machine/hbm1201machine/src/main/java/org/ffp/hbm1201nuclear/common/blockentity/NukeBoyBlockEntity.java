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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.menu.NukeBoyMenu;

/**
 * Old {@code TileEntityNukeBoy}: five component slots (shielding, target, bullet, propellant,
 * igniter) that must all hold the matching item before the bomb is armed.
 */
public class NukeBoyBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOTS = 5;
    public static final int SHIELDING = 0;
    public static final int TARGET = 1;
    public static final int BULLET = 2;
    public static final int PROPELLANT = 3;
    public static final int IGNITER = 4;

    private final SimpleContainer items = new SimpleContainer(SLOTS) {
        /** SimpleContainer calls this hook from setItem; route it to the block entity's dirty flag. */
        @Override
        public void setChanged() {
            NukeBoyBlockEntity.this.setChanged();
        }

        @Override
        public net.minecraft.world.item.ItemStack removeItem(int slot, int amount) {
            net.minecraft.world.item.ItemStack removed = super.removeItem(slot, amount);
            setChanged();
            return removed;
        }
    };

    public NukeBoyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NUKE_BOY.get(), pos, state);
    }

    public Container items() {
        return items;
    }

    public void clear() {
        items.clearContent();
        setChanged();
    }

    /** Old {@code TileEntityNukeBoy#isReady}: each slot must hold its exact component. */
    public boolean isReady() {
        return items.getItem(SHIELDING).is(ModItems.BOY_SHIELDING.get())
            && items.getItem(TARGET).is(ModItems.BOY_TARGET.get())
            && items.getItem(BULLET).is(ModItems.BOY_BULLET.get())
            && items.getItem(PROPELLANT).is(ModItems.BOY_PROPELLANT.get())
            && items.getItem(IGNITER).is(ModItems.BOY_IGNITER.get());
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201nuclear.nuke_boy");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new NukeBoyMenu(containerId, inventory, this);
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
