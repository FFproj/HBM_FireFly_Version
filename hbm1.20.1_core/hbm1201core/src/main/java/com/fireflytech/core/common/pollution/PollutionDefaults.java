package com.fireflytech.core.common.pollution;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.hazard.ProtectionClass;
import com.fireflytech.core.api.hazard.ProtectionRegistry;
import com.fireflytech.core.api.pollution.PollutionEffect;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.common.config.Config;

import java.util.UUID;

/**
 * The core's default {@link PollutionSystem.Engine} plus the old {@code PollutionHandler}
 * server passes and mob buff.
 *
 * <p>Installed by {@code CoreEngines.installDefaults()}; a content module normally does not
 * replace it. Effects are added through {@link PollutionSystem#registerEffect}.</p>
 */
public final class PollutionDefaults implements PollutionSystem.Engine {

    private static final UUID MAX_HEALTH_ID =
        UUID.fromString("25462f6c-2cb2-4ca8-9b47-3a011cc61207");
    private static final UUID ATTACK_DAMAGE_ID =
        UUID.fromString("8f442d7c-d03f-49f6-a040-249ae742eed9");

    private PollutionDefaults() {}

    public static void install() {
        PollutionSystem.install(new PollutionDefaults());
    }

    // ------------------------------------------------------------------ Engine

    @Override
    public void add(Level level, BlockPos pos, PollutionType type, float amount) {
        if (!(level instanceof ServerLevel serverLevel) || !Config.pollutionEnabled) return;
        PollutionSavedData.get(serverLevel).increment(pos, type, amount);
    }

    @Override
    public void set(Level level, BlockPos pos, PollutionType type, float amount) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        PollutionSavedData.get(serverLevel).set(pos, type, amount);
    }

    @Override
    public float get(Level level, BlockPos pos, PollutionType type) {
        if (!(level instanceof ServerLevel serverLevel) || !Config.pollutionEnabled) return 0.0F;
        PollutionSavedData data = PollutionSavedData.peek(serverLevel);
        return data == null ? 0.0F : data.get(pos, type);
    }

    @Override
    public void clear(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        PollutionSavedData data = PollutionSavedData.peek(serverLevel);
        if (data != null) data.clear();
    }

    // ------------------------------------------------------------------ passes

    /** Old updateSystem: diffusion every 60 ticks, destruction every 20 ticks. */
    public static void tick(ServerLevel level, int serverTick) {
        if (!Config.pollutionEnabled || serverTick % 20 != 0) return;
        PollutionSavedData data = PollutionSavedData.peek(level);
        if (data == null) return;

        data.destructionPass(level);
        if (serverTick % 60 == 0) {
            data.spreadPass();
            data.notifySpread(level);
        }
    }

    /**
     * Old {@code decorateMob}: soot above the threshold buffs newly spawned hostile mobs
     * (+100% health, +150% damage, healed to full).
     */
    public static void buffMob(Mob mob) {
        if (!Config.pollutionEnabled || !(mob instanceof Enemy)) return;
        if (mob.level().isClientSide) return;

        float soot = PollutionSystem.get(mob.level(), mob.blockPosition(), PollutionType.SOOT);
        if (soot <= Config.pollutionMobThreshold) return;

        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getModifier(MAX_HEALTH_ID) == null) {
            health.addPermanentModifier(new AttributeModifier(MAX_HEALTH_ID,
                "Pollution health increase", 1.0D, AttributeModifier.Operation.ADDITION));
        }
        AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null && damage.getModifier(ATTACK_DAMAGE_ID) == null) {
            damage.addPermanentModifier(new AttributeModifier(ATTACK_DAMAGE_ID,
                "Pollution damage increase", 1.5D, AttributeModifier.Operation.ADDITION));
        }
        mob.setHealth(mob.getMaxHealth());

        for (PollutionEffect effect : PollutionSystem.effects()) {
            effect.onMobSpawn(mob, soot);
        }
    }

    // ------------------------------------------------------------ entity effects (old EntityEffectHandler)

    /**
     * Old {@code EntityEffectHandler.handlePollution} + {@code handleLungDisease}, condensed into
     * one entry point: poison and lead run every 60 ticks, the soot cough check runs every tick
     * (its frequency is tick-based).
     */
    public static void tickLiving(LivingEntity entity) {
        if (!Config.pollutionEnabled) return;
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (!entity.isAlive() || entity.isSpectator()) return;

        BlockPos pos = BlockPos.containing(entity.getX(),
            entity.getY() + entity.getEyeHeight(), entity.getZ());
        int tick = entity.tickCount;

        if (Config.pollutionSoot) lung(level, entity, pos, tick);
        if (tick % 60 == 0) {
            if (Config.pollutionPoison) poison(level, entity, pos);
            if (Config.pollutionLead) lead(level, entity, pos);
        }
    }

    private static void poison(ServerLevel level, LivingEntity entity, BlockPos pos) {
        if (ProtectionRegistry.hasProtection(entity, ProtectionClass.GAS_BLISTERING)) return;
        float poison = PollutionSystem.get(level, pos, PollutionType.POISON);
        if (poison <= 10.0F) return;

        if (poison < 25.0F) {
            entity.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        } else if (poison < 50.0F) {
            entity.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
        } else {
            entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 2));
        }
    }

    private static void lead(ServerLevel level, LivingEntity entity, BlockPos pos) {
        MobEffect lead = PollutionSystem.leadEffect();
        if (lead == null) return;
        if (ProtectionRegistry.hasProtection(entity, ProtectionClass.PARTICLE_FINE)) return;

        float metal = PollutionSystem.get(level, pos, PollutionType.HEAVYMETAL);
        if (metal <= 25.0F) return;

        // Old thresholds: 25–50 → level I, 50–75 → level III, 75+ → level III.
        int amplifier = metal < 50.0F ? 0 : 2;
        entity.addEffect(new MobEffectInstance(lead, 100, amplifier));
    }

    private static void lung(ServerLevel level, LivingEntity entity, BlockPos pos, int tick) {
        if (!(entity instanceof Player)) return;
        if (ProtectionRegistry.hasProtection(entity, ProtectionClass.PARTICLE_COARSE)) return;

        float soot = PollutionSystem.get(level, pos, PollutionType.SOOT);
        int freq = coughInterval(soot);
        if (freq < 0) return;
        if (tick % freq != Math.floorMod(entity.getId(), freq)) return;

        // Old sound was hbm:player.cough; the port has no such asset yet.
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
            SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /**
     * Old cough cadence for soot alone: {@code max(1000 - 950 × min(soot/100, 1), 20)} ticks.
     * Returns {@code -1} below the old cough threshold (soot 30).
     *
     * <p>Old weakness/confusion came from the black-lung/asbestos counters, not from soot, so they
     * are not applied here — those counters belong to the gas/coal hazard batch.</p>
     */
    public static int coughInterval(float soot) {
        if (soot <= 30.0F) return -1;
        double total = Math.min(soot / 100.0D, 1.0D);
        return Math.max((int) (1000.0D - 950.0D * total), 20);
    }
}
