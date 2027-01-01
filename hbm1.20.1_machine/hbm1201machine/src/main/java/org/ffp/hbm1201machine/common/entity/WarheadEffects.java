package org.ffp.hbm1201machine.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Shared impact effects for the missile warheads. First slice: HE, incendiary, cluster and
 * bunker-buster; nuclear/balefire/taint/EMP/MIRV arrive with the later warhead batches.
 */
public final class WarheadEffects {

    public enum Kind {
        HE,
        INCENDIARY,
        CLUSTER,
        BUSTER,
        NUCLEAR,
        BALEFIRE,
        TAINT,
        EMP,
        N2,
        CLOUD,
        TURBINE
    }

    private WarheadEffects() {
    }

    public static void detonate(Level level, Entity source, double x, double y, double z,
                                Kind kind, float strength) {
        switch (kind) {
            case HE -> explode(level, source, x, y, z, strength);
            case INCENDIARY -> {
                explode(level, source, x, y, z, strength);
                ignite(level, x, y, z, 5);
            }
            case CLUSTER -> {
                explode(level, source, x, y, z, Math.min(5.0F, strength));
                for (int i = 0; i < 10; i++) {
                    double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
                    double radius = 2.5D + level.getRandom().nextDouble() * 4.0D;
                    explode(level, source, x + Math.cos(angle) * radius, y,
                        z + Math.sin(angle) * radius, 3.0F);
                }
            }
            case BUSTER -> {
                // Old EntityMissileBunkerBuster: fifteen stacked 5-strength blasts downward.
                for (int i = 0; i < 12; i++) {
                    explode(level, source, x, y - i, z, 5.0F);
                }
            }
            case NUCLEAR -> nuclear(level, x, y, z, Math.max(20, (int) (strength * 8.0F)),
                false);
            case BALEFIRE -> balefire(level, x, y, z, 50);
            case TAINT -> taint(level, source, x, y, z);
            case EMP -> emp(level, x, y, z, 50);
            case N2 -> nuclearNoRad(level, x, y, z, Math.max(20, (int) (strength * 8.0F)));
            case CLOUD -> cloud(level, x, y, z);
            case TURBINE -> turbine(level, source, x, y, z, strength);
        }
    }

