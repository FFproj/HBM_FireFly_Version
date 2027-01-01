package org.ffp.hbm1201nuclear.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import com.fireflytech.core.common.radiation.RadiationExposure;

/**
 * Old {@code HbmPotion.radiation}: a timed exposure debuff. Every tick it feeds
 * {@code (amplifier + 1) × 0.05} RAD through the old {@code ContaminationUtil.contaminate} path:
 * raw amount into {@code radEnv}/{@code radBuf} first, dose after hazmat attenuation, and the
 * creative / young-player / immunity exemptions apply to the dose only.
 *
 * <p>Durations and amplifiers come straight from the sources (waste mycelium III/30 s, trinitite
 * II/5 s, ZIRNOX debris VII·IV/60 s, …), exactly like the old {@code addPotionEffect} calls.</p>
 */
public class RadiationMobEffect extends MobEffect {

    /** Old potion colour. */
    public static final int COLOR = 0x84C128;

    public RadiationMobEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true; // old isReady() was always true for the radiation potion
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        // Old contaminate(): radEnv first, dose after attenuation/exemptions.
        RadiationExposure.contaminate(entity, 0.05D * (amplifier + 1));
    }
}
