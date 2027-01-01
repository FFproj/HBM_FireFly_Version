package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.fluid.FluidFilter;

/** Box-duct variant whose default label is the old smoke family. */
public final class ExhaustDuctBlockEntity extends BoxDuctBlockEntity {

    public static final ResourceLocation SMOKE_TAG =
        new ResourceLocation("hbm1201resource", "smoke");

    public ExhaustDuctBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        // level is null during construction, so this only stores the default filter; onLoad
        // registers the node and any later filter change refreshes the blockstate.
        setFilter(FluidFilter.ofTag(SMOKE_TAG, false));
    }
}
