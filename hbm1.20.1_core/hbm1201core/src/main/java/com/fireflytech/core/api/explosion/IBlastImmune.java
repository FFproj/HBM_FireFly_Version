package com.fireflytech.core.api.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block-level blast exemption (old {@code DecoBlockAlt}): a paced crater leaves the block in
 * place even though the engine would otherwise carve it.
 */
public interface IBlastImmune {

    boolean immuneToBlast(ServerLevel level, BlockPos pos, BlockState state, ExplosionSpec spec);
}
