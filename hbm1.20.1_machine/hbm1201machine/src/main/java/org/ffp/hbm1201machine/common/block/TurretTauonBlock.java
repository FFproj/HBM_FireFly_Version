package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.blockentity.TurretTauonBlockEntity;
import org.ffp.hbm1201machine.common.turret.TurretMultiCoreBlock;
import org.jetbrains.annotations.Nullable;

/** Old {@code TurretTauon}: the 2x2 tau accelerator turret core. */
public class TurretTauonBlock extends TurretMultiCoreBlock {

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretTauonBlockEntity(pos, state);
    }
}
