package com.fireflytech.core.api.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Passed to the lifecycle callbacks ({@link IExplosionCallback#beforeExplosion} and
 * {@link IExplosionCallback#onBlastFinished}).
 *
 * @param elapsedTicks ticks since detonation (0 for the pre-detonation call)
 */
public record ExplosionContext(ServerLevel level, BlockPos center, ExplosionSpec spec,
                               int elapsedTicks, Phase phase) {

    public enum Phase {
        /** Before any block is touched; the spec may still be replaced or cancelled. */
        BEFORE,
        /** The paced crater is running. */
        RUNNING,
        /** Crater and aftermath are complete. */
        FINISHED
    }

    public double x() {
        return center.getX() + 0.5D;
    }

    public double y() {
        return center.getY() + 0.5D;
    }

    public double z() {
        return center.getZ() + 0.5D;
    }
}
