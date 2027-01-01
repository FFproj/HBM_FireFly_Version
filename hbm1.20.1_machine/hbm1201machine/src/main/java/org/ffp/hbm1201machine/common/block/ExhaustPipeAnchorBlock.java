package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.blockentity.ExhaustPipeAnchorBlockEntity;

/** Old {@code ExhaustPipeAnchor}: a pipe anchor whose default filter is the smoke tag. */
public final class ExhaustPipeAnchorBlock extends PipeAnchorBlock {

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExhaustPipeAnchorBlockEntity(pos, state);
    }
}
