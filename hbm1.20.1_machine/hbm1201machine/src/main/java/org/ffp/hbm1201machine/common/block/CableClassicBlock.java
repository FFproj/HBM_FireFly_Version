package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.energy.CableTier;
import org.ffp.hbm1201machine.common.blockentity.CableClassicBlockEntity;

/** Old {@code red_cable_classic}: the flat classic cable skin over the normal LV conductor. */
public final class CableClassicBlock extends CableBlock {

    public CableClassicBlock() {
        super(CableTier.LV);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CableClassicBlockEntity(pos, state);
    }
}
