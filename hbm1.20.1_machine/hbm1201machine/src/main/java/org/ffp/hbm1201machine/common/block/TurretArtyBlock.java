package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.blockentity.TurretArtyBlockEntity;
import org.ffp.hbm1201machine.common.turret.TurretLargeCoreBlock;
import org.jetbrains.annotations.Nullable;

/** Old {@code TurretArty}: the 4x4 emplaced cannon core. */
public class TurretArtyBlock extends TurretLargeCoreBlock {

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretArtyBlockEntity(pos, state);
    }
}
