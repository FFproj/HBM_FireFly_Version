package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Full-cube gauge duct (visual gauge; live mB/t counters are not ported yet). */
public final class GaugeDuctBlockEntity extends FluidPipeBlockEntity {

    public GaugeDuctBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GAUGE_DUCT.get(), pos, state);
    }
}
