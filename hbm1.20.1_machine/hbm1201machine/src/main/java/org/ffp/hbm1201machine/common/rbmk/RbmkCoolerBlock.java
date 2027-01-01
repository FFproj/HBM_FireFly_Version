package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** RBMK cooler: cold perfluoromethyl in, hot out; removes heat in a 5x5 area. */
public class RbmkCoolerBlock extends RbmkColumnBlock {

    public RbmkCoolerBlock() {
        super(RbmkColumnKind.COOLER);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkCoolerBlockEntity(pos, state);
    }
}
