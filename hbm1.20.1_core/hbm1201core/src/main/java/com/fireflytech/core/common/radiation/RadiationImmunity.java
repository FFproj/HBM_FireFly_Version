package com.fireflytech.core.common.radiation;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import com.fireflytech.core.api.radiation.RadiationSystem;

/**
 * Old {@code ContaminationUtil.isRadImmune} plus the player exemptions.
 *
 * <p>The vanilla members (zombie, skeleton, mooshroom, ocelot) are built into
 * {@link RadiationSystem#isImmune}; content modules add their own entities through
 * {@link RadiationSystem#registerImmunity}. This class is the convenience wrapper for code that
 * used the old name.</p>
 */
public final class RadiationImmunity {

    private RadiationImmunity() {}

    public static boolean isImmune(LivingEntity entity) {
        return RadiationSystem.isImmune(entity);
    }

    /**
     * Old {@code ContaminationUtil.contaminate}: creative players and players younger than 200
     * ticks skip the dose, while the raw amount still lands in {@code radEnv} (so the geiger and
     * dosimeter keep showing the environment). Spectator mode is the 1.20 counterpart of the old
     * creative exception.
     */
    public static boolean doseExempt(Player player) {
        return player.isCreative() || player.isSpectator() || player.tickCount < 200;
    }
}
