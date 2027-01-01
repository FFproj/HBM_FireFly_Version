package com.fireflytech.core.common.radiation;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import com.fireflytech.core.api.hazard.HazmatRegistry;
import com.fireflytech.core.api.radiation.RadiationSystem;

/**
 * One old {@code ContaminationUtil.contaminate(entity, RADIATION, CREATIVE, amount)} call: the raw
 * amount goes into {@code radEnv}/{@code radBuf} first, then the dose is reduced by hazmat
 * attenuation, and creativity / young players / immune entities only skip the dose.
 *
 * <p>Used by the radiation potion effect and by the nuclear creeper's aura, so every per-tick
 * source follows the same order.</p>
 */
public final class RadiationExposure {

    private RadiationExposure() {}

    public static void contaminate(LivingEntity entity, double amount) {
        if (amount <= 0.0D || entity.level().isClientSide) return;

        RadiationBuffer.add(entity, amount);
        if (RadiationImmunity.isImmune(entity)) return;
        if (entity instanceof Player player && RadiationImmunity.doseExempt(player)) return;

        double attenuation = entity instanceof Player
            ? HazmatRegistry.attenuation(entity)
            : 1.0D;
        RadiationSystem.addDose(entity, amount * attenuation);
    }

    /**
     * Old {@code ContaminationType.RAD_BYPASS}: same creative/young/immune checks, but the dose is
     * not reduced by hazmat. Used by the MK5 airburst ({@code EntityNukeExplosionMK5#radiate}).
     */
    public static void contaminateBypass(LivingEntity entity, double amount) {
        if (amount <= 0.0D || entity.level().isClientSide) return;

        RadiationBuffer.add(entity, amount);
        if (RadiationImmunity.isImmune(entity)) return;
        if (entity instanceof Player player && RadiationImmunity.doseExempt(player)) return;

        RadiationSystem.addDose(entity, amount);
    }
}
