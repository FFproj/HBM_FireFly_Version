package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

/**
 * Molten slag pool, ported from {@code BlockDynamicSlag.TileEntitySlag}: one material + an amount
 * up to 16 blocks (10,368 quanta). Height is amount/max; it flows down and spreads sideways.
 */
public class SlagBlockEntity extends BlockEntity {

    public static final int MAX_AMOUNT = MaterialShape.BLOCK.q(16);

    @Nullable
    private ResourceLocation material;
    private int amount;

    public SlagBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SLAG.get(), pos, state);
    }

    @Nullable
    public ResourceLocation material() {
        return material;
    }

    public int amount() {
        return amount;
    }

    public boolean isFull() {
        return amount >= MAX_AMOUNT;
    }

    /** Adds what fits and returns the leftover, or {@code null} when fully accepted. */
    @Nullable
    public MaterialStack add(MaterialStack stack) {
        if (amount > 0 && material != null && !material.equals(stack.material())) return stack;
        material = stack.material();
        int room = MAX_AMOUNT - amount;
        int toAdd = Math.min(room, stack.amount());
        amount += toAdd;
        stack.setAmount(stack.amount() - toAdd);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return stack.isEmpty() ? null : stack;
    }

    public void setContents(ResourceLocation material, int amount) {
        this.material = material;
        this.amount = amount;
        setChanged();
    }

    /** Old {@code updateTick}: fall down, merge below, then spread sideways when tall enough. */
    public void flow() {
        Level level = this.level;
        if (level == null || level.isClientSide || amount <= 0) {
            if (amount <= 0 && level != null && !level.isClientSide) {
                level.removeBlock(worldPosition, false);
            }
            return;
        }

        BlockPos belowPos = worldPosition.below();
        BlockState below = level.getBlockState(belowPos);
        if (below.canBeReplaced()) {
            level.setBlockAndUpdate(belowPos, getBlockState());
            if (level.getBlockEntity(belowPos) instanceof SlagBlockEntity slag) {
                slag.setContents(material, amount);
            }
            level.removeBlock(worldPosition, false);
            return;
        }
        if (level.getBlockEntity(belowPos) instanceof SlagBlockEntity slag
            && slag.material() != null && slag.material().equals(material) && !slag.isFull()) {
            int transfer = Math.min(MAX_AMOUNT - slag.amount(), amount);
            slag.setContents(material, slag.amount() + transfer);
            amount -= transfer;
            if (amount <= 0) level.removeBlock(worldPosition, false);
            else {
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
            return;
        }

        net.minecraft.core.Direction[] sides = {
            net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH,
            net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST,
        };
        int free = 0;
        for (net.minecraft.core.Direction dir : sides) {
            if (level.getBlockState(worldPosition.relative(dir)).canBeReplaced()) free++;
        }
        if (amount >= MAX_AMOUNT / 5 && free > 0) {
            int spread = Math.max(amount / (free * 2), 1);
            for (net.minecraft.core.Direction dir : sides) {
                BlockPos target = worldPosition.relative(dir);
                if (!level.getBlockState(target).canBeReplaced()) continue;
                level.setBlockAndUpdate(target, getBlockState());
                if (level.getBlockEntity(target) instanceof SlagBlockEntity slag) {
                    slag.setContents(material, spread);
                }
                amount -= spread;
            }
            if (amount <= 0) level.removeBlock(worldPosition, false);
            else setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (material != null) tag.putString("material", material.toString());
        tag.putInt("amount", amount);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        material = tag.contains("material") ? ResourceLocation.tryParse(tag.getString("material")) : null;
        amount = tag.getInt("amount");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
