package org.ffp.hbm1201nuclear.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Old {@code HbmPotion.radx}: passive marker effect. The old {@code HazmatRegistry} added a flat
 * +0.2 resistance while it was active; that value is supplied through
 * {@code HazmatRegistry.installBonusProvider} in {@code CommonSetupEvents}, so the effect itself
 * has no per-tick action (old {@code isReady} returned false too).
 */
public class RadXMobEffect extends MobEffect {

    /** Old potion colour. */
    public static final int COLOR = 0xBB4B00;

    public RadXMobEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return false;
    }
}
