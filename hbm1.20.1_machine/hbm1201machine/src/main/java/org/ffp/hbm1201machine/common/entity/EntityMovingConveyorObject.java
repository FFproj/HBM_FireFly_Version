package org.ffp.hbm1201machine.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.conveyor.IConveyorBelt;
import org.ffp.hbm1201machine.common.conveyor.IEnterableBlock;

/**
 * Old {@code EntityMovingConveyorObject}: an entity carried by {@link IConveyorBelt} blocks.
 * Server-side it follows the belt's travel target; client-side it interpolates between sync
 * positions.
 */
public abstract class EntityMovingConveyorObject extends Entity {

    protected int turnProgress;
    protected double syncPosX;
    protected double syncPosY;
    protected double syncPosZ;

    protected EntityMovingConveyorObject(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(0.375F, 0.375F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (this.turnProgress > 0) {
                double ix = getX() + (syncPosX - getX()) / turnProgress;
                double iy = getY() + (syncPosY - getY()) / turnProgress;
                double iz = getZ() + (syncPosZ - getZ()) / turnProgress;
                turnProgress--;
                setPos(ix, iy, iz);
            }
            return;
        }

        if (this.tickCount <= 5) {
            return;
        }

        BlockPos pos = BlockPos.containing(getX(), getY(), getZ());
        BlockState state = level().getBlockState(pos);
        if (state.getBlock() instanceof IConveyorBelt belt
            && belt.canItemStay(level(), pos, position())) {
            Vec3 target = belt.getTravelLocation(level(), pos, position(), getMoveSpeed());
            setDeltaMovement(target.subtract(position()));
        } else if (onLeaveConveyor()) {
            return;
        }

        Vec3 before = position();
        move(MoverType.SELF, getDeltaMovement());
        BlockPos after = BlockPos.containing(getX(), getY(), getZ());
        if (after.equals(pos)) {
            return;
        }
        BlockState newState = level().getBlockState(after);
        if (newState.getBlock() instanceof IEnterableBlock enterable) {
            enterBlock(enterable, after, directionBetween(before, position()));
        } else if (!newState.isSolid()) {
            BlockState below = level().getBlockState(after.below());
            if (below.getBlock() instanceof IEnterableBlock enterable) {
                enterBlock(enterable, after.below(), Direction.UP);
            }
        }
    }

    protected abstract void enterBlock(IEnterableBlock enterable, BlockPos pos, Direction dir);

    /** @return true when the update loop should stop. */
    protected abstract boolean onLeaveConveyor();

    public double getMoveSpeed() {
        return 0.0625D;
    }

    private static Direction directionBetween(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        if (Math.abs(dx) >= Math.abs(dy) && Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        if (Math.abs(dy) >= Math.abs(dz)) {
            return dy >= 0 ? Direction.UP : Direction.DOWN;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps,
                       boolean teleport) {
        this.syncPosX = x;
        this.syncPosY = y;
        this.syncPosZ = z;
        this.turnProgress = steps + 2;
    }
}
