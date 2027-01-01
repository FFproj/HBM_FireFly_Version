package com.fireflytech.core.api.radiation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/**
 * Content hook for the once-per-second radiation pass.
 *
 * <p>The default pass applies the built-in sickness stages (see the core effects). A registered
 * effect may return {@code true} to claim the entity — for example the nuclear creeper
 * transformation — and skip those built-in effects for that pass.</p>
 *
 * <p>Registered once during setup; effects run in registration order. With no effects
 * registered the hook costs one empty loop.</p>
 */
public interface RadiationEffect {

    /**
     * @param dose     the entity's accumulated dose in rads
     * @param doseRate the ambient field at the entity in RAD/s
     * @return true to skip the built-in sickness effects for this entity this pass
     */
    default boolean onSecond(ServerLevel level, LivingEntity entity, double dose, double doseRate) {
        return false;
    }

    /** Called after a dose value actually changed (treatment, commands, contamination). */
    default void onDoseChanged(LivingEntity entity, double oldDose, double newDose) {
    }
}
