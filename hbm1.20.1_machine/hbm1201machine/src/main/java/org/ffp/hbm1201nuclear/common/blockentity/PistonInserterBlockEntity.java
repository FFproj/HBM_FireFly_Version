package org.ffp.hbm1201nuclear.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201nuclear.common.block.PistonInserterBlock;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/**
 * Old {@code TileEntityPistonInserter}: one stored item; a redstone rising edge inserts it
 * into the container in front (the old piston animation is not ported).
 */
public class PistonInserterBlockEntity extends BlockEntity {

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private boolean lastPowered;

    public PistonInserterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PISTON_INSERTER.get(), pos, state);
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            PistonInserterBlockEntity be) {
        if (level.isClientSide) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered && !be.lastPowered) {
            be.insert(level, pos, state);
        }
        if (powered != be.lastPowered) {
            be.lastPowered = powered;
            be.setChanged();
        }
    }

    /** Pushes one stored item into the block in front; returns true when accepted. */
    public boolean insert(Level level, BlockPos pos, BlockState state) {
        ItemStack stored = inventory.getStackInSlot(0);
        if (stored.isEmpty()) return false;
        Direction facing = state.getValue(PistonInserterBlock.FACING);
        BlockEntity target = level.getBlockEntity(pos.relative(facing));
        if (target == null) return false;
        IItemHandler handler = target.getCapability(ForgeCapabilities.ITEM_HANDLER,
            facing.getOpposite()).orElse(null);
        if (handler == null) return false;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack remaining = handler.insertItem(slot, stored.copyWithCount(1), false);
            if (remaining.isEmpty()) {
                stored.shrink(1);
                inventory.setStackInSlot(0, stored.isEmpty() ? ItemStack.EMPTY : stored);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("inventory", inventory.serializeNBT());
        tag.putBoolean("lastPowered", lastPowered);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        lastPowered = tag.getBoolean("lastPowered");
    }
}
