package org.ffp.hbm1201machine.common.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Old {@code api.hbm.conveyor.IEnterableBlock}: a block that consumes moving items. */
public interface IEnterableBlock {

    boolean canItemEnter(Level level, BlockPos pos, Direction dir, Entity entity);

    void onItemEnter(Level level, BlockPos pos, Direction dir, Entity entity);
}
