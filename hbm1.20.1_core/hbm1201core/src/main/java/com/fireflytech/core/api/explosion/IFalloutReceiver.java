package com.fireflytech.core.api.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lets a block take the fallout of a detonation instead of the plain radiation field. The engine
 * calls this for every block inside the blast radius that implements it and skips the normal
 * per-position deposit — used by fallout collectors, filters and scrubbing machines.
 */
public interface IFalloutReceiver {

    /**
     * @param amount contamination that would have been deposited at this position
     */
    void receiveFallout(ServerLevel level, BlockPos pos, BlockState state, ExplosionSpec spec,
                        double amount);
}
