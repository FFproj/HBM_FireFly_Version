package org.ffp.hbm1201nuclear.common.hazard;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.hazard.HazardRegistry;
import com.fireflytech.core.api.hazard.HazardSink;
import com.fireflytech.core.api.hazard.HazardType;
import com.fireflytech.core.api.hazard.HazmatRegistry;
import com.fireflytech.core.api.radiation.RadiationSystem;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import com.fireflytech.core.common.radiation.RadiationBuffer;
import com.fireflytech.core.common.radiation.RadiationImmunity;

/**
 * Turns hazard ticks into effects; the 1.20.1 counterpart of the old
 * {@code com.hbm.hazard.type.HazardType*} classes.
 *
 * <p>Hazard levels are per-second amounts in the old sense (radiation is RAD/s, hot is seconds of
 * fire, blinding is ticks). {@link HazardRegistry} applies this sink once per second, so the full
 * level is applied in one pass; radiation is added to the holder's dose after the worn armor's
 * {@link HazmatRegistry#attenuation} is applied, like the old {@code HazardTypeRadiation}.</p>
 *
 * <p>Actions that destroy the stack (explosive/hydroactive) empty the passed stack, which is the
 * live inventory stack during an inventory pass — same as the old {@code stack.stackSize = 0}.</p>
 */
public final class NuclearHazardSink implements HazardSink {

    private NuclearHazardSink() {}

    public static void install() {
        HazardRegistry.installSink(new NuclearHazardSink());
    }

    @Override
    public void onHolder(LivingEntity holder, ItemStack stack, HazardType type, float level) {
        if (level <= 0.0F || holder.level().isClientSide) return;

        switch (type) {
            // Old HazardTypeRadiation: contaminate the holder once per tick with the armor-reduced
            // level. One pass per second, so the full level is applied. Creative mode and immune
            // entities were exempt from the dose, but old contaminate() fed radEnv with the raw
            // level before those checks — a held uranium ingot still shows up in the geiger /
            // dosimeter "environment" reading even in creative. Old calculateRadiationMod
            // returned 1.0 for non-players, so only players get hazmat attenuation.
            case RADIATION -> {
                // Old HazardTypeRadiation#onUpdate: level *= stack.stackSize before contaminating.
                // A stack of 64 uranium ingots therefore irradiates 64x as much as a single one.
                float effective = level * stack.getCount();
                RadiationBuffer.add(holder, effective);
                if (RadiationImmunity.isImmune(holder)) return;
                if (holder instanceof Player player && RadiationImmunity.doseExempt(player)) return;
                double attenuation = holder instanceof Player
                    ? HazmatRegistry.attenuation(holder) : 1.0D;
                RadiationSystem.addDose(holder, effective * attenuation);
            }
            case HOT -> {
                if (NuclearConfig.disableHot) return;
                if (!holder.isInWaterOrRain()) {
                    holder.setSecondsOnFire((int) Math.ceil(level));
                }
            }
            case BLINDING -> {
                if (NuclearConfig.disableBlinding) return;
                if (holder instanceof Player) {
                    holder.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) Math.ceil(level), 0));
                }
            }
            case HYDROACTIVE -> {
                if (NuclearConfig.disableHydroactive) return;
                if (holder.isInWaterOrRain() && !stack.isEmpty()) {
                    detonate(holder.level(), eyePos(holder), level);
                    stack.setCount(0);
                }
            }
            case EXPLOSIVE -> {
                if (NuclearConfig.disableExplosive) return;
                if (holder.isOnFire() && !stack.isEmpty()) {
                    detonate(holder.level(), eyePos(holder), level);
                    stack.setCount(0);
                }
            }
            // ASBESTOS / COAL build up the old lung counters and DIGAMMA adds its own stat; both
            // need per-entity condition data that arrives with the radiation/contamination step.
            // They are intentionally inert rather than mapped onto wrong vanilla damage; the old
            // disable flags are still honoured so the config surface stays complete.
            case ASBESTOS -> {
                if (NuclearConfig.disableAsbestos) return;
            }
            case COAL -> {
                if (NuclearConfig.disableCoal) return;
            }
            case DIGAMMA -> { }
        }
    }

    @Override
    public void onDrop(ItemEntity item, ItemStack stack, HazardType type, float level) {
        if (level <= 0.0F || item.level().isClientSide) return;

        switch (type) {
            case EXPLOSIVE -> {
                if (NuclearConfig.disableExplosive) return;
                if (item.isOnFire()) {
                    detonate(item.level(), item.blockPosition(), level);
                    item.discard();
                }
            }
            case HYDROACTIVE -> {
                if (NuclearConfig.disableHydroactive) return;
                if (item.isInWater()) {
                    detonate(item.level(), item.blockPosition(), level);
                    item.discard();
                }
            }
            default -> { }
        }
    }

    private static void detonate(Level level, BlockPos pos, float power) {
        ExplosionEngine.explode(level, pos, Math.max(power, 1.0F), 0.0F);
    }

    private static BlockPos eyePos(LivingEntity entity) {
        return BlockPos.containing(entity.getX(), entity.getY() + entity.getEyeHeight() - 0.2D, entity.getZ());
    }
}
