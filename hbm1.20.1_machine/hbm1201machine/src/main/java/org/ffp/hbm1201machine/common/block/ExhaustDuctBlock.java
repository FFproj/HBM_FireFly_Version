package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.blockentity.ExhaustDuctBlockEntity;

/** Old {@code FluidDuctBoxExhaust}: five box-duct sizes, smoke-only by default. */
public final class ExhaustDuctBlock extends BoxDuctBlock {

    public ExhaustDuctBlock(int size) {
        super(0, size);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExhaustDuctBlockEntity(pos, state);
    }
}
