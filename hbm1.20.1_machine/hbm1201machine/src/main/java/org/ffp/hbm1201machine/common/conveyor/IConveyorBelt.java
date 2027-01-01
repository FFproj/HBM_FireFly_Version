package org.ffp.hbm1201machine.common.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Old {@code api.hbm.conveyor.IConveyorBelt}: a block that carries {@code EntityMovingItem}s. */
public interface IConveyorBelt {

    boolean canItemStay(Level level, BlockPos pos, Vec3 itemPos);

    Vec3 getTravelLocation(Level level, BlockPos pos, Vec3 itemPos, double speed);

    Vec3 getClosestSnappingPosition(Level level, BlockPos pos, Vec3 itemPos);
}