    /** old EntityNukeExplosionMK5.statFacNoRad: same crater/cloud, zero fallout. */
    public static void nuclearNoRad(Level level, double x, double y, double z, int radius) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        com.fireflytech.core.api.explosion.ExplosionEngine.detonateScheduled(server,
            BlockPos.containing(x, y, z),
            com.fireflytech.core.api.explosion.ExplosionSpec.builder(
                    com.fireflytech.core.api.explosion.ExplosionType.NUKE)
                .radius(radius)
                .radiation(0.0F)
                .falloutField(false)
                .falloutRain(false)
                .entityDamage(12.5D)
                .build());
    }

    /** Old ExplosionChaos.spawnPoisonCloud: a lingering vanilla poison cloud. */
    public static void cloud(Level level, double x, double y, double z) {
        net.minecraft.world.entity.AreaEffectCloud cloud =
            new net.minecraft.world.entity.AreaEffectCloud(level, x, y, z);
        cloud.setRadius(2.5F);
        cloud.setDuration(750);
        cloud.setParticle(net.minecraft.core.particles.ParticleTypes.ENTITY_EFFECT);
        cloud.addEffect(new net.minecraft.world.effect.MobEffectInstance(
            net.minecraft.world.effect.MobEffects.POISON, 200, 1));
        level.addFreshEntity(cloud);
    }

    /**
     * Old EntityMissileVolcano: a 10-strength blast, a 3x3x3 magma plug and a volcano core at
     * the impact point. The old {@code volcanic_lava_block} is not registered, so magma stands
     * in for it.
     */
    public static void volcano(Level level, Entity source, double x, double y, double z) {
        explode(level, source, x, y, z, 10.0F);
        BlockPos center = BlockPos.containing(x, y, z);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1),
            center.offset(1, 1, 1))) {
            level.setBlockAndUpdate(pos, Blocks.MAGMA_BLOCK.defaultBlockState());
        }
        level.setBlockAndUpdate(center,
            org.ffp.hbm1201nuclear.common.init.ModBlocks.VOLCANO_CORE.get()
                .defaultBlockState());
    }

    /** Old TURBINE warhead: 10-strength blast plus a ring of turbine blades (shrapnel). */
    public static void turbine(Level level, Entity source, double x, double y, double z,
                               float strength) {
        explode(level, source, x, y, z, 10.0F);
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        int count = Math.max(8, (int) strength);
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count;
            org.ffp.hbm1201nuclear.common.entity.ShrapnelEntity.spawn(server,
                x, y + 0.5D, z, Math.cos(angle) * 1.2D, 0.2D, Math.sin(angle) * 1.2D, true);
        }
    }

    /** Scheduled mushroom-cloud nuke; radius comes from the old missileRadius config. */
    public static void nuclear(Level level, double x, double y, double z, int radius,
                               boolean mirv) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        com.fireflytech.core.api.explosion.ExplosionEngine.detonateScheduled(server,
            BlockPos.containing(x, y, z),
            com.fireflytech.core.api.explosion.ExplosionSpec.builder(
                    com.fireflytech.core.api.explosion.ExplosionType.NUKE)
                .radius(mirv ? radius * 2 : radius)
                .radiation(radius * 10.0F)
                .entityDamage(12.5D)
                .build());
    }

    public static void balefire(Level level, double x, double y, double z, int radius) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        com.fireflytech.core.api.explosion.ExplosionEngine.detonateScheduled(server,
            BlockPos.containing(x, y, z),
            com.fireflytech.core.api.explosion.ExplosionSpec.builder(
                    com.fireflytech.core.api.explosion.ExplosionType.BALEFIRE)
                .radius(radius)
                .radiation(radius * 5.0F)
                .build());
    }

    public static void taint(Level level, Entity source, double x, double y, double z) {
        explode(level, source, x, y, z, 5.0F);
        BlockPos center = BlockPos.containing(x, y, z);
        for (int i = 0; i < 100; i++) {
            BlockPos pos = center.offset(level.getRandom().nextInt(11) - 5,
                level.getRandom().nextInt(11) - 5, level.getRandom().nextInt(11) - 5);
            if (!level.getBlockState(pos).isSolid()) continue;
            level.setBlockAndUpdate(pos,
                org.ffp.hbm1201nuclear.common.init.ModBlocks.TAINT.get()
                    .defaultBlockState());
        }
    }

    /** Drains FE from block entities in the radius; no crater (old EntityEMPBlast). */
    public static void emp(Level level, double x, double y, double z, int radius) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        int chunkRadius = (radius >> 4) + 1;
        int centerChunkX = BlockPos.containing(x, y, z).getX() >> 4;
        int centerChunkZ = BlockPos.containing(x, y, z).getZ() >> 4;
        for (int cx = centerChunkX - chunkRadius; cx <= centerChunkX + chunkRadius; cx++) {
            for (int cz = centerChunkZ - chunkRadius; cz <= centerChunkZ + chunkRadius; cz++) {
                net.minecraft.world.level.chunk.LevelChunk chunk = server.getChunk(cx, cz);
                for (net.minecraft.world.level.block.entity.BlockEntity be
                    : chunk.getBlockEntities().values()) {
                    if (be.getBlockPos().distSqr(BlockPos.containing(x, y, z))
                        > (double) radius * radius) {
                        continue;
                    }
                    be.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
                        .ifPresent(storage -> storage.extractEnergy(Integer.MAX_VALUE, false));
                }
            }
        }
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
            x, y + 1.0D, z, 80, 1.0D, 1.0D, 1.0D, 0.4D);
    }

    private static void explode(Level level, Entity source, double x, double y, double z,
                                float strength) {
        level.explode(source, x, y, z, strength, true, Level.ExplosionInteraction.TNT);
    }

    private static void ignite(Level level, double x, double y, double z, int radius) {
        BlockPos center = BlockPos.containing(x, y, z);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -2, -radius),
            center.offset(radius, 2, radius))) {
            if (!level.isEmptyBlock(pos)) continue;
            if (!level.getBlockState(pos.below()).isSolid()) continue;
            if (level.getRandom().nextFloat() < 0.45F) {
                level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
            }
        }
    }

    public static Kind forWarheadName(String name) {
        String lower = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        if (lower.startsWith("inc")) return Kind.INCENDIARY;
        if (lower.startsWith("cluster")) return Kind.CLUSTER;
        if (lower.startsWith("buster")) return Kind.BUSTER;
        if (lower.startsWith("nuclear")) return Kind.NUCLEAR;
        if (lower.startsWith("tx")) return Kind.NUCLEAR;
        if (lower.startsWith("balefire")) return Kind.BALEFIRE;
        if (lower.startsWith("taint")) return Kind.TAINT;
        if (lower.startsWith("n2")) return Kind.N2;
        if (lower.startsWith("cloud")) return Kind.CLOUD;
        if (lower.startsWith("turbine")) return Kind.TURBINE;
        return Kind.HE;
    }

    public static Kind forMissileId(String path) {
        if (path.contains("emp")) return Kind.EMP;
        if (path.contains("taint")) return Kind.TAINT;
        if (path.contains("doomsday") || path.contains("nuclear")) return Kind.NUCLEAR;
        if (path.contains("incendiary")) return Kind.INCENDIARY;
        if (path.contains("cluster") || path.contains("rain")) return Kind.CLUSTER;
        if (path.contains("buster") || path.contains("drill")) return Kind.BUSTER;
        return Kind.HE;
    }

    public static float tierStrength(int tier) {
        return switch (tier) {
            case 0 -> 4.0F;
            case 1 -> 6.0F;
            case 2 -> 8.0F;
            case 3 -> 12.0F;
            default -> 16.0F;
        };
    }

    /** Old {@code explodeStandard} sizes are a bit above the plain tier values. */
    public static float scale(float strength, float factor) {
        return Mth.clamp(strength * factor, 2.0F, 32.0F);
    }
}
