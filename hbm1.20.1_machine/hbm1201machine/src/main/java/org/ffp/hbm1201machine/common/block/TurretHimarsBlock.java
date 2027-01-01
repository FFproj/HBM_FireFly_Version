package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.blockentity.TurretHimarsBlockEntity;
import org.ffp.hbm1201machine.common.turret.TurretLargeCoreBlock;
import org.jetbrains.annotations.Nullable;

/** Old {@code TurretHIMARS}: the 4x4 rocket artillery turret core. */
public class TurretHimarsBlock extends TurretLargeCoreBlock {

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretHimarsBlockEntity(pos, state);
    }
}
