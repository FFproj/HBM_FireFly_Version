package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.blockentity.TurretJeremyBlockEntity;
import org.ffp.hbm1201machine.common.turret.TurretMultiCoreBlock;
import org.jetbrains.annotations.Nullable;

/** Old {@code TurretJeremy}: the 2x2 240mm artillery turret core. */
public class TurretJeremyBlock extends TurretMultiCoreBlock {

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretJeremyBlockEntity(pos, state);
    }
}
