package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.fluid.FluidFilter;
import org.ffp.hbm1201machine.common.block.PipeAnchorBlock;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Pipe anchor: one open face (opposite FACING), all other sides blocked. */
public class PipeAnchorBlockEntity extends FluidPipeBlockEntity {

    public PipeAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PIPE_ANCHOR.get(), pos, state);
        Direction open = state.hasProperty(PipeAnchorBlock.FACING)
            ? PipeAnchorBlock.openSide(state) : Direction.DOWN;
        setClosedSides(0x3F & ~(1 << open.ordinal()));
    }

    @Override
    protected int skinForFilter(FluidFilter filter) {
        return 0;
    }
}
