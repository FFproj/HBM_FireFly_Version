package org.ffp.hbm1201machine.common.door;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Master block entity of a legacy DoorDecl door: client-side open progress + redstone latch. */
public class LegacyDoorBlockEntity extends BlockEntity {

    private float progress;
    private float prevProgress;
    private boolean initialized;
    private boolean powered;

    public LegacyDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LEGACY_DOOR.get(), pos, state);
    }

    public LegacyDoorDecl decl() {
        return getBlockState().getBlock() instanceof LegacyDoorBlock door
            ? door.decl() : LegacyDoorDecl.get("fire_door");
    }

    public boolean isPowered() {
        return powered;
    }

    public void setPowered(boolean powered) {
        this.powered = powered;
        setChanged();
    }

    public float renderProgress(float partialTick) {
        if (!initialized) {
            return getBlockState().getValue(LegacyDoorBlock.OPEN) ? 1.0F : 0.0F;
        }
        return Mth.lerp(partialTick, prevProgress, progress);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, LegacyDoorBlockEntity be) {
        if (!level.isClientSide) return;
        boolean open = state.getValue(LegacyDoorBlock.OPEN);
        if (!be.initialized) {
            be.initialized = true;
            be.progress = open ? 1.0F : 0.0F;
            be.prevProgress = be.progress;
            return;
        }
        be.prevProgress = be.progress;
        float target = open ? 1.0F : 0.0F;
        float step = 1.0F / Math.max(1, be.decl().timeToOpen);
        if (be.progress < target) be.progress = Math.min(target, be.progress + step);
        else if (be.progress > target) be.progress = Math.max(target, be.progress - step);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("Powered", powered);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        powered = tag.getBoolean("Powered");
    }
}
