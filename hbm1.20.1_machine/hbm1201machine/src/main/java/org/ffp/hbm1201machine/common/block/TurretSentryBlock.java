package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.blockentity.TurretSentryBlockEntity;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlock;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TurretSentry}: the 1x1 twin-barrel 9mm turret. Visually drawn by
 * {@code TurretSentryRenderer}; the block model is empty.
 */
public class TurretSentryBlock extends AbstractTurretBlock {

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretSentryBlockEntity(pos, state);
    }
}
