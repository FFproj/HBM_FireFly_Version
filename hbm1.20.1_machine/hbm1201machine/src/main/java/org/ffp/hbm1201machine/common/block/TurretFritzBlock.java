package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.blockentity.TurretFritzBlockEntity;
import org.ffp.hbm1201machine.common.turret.TurretMultiCoreBlock;
import org.jetbrains.annotations.Nullable;

/** Old {@code TurretFritz}: the 2x2 diesel flamethrower turret core. */
public class TurretFritzBlock extends TurretMultiCoreBlock {

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretFritzBlockEntity(pos, state);
    }
}
