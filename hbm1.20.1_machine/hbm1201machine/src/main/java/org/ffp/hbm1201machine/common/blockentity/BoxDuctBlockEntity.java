package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Shared block entity for the 15 box-duct blocks; behavior is the plain fluid pipe. */
public class BoxDuctBlockEntity extends FluidPipeBlockEntity {

    public BoxDuctBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOX_DUCT.get(), pos, state);
    }
}
