package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.blockentity.TurretRichardBlockEntity;
import org.ffp.hbm1201machine.common.turret.TurretMultiCoreBlock;
import org.jetbrains.annotations.Nullable;

/** Old {@code TurretRichard}: the 2x2 rocket turret core. */
public class TurretRichardBlock extends TurretMultiCoreBlock {

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretRichardBlockEntity(pos, state);
    }
}
