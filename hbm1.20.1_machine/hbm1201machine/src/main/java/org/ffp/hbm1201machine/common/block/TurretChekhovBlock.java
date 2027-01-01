package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.blockentity.TurretChekhovBlockEntity;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlock;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TurretChekhov}: the machine-gun turret block. The visible model is drawn by
 * {@code TurretChekhovRenderer}; the block itself uses an empty model so nothing double-renders.
 */
public class TurretChekhovBlock extends AbstractTurretBlock {

    private static final VoxelShape SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 1.5D, 1.0D);

    @Override
    protected VoxelShape shape(BlockState state) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretChekhovBlockEntity(pos, state);
    }
}
