package com.fireflytech.core.common.radiation;

import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import com.fireflytech.core.api.radiation.RadiationSystem;

/**
 * Radiation sickness stages and their effects, ported from the old
 * {@code EntityEffectHandler.handleRadiationEffect}.
 *
 * <p>Thresholds are unchanged: 200 (light), 400, 600, 800 (severe) and 1000 (fatal — the dose is
 * dealt as damage and reset). The old code rolled its random effects every tick; this port runs
 * once per second, so the roll denominators are divided by {@link #PASSES_PER_SECOND} to keep the
 * same average frequency.</p>
 *
 * <p>Content-specific transformations (the old mod's nuclear creeper) are not here: they are
 * registered through {@link RadiationSystem#registerEffect}. The vanilla cow/villager
 * transformations stay in the default pass.</p>
 */
public final class RadiationEffects {

    /** Hazard/tick passes per second; the old per-tick roll denominators are scaled by this. */
    public static final int PASSES_PER_SECOND = 20;

    private RadiationEffects() {}

    /** 0 = none, 1 = 200+, 2 = 400+, 3 = 600+, 4 = 800+, 5 = 1000+ (fatal). */
    public static int stage(double dose) {
        if (dose >= 1000.0D) return 5;
        if (dose >= 800.0D) return 4;
        if (dose >= 600.0D) return 3;
        if (dose >= 400.0D) return 2;
        if (dose >= 200.0D) return 1;
        return 0;
    }

    /** Applies the effects of the entity's current dose; call once per radiation pass. */
    public static void apply(LivingEntity entity, RandomSource random) {
        if (entity.isDeadOrDying() || entity.level().isClientSide) return;
        if (entity instanceof Player player && player.isCreative()) return;

        double dose = RadiationSystem.dose(entity);

        // Old handleRadiationEffect TRANSFORMATIONS (checked before the 200-rad gate).
        if (entity instanceof Cow cow && !(entity instanceof MushroomCow) && dose >= 50.0D) {
            cow.convertTo(EntityType.MOOSHROOM, false);
            return;
        }
        if (entity instanceof Villager villager && dose >= 500.0D) {
            villager.convertTo(EntityType.ZOMBIE, false);
            return;
        }

        if (dose < 200.0D) return;

        int stage = stage(dose);
        if (stage >= 5) {
            // Old: 1000 damage, then the dose is reset.
            entity.hurt(entity.damageSources().magic(), 1000.0F);
            RadiationSystem.setDose(entity, 0.0D);
            if (!(entity instanceof Player) && entity.getHealth() > 0.0F) {
                entity.hurt(entity.damageSources().magic(), Float.MAX_VALUE);
            }
            return;
        }

        switch (stage) {
            case 4 -> {
                if (roll(random, 300)) add(entity, MobEffects.CONFUSION, 5 * 30, 0);
                if (roll(random, 300)) add(entity, MobEffects.MOVEMENT_SLOWDOWN, 10 * 20, 2);
                if (roll(random, 300)) add(entity, MobEffects.WEAKNESS, 10 * 20, 2);
                if (roll(random, 500)) add(entity, MobEffects.POISON, 3 * 20, 2);
                if (roll(random, 700)) add(entity, MobEffects.WITHER, 3 * 20, 1);
            }
            case 3 -> {
                if (roll(random, 300)) add(entity, MobEffects.CONFUSION, 5 * 30, 0);
                if (roll(random, 300)) add(entity, MobEffects.MOVEMENT_SLOWDOWN, 10 * 20, 2);
                if (roll(random, 300)) add(entity, MobEffects.WEAKNESS, 10 * 20, 2);
                if (roll(random, 500)) add(entity, MobEffects.POISON, 3 * 20, 1);
            }
            case 2 -> {
                if (roll(random, 300)) add(entity, MobEffects.CONFUSION, 5 * 30, 0);
                if (roll(random, 500)) add(entity, MobEffects.MOVEMENT_SLOWDOWN, 5 * 20, 0);
                if (roll(random, 300)) add(entity, MobEffects.WEAKNESS, 5 * 20, 1);
            }
            default -> {
                if (roll(random, 300)) add(entity, MobEffects.CONFUSION, 5 * 20, 0);
                if (roll(random, 500)) add(entity, MobEffects.WEAKNESS, 5 * 20, 0);
            }
        }
    }

    /**
     * One independent roll with the old per-tick denominator; returns true when the effect fires.
     * Running at {@link #PASSES_PER_SECOND} the same denominator keeps the average rate.
     */
    private static boolean roll(RandomSource random, int oldDenominator) {
        return random.nextInt(Math.max(oldDenominator / PASSES_PER_SECOND, 1)) == 0;
    }

    private static void add(LivingEntity entity, MobEffect effect, int ticks, int amplifier) {
        entity.addEffect(new MobEffectInstance(effect, ticks, amplifier));
    }
}
