package org.ffp.hbm1201nuclear.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import com.fireflytech.core.api.radiation.RadiationSystem;

/**
 * Old {@code HbmPotion.radaway}: removes {@code (amplifier + 1)} RAD every tick while active.
 * The consumables give it for 140 / 350 / 500 ticks (1 / 1 / 1 rad per tick in the old item).
 */
public class RadAwayMobEffect extends MobEffect {

    /** Old potion colours for radaway. */
    public static final int COLOR = 0xBB4B00;

    public RadAwayMobEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true; // old isReady() was always true for the radaway potion
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        RadiationSystem.addDose(entity, -(amplifier + 1));
    }
}
