package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.energy.CableTier;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Shared BE for the five box-cable sizes. */
public final class CableBoxBlockEntity extends CableBlockEntity {

    public CableBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CABLE_BOX.get(), pos, state, CableTier.LV);
    }
}
