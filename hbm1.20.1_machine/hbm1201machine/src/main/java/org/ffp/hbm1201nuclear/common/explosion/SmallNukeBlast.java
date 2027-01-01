package org.ffp.hbm1201nuclear.common.explosion;

import com.fireflytech.core.common.explosion.NukeDamage;
import com.fireflytech.core.common.satellite.SatelliteDetection;
import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The shared halves of the old {@code ExplosionNukeSmall} / {@code XFactoryCatapult} mini-nuke
 * paths that the turret warheads need:
 *
 * <ul>
 *   <li>{@link #killDamage} — old {@code ExplosionNukeGeneric.dealDamage(killRadius)} with the
 *       default 250 damage, used by the HIMARS {@code PARAMS_MEDIUM} mini nuke (killRadius 55);</li>
 *   <li>{@link #radiation} — old {@code incrementRad}: a 5x5 chunk diamond, the centre receiving
 *       50 RAD/s and the neighbours 25 / 16.7 / 12.5 by Manhattan distance;</li>
 *   <li>{@link #reportLow} — old {@code XFactoryCatapult.spawnMush}, which reports every small
 *       nuke to the UWB detector satellite as a LOW burst for 15 seconds.</li>
 * </ul>
 *
 * <p>The mushroom particle and the muke sound stay at the call sites because they live in the
 * machine module's entity package.</p>
 */
public final class SmallNukeBlast {

    /** Old {@code ExplosionNukeSmall.PARAMS_MEDIUM.killRadius}. */
    public static final double KILL_RADIUS = 55.0D;
    /** Old {@code dealDamage}'s 250 max damage, expressed in {@link NukeDamage} units. */
    private static final double KILL_DAMAGE = 250.0D / NukeDamage.DAMAGE_PER_UNIT;

    private SmallNukeBlast() {}

    /** Old {@code ExplosionNukeGeneric.dealDamage(world, x, y, z, 55, 250)}. */
    public static void killDamage(ServerLevel level, double x, double y, double z) {
        NukeDamage.deal(level, x, y, z, KILL_RADIUS, KILL_DAMAGE);
    }

    /**
     * Old {@code incrementRad(world, x, y, z, mult)}: {@code |i| + |j| < 4} chunk offsets in a
     * 5x5 diamond, each receiving {@code 50 / (|i| + |j| + 1) * mult} RAD/s. The old code passed the
     * block coordinates {@code x + i * 16, y, z + j * 16} to the chunk handler, so the pulse is
     * applied to the chunk containing each of those blocks.
     */
    public static void radiation(ServerLevel level, double x, double y, double z, float mult) {
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                if (Math.abs(i) + Math.abs(j) < 4) {
                    double amount = 50.0F / (Math.abs(i) + Math.abs(j) + 1) * mult;
                    RadiationSystem.pulse(level, new BlockPos(
                        (int) Math.floor(x + i * 16.0D),
                        (int) Math.floor(y),
                        (int) Math.floor(z + j * 16.0D)), amount);
                }
            }
        }
    }

    /** Old {@code spawnMush}: every W9 / small-nuke detonation reports a LOW detector burst. */
    public static void reportLow(ServerLevel level, double x, double z) {
        SatelliteDetection.report(level, SatelliteDetection.DURATION_LOW,
            SatelliteDetection.Intensity.LOW, x, z);
    }

    /** Old {@code ExplosionNT.overrideResolution(64)} for the mini nuke's crater. */
    public static final int MINI_NUKE_RESOLUTION = 64;

    /**
     * The old {@code ExplosionNT} block pass used by the mini nuke: a 64-resolution ray grid is
     * sampled instead of vanilla's fixed 16, blocks are removed without drops
     * ({@code NODROP}/{@code NOHURT}), and the old {@code FIRE} attribute places fire above solid
     * ground with a one-in-three chance. Sound and particles stay suppressed
     * ({@code NOSOUND}/{@code NOPARTICLE}); the callers play the muke sound separately.
     */
    public static void explodeBlocks(ServerLevel level, @Nullable Entity source,
                                     double x, double y, double z, float radius) {
        if (radius <= 0.0F) return;

        ExplosionDamageCalculator calculator = new ExplosionDamageCalculator();
        Explosion explosion = new Explosion(level, source,
            level.damageSources().explosion(source, source), calculator,
            x, y, z, radius, false, Explosion.BlockInteraction.DESTROY);

        Set<BlockPos> affected = new HashSet<>();
        int res = MINI_NUKE_RESOLUTION;
        for (int i = 0; i < res; i++) {
            for (int j = 0; j < res; j++) {
                for (int k = 0; k < res; k++) {
                    if (i != 0 && i != res - 1 && j != 0 && j != res - 1
                        && k != 0 && k != res - 1) {
                        continue;
                    }
                    double dx = (double) i / (res - 1.0D) * 2.0D - 1.0D;
                    double dy = (double) j / (res - 1.0D) * 2.0D - 1.0D;
                    double dz = (double) k / (res - 1.0D) * 2.0D - 1.0D;
                    double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    dx /= length;
                    dy /= length;
                    dz /= length;

                    float power = radius * (0.7F + level.random.nextFloat() * 0.6F);
                    double cx = x;
                    double cy = y;
                    double cz = z;
                    for (float step = 0.3F; power > 0.0F; power -= step * 0.75F) {
                        BlockPos pos = BlockPos.containing(cx, cy, cz);
                        if (!level.isInWorldBounds(pos)) break;
                        BlockState state = level.getBlockState(pos);
                        if (!state.isAir()) {
                            FluidState fluid = level.getFluidState(pos);
                            Optional<Float> resistance = calculator.getBlockExplosionResistance(
                                explosion, level, pos, state, fluid);
                            if (resistance.isPresent()) {
                                power -= (resistance.get() + 0.3F) * step;
                            }
                        }
                        if (!state.isAir() && power > 0.0F) {
                            affected.add(pos);
                        }
                        cx += dx * step;
                        cy += dy * step;
                        cz += dz * step;
                    }
                }
            }
        }

        for (BlockPos pos : affected) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                state.onBlockExploded(level, pos, explosion);
            }
        }

        // Old ExAttrib.FIRE without ALLMOD: one in three destroyed air cells above solid ground.
        for (BlockPos pos : affected) {
            BlockPos below = pos.below();
            if (level.getBlockState(pos).isAir()
                && level.getBlockState(below).isSolidRender(level, below)
                && level.random.nextInt(3) == 0) {
                level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
            }
        }
    }

    /**
     * Old {@code EntityProcessorCrossSmooth(2, fixedDamage).withRangeMod(1.5F)} used by the W9
     * shell ({@code LAMBDA_NUKE_STANDARD}): entity-only damage with no block destruction.
     *
     * <p>{@code size = radius * 2 * rangeMod} (30 for the W9), the distance is measured from the
     * blast to the entity's bounding box, visibility is the maximum {@code getSeenPercent} over
     * seven nodes (centre plus the six axes at two blocks), and the damage falls off linearly to
     * zero at the edge. Knockback is scaled by visibility.</p>
     */
    public static void smoothDamage(ServerLevel level, double x, double y, double z,
                                    float radius, float rangeMod, float fixedDamage) {
        double size = radius * 2.0D * rangeMod;
        if (size <= 0.0D) return;

        AABB box = new AABB(x - size, y - size, z - size, x + size, y + size, z + size);
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box);
        Vec3[] nodes = {
            new Vec3(x, y, z),
            new Vec3(x + 2.0D, y, z), new Vec3(x - 2.0D, y, z),
            new Vec3(x, y + 2.0D, z), new Vec3(x, y - 2.0D, z),
            new Vec3(x, y, z + 2.0D), new Vec3(x, y, z - 2.0D)
        };

        for (LivingEntity entity : entities) {
            if (!entity.isAlive() || entity.isSpectator()) continue;
            AABB bb = entity.getBoundingBox();
            double xDist = bb.minX <= x && bb.maxX >= x ? 0.0D
                : Math.min(Math.abs(bb.minX - x), Math.abs(bb.maxX - x));
            double yDist = bb.minY <= y && bb.maxY >= y ? 0.0D
                : Math.min(Math.abs(bb.minY - y), Math.abs(bb.maxY - y));
            double zDist = bb.minZ <= z && bb.maxZ >= z ? 0.0D
                : Math.min(Math.abs(bb.minZ - z), Math.abs(bb.maxZ - z));
            double distance = Math.sqrt(xDist * xDist + yDist * yDist + zDist * zDist);
            double scaled = distance / size;
            if (scaled > 1.0D) continue;

            double density = 0.0D;
            for (Vec3 node : nodes) {
                density = Math.max(density, Explosion.getSeenPercent(node, entity));
            }
            if (density < 0.125D) continue;

            float damage = (float) (fixedDamage * (1.0D - scaled));
            if (damage > 0.0F) {
                entity.hurt(level.damageSources().explosion(null, null), damage);
            }

            double kx = entity.getX() - x;
            double ky = entity.getY() + entity.getEyeHeight() - y;
            double kz = entity.getZ() - z;
            double length = Math.sqrt(kx * kx + ky * ky + kz * kz);
            if (length > 1.0E-4D) {
                double knockback = (1.0D - scaled) * density;
                entity.push(kx / length * knockback, ky / length * knockback,
                    kz / length * knockback);
            }
        }
    }
}
