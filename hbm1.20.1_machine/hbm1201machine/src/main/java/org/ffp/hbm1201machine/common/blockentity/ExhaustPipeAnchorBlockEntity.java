package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.fluid.FluidFilter;

/** Exhaust anchor: smoke-tag default, one open face. */
public final class ExhaustPipeAnchorBlockEntity extends PipeAnchorBlockEntity {

    public static final ResourceLocation SMOKE_TAG =
        new ResourceLocation("hbm1201resource", "smoke");

    public ExhaustPipeAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        setFilter(FluidFilter.ofTag(SMOKE_TAG, false));
    }
}
