package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.energy.CableTier;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Classic cable BE: same LV conductor with its own registry type. */
public final class CableClassicBlockEntity extends CableBlockEntity {

    public CableClassicBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CABLE_CLASSIC.get(), pos, state, CableTier.LV);
    }
}
