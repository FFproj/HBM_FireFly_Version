package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.energy.CableTier;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

/** Full-cube cable whose skin can be painted with another full block. */
public final class PaintableCableBlockEntity extends CableBlockEntity implements PaintHolder {

    private static final String PAINT_TAG = "Paint";
    @Nullable
    private BlockState paint;

    public PaintableCableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PAINTABLE_CABLE.get(), pos, state, CableTier.LV);
    }

    @Override
    public @Nullable BlockState paint() {
        return paint;
    }

    @Override
    public void setPaint(@Nullable BlockState paint) {
        this.paint = paint == null || paint.isAir() ? null : paint;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (paint != null) tag.put(PAINT_TAG, NbtUtils.writeBlockState(paint));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        paint = tag.contains(PAINT_TAG)
            ? NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound(PAINT_TAG))
            : null;
        if (paint != null && paint.isAir()) paint = null;
    }
}
