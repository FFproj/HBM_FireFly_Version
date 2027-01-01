package com.fireflytech.core.common.explosion;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Old {@code ExplosionNukeGeneric#dealDamage}, shared by the scheduled MK5 crater and the Fleija
 * MK3 sphere.
 *
 * <p>Linear falloff {@code maxDamage * (range - distance) / range}, line-of-sight check,
 * invulnerability frames ignored, five seconds of fire and a 0.2 knockback along the
 * blast-to-entity direction. {@code multiplier} is the port's {@code ExplosionSpec.entityDamage}:
 * one unit is {@value #DAMAGE_PER_UNIT} damage, so the old fixed 250 becomes 12.5.</p>
 */
public final class NukeDamage {

    /** Old {@code dealDamage}'s 250 damage per {@code entityDamage} unit. */
    public static final double DAMAGE_PER_UNIT = 20.0D;

    private NukeDamage() {}

    public static void deal(ServerLevel level, double x, double y, double z,
                            double range, double multiplier) {
        if (multiplier <= 0.0D || range <= 0.0D) return;

        AABB box = new AABB(x - range, y - range, z - range, x + range, y + range, z + range);
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box);
        Vec3 from = new Vec3(x, y, z);
        for (LivingEntity entity : entities) {
            if (!entity.isAlive()) continue;
            double distance = Math.sqrt(entity.distanceToSqr(x, y, z));
            if (distance > range) continue;

            Vec3 to = new Vec3(entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ());
            BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
            if (hit.getType() != HitResult.Type.MISS) continue;

            double falloff = (range - distance) / range;
            float damage = (float) (multiplier * DAMAGE_PER_UNIT * falloff);
            if (damage > 0.0F) {
                entity.invulnerableTime = 0; // old nuclearBlast damage ignored i-frames
                entity.hurt(level.damageSources().magic(), damage);
            }
            entity.setSecondsOnFire(5);

            if (entity.isAlive()) {
                double kx = entity.getX() - x;
                double ky = entity.getY() + entity.getEyeHeight() - y;
                double kz = entity.getZ() - z;
                double len = Math.sqrt(kx * kx + ky * ky + kz * kz);
                if (len > 1.0E-4D) {
                    entity.push(kx / len * 0.2D, ky / len * 0.2D, kz / len * 0.2D);
                }
            }
        }
    }
}
