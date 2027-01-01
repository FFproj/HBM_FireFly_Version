package com.fireflytech.core.api.explosion;

import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * Lifecycle hooks for effects and policy the engine does not own: mushroom clouds, shockwave
 * dust, screenshake packets, protection rules. Registered once at setup and invoked for every
 * blast, scheduled or instant.
 */
public interface IExplosionCallback {

    /**
     * Before anything is touched. Return a modified spec to change the blast, or null to cancel
     * it entirely (safe-zone protection, disabled warheads).
     */
    @Nullable
    default ExplosionSpec beforeExplosion(ExplosionContext context) {
        return context.spec();
    }

    /**
     * The blast has started / detonated. For a paced blast this runs on its first tick; for an
     * instant blast it runs after the crater and field were applied.
     *
     * @param x/y/z the detonation centre in world coordinates
     */
    void afterExplosion(ServerLevel level, double x, double y, double z, ExplosionSpec spec);

    /** Crater and aftermath are complete. */
    default void onBlastFinished(ExplosionContext context) {
    }
}
