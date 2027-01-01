package com.fireflytech.core.api.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Content hook for effects the core explosion engine does not own: water evaporation, zombie
 * conversion, fallout rain, weather.
 *
 * <p>Registered once during setup; the core calls every hook in registration order. A core-only
 * installation registers none, so blasts still crater, damage and deposit the chunk field.</p>
 */
public interface ExplosionAftermath {

    /** Instant (non-paced) blast finished; used for small-nuke fallout rain. */
    default void onInstantBlast(ServerLevel level, BlockPos center, ExplosionSpec spec) {
    }

    /**
     * First crater tick, matching the old MK4 order (before the crater is carved).
     *
     * @param balefire whether this blast uses the green balefire flag
     */
    default void onCraterStart(ServerLevel level, BlockPos center, float radius,
                               ExplosionSpec spec, boolean balefire) {
    }

    /**
     * Crater complete; the old MK5 spawned its fallout rain here.
     *
     * @param earlyFieldChunkRadius chunk radius already deposited at detonation (0 = none)
     * @return true when a content effect took over the fallout field (the core then skips its
     *         own deposit)
     */
    default boolean onCraterComplete(ServerLevel level, BlockPos center, float radius,
                                     ExplosionSpec spec, boolean balefire,
                                     int earlyFieldChunkRadius) {
        return false;
    }
}
