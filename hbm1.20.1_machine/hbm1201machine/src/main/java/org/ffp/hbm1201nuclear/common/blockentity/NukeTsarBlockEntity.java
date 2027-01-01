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
import org.ffp.hbm1201nuclear.common.menu.NukeTsarMenu;

/**
 * Old {@code TileEntityNukeTsar}: six slots.
 *
 * <p>Four explosive lens arrays plus one plutonium core make the bomb "ready" (old
 * {@code isReady()}), which detonates at {@code BombConfig.manRadius}. Adding the Tsar core in
 * slot 5 makes it "filled" (old {@code isFilled()}) and raises the yield to
 * {@code BombConfig.tsarRadius}. Slot 5 is optional, exactly like the old GUI description says.</p>
 */
public class NukeTsarBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOTS = 6;
    public static final int LENS_0 = 0;
    public static final int LENS_1 = 1;
    public static final int LENS_2 = 2;
    public static final int LENS_3 = 3;
    public static final int MAN_CORE = 4;
    public static final int TSAR_CORE = 5;

    private final SimpleContainer items = new SimpleContainer(SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        /** SimpleContainer calls this hook from setItem; route it to the block entity's dirty flag. */
        @Override
        public void setChanged() {
            NukeTsarBlockEntity.this.setChanged();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack removed = super.removeItem(slot, amount);
            setChanged();
            return removed;
        }
    };

    public NukeTsarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NUKE_TSAR.get(), pos, state);
    }

    public Container items() {
        return items;
    }

    public void clear() {
        items.clearContent();
        setChanged();
    }

    /** Old {@code TileEntityNukeTsar#isReady}: four lenses and the plutonium core. */
    public boolean isReady() {
        return isLenses()
            && items.getItem(MAN_CORE).is(ModItems.MAN_CORE.get());
    }

    /** Old {@code TileEntityNukeTsar#isFilled}: ready plus the optional Tsar core. */
    public boolean isFilled() {
        return isReady()
            && items.getItem(TSAR_CORE).is(ModItems.TSAR_CORE.get());
    }

    private boolean isLenses() {
        return items.getItem(LENS_0).is(ModItems.EXPLOSIVE_LENSES.get())
            && items.getItem(LENS_1).is(ModItems.EXPLOSIVE_LENSES.get())
            && items.getItem(LENS_2).is(ModItems.EXPLOSIVE_LENSES.get())
            && items.getItem(LENS_3).is(ModItems.EXPLOSIVE_LENSES.get());
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201nuclear.nuke_tsar");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new NukeTsarMenu(containerId, inventory, this);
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
