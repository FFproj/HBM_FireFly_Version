package org.ffp.hbm1201nuclear.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.ffp.hbm1201machine.common.machine.ModDamage;

/**
 * Old {@code HbmPotion.taint}: every other tick there is a 1/40 chance to take
 * {@code amplifier + 1} taint damage (old {@code ModDamageSource.taint}).
 */
public class TaintMobEffect extends MobEffect {

    /** Old potion colour. */
    public static final int COLOR = 0x800080;

    public TaintMobEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        // Old isReady(): par1 % 2 == 0.
        return duration % 2 == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().random.nextInt(40) == 0) {
            ModDamage.hurt(entity, ModDamage.TAINT, amplifier + 1);
        }
    }
}
