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
import org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock;
import org.ffp.hbm1201nuclear.common.menu.ComponentNukeMenu;
import org.ffp.hbm1201nuclear.common.nuke.ComponentNukeSpec;

/**
 * Shared block entity for the component-filling warheads (old {@code TileEntityNukeGadget},
 * {@code TileEntityNukeMan}, {@code TileEntityNukeMike}, {@code TileEntityNukeFleija},
 * {@code TileEntityNukeSolinium}).
 *
 * <p>The slot count, readiness pattern and yields come from the owning block's
 * {@link ComponentNukeSpec}; NBT shape matches the old tile entities ({@code Items} list).</p>
 */
public class ComponentNukeBlockEntity extends BlockEntity implements MenuProvider {

    private final ComponentNukeSpec spec;
    private final SimpleContainer items;

    public ComponentNukeBlockEntity(BlockPos pos, BlockState state) {
        super(((ComponentNukeBlock) state.getBlock()).blockEntityType(), pos, state);
        this.spec = ((ComponentNukeBlock) state.getBlock()).spec();
        this.items = new SimpleContainer(spec.slots()) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void setChanged() {
                ComponentNukeBlockEntity.this.setChanged();
            }

            @Override
            public ItemStack removeItem(int slot, int amount) {
                ItemStack removed = super.removeItem(slot, amount);
                setChanged();
                return removed;
            }
        };
    }

    public ComponentNukeSpec spec() {
        return spec;
    }

    public Container items() {
        return items;
    }

    public void clear() {
        items.clearContent();
        setChanged();
    }

    /** Old {@code TileEntityNuke*#isReady}. */
    public boolean isReady() {
        return spec.isReady(items);
    }

    /** Old {@code TileEntityNuke*#isFilled}; false for warheads without an optional stage. */
    public boolean isFilled() {
        return spec.isFilled(items);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(spec.titleKey());
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ComponentNukeMenu(containerId, inventory, this);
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
