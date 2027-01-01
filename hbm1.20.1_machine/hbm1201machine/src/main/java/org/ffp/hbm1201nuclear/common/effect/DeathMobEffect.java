package org.ffp.hbm1201nuclear.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Old {@code HbmPotion.death}: a purely visual marker potion. The old {@code performEffect} and
 * {@code isReady} had no branch for it, so it does no damage, radiation or other tick work.
 *
 * <p>Its only job is the client-side model swap: while the effect is active the player is drawn
 * with the old "manly" model ({@code player_fem.obj}) instead of the vanilla skin. Both the
 * Maxwell 5G machine upgrade and the red pill apply it.</p>
 */
public class DeathMobEffect extends MobEffect {

    /** Old potion colour ({@code 0x111111}), registered as a beneficial effect. */
    public static final int COLOR = 0x111111;

    public DeathMobEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }
}
