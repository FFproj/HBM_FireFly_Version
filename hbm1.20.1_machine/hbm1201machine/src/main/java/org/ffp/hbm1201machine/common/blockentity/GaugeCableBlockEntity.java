package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.energy.CableTier;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Full-cube gauge cable (visual gauge; live FE/t counters are not ported yet). */
public final class GaugeCableBlockEntity extends CableBlockEntity {

    public GaugeCableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GAUGE_CABLE.get(), pos, state, CableTier.LV);
    }
}
