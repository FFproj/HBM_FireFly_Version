package org.ffp.hbm1201nuclear.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Old {@code HbmPotion.lead}: every 60 ticks of the effect's duration it deals
 * {@code amplifier + 1} damage (old {@code ModDamageSource.lead}).
 *
 * <p>Applied by core heavy-metal pollution and by breaking blocks inside a heavy-metal cloud.
 * The port has no dedicated damage type yet, so this uses the generic magic source.</p>
 */
public class LeadMobEffect extends MobEffect {

    /** Old potion colour. */
    public static final int COLOR = 0x767682;

    public LeadMobEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        // Old isReady(): par1 % 60 == 0.
        return duration % 60 == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        entity.hurt(entity.damageSources().magic(), amplifier + 1);
    }
}
