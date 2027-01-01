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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.bomb.MultiBombBlast;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;
import org.ffp.hbm1201nuclear.common.menu.BombMultiMenu;

/**
 * Old {@code TileEntityBombMulti}: six single-item slots.
 *
 * <p>Slots 0, 1, 3 and 4 must hold TNT for the bomb to arm. Slots 2 and 5 are modifier slots
 * (gunpowder, TNT, explosive pellets, red phosphorus, poison powder, poison gas cartridge); the
 * two slots stack their effects. The mapping is data-driven like the old tile, so the GUI and the
 * blast always see the same value.</p>
 */
public class BombMultiBlockEntity extends BlockEntity implements Container, MenuProvider {

    public static final int SLOTS = 6;
    /** Old {@code getInventoryStackLimit()} = 1. */
    public static final int STACK_LIMIT = 1;

    private final SimpleContainer items = new SimpleContainer(SLOTS) {
        @Override
        public int getMaxStackSize() {
            return STACK_LIMIT;
        }

        @Override
        public void setChanged() {
            BombMultiBlockEntity.this.setChanged();
        }
    };

    public BombMultiBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOMB_MULTI.get(), pos, state);
    }

    public Container items() {
        return items;
    }

    public void clear() {
        items.clearContent();
        setChanged();
    }

    /** Old {@code isLoaded()}: four TNT charges in slots 0, 1, 3 and 4. */
    public boolean isLoaded() {
        return isTnt(0) && isTnt(1) && isTnt(3) && isTnt(4);
    }

    private boolean isTnt(int slot) {
        return items.getItem(slot).is(Items.TNT);
    }

    public int primaryType() {
        return typeOf(2);
    }

    public int secondaryType() {
        return typeOf(5);
    }

    /** Old {@code return2type}/{@code return5type}; see {@link MultiBombBlast} for the codes. */
    public static int typeOf(ItemStack stack) {
        if (stack.isEmpty()) return MultiBombBlast.NONE;
        Item item = stack.getItem();
        if (item == Items.GUNPOWDER) return MultiBombBlast.GUNPOWDER;
        if (item == Items.TNT) return MultiBombBlast.TNT;
        if (isResource(item, "pellet_cluster")) return MultiBombBlast.CLUSTER;
        if (isResource(item, "powder_fire")) return MultiBombBlast.FIRE;
        if (isResource(item, "powder_poison")) return MultiBombBlast.POISON;
        if (isResource(item, "pellet_gas")) return MultiBombBlast.GAS;
        return MultiBombBlast.NONE;
    }

    private static boolean isResource(Item item, String id) {
        var registered =
            org.ffp.hbm1201resource.common.init.ModItems.LEGACY_M2_ITEMS.get(id);
        return registered != null && registered.get() == item;
    }

    private int typeOf(int slot) {
        return typeOf(items.getItem(slot));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201nuclear.bomb_multi");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new BombMultiMenu(containerId, inventory, this);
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

    /** Old {@code isItemValidForSlot} = false (no hopper automation); the GUI bypasses this. */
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
