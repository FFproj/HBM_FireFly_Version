package com.fireflytech.core.api.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Block-level crater conversion: instead of removing the block, a paced crater places the
 * returned state (old sellafield/waste conversions). Returning null keeps the default removal.
 */
public interface IBlastConversion {

    @Nullable
    BlockState blastResult(ServerLevel level, BlockPos pos, BlockState state, ExplosionSpec spec);
}
