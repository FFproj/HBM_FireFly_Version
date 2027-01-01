package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.fireflytech.core.api.explosion.ExplosionAftermath;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.api.explosion.IFalloutReceiver;
import com.fireflytech.core.api.explosion.IExplosionCallback;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.radiation.RadiationSavedData;

/**
 * The core's default {@link ExplosionEngine.Engine}: one detonation pass built from an
 * {@link ExplosionSpec}.
 *
 * <p>{@link #detonateScheduled} always routes {@code NUKE}/{@code BALEFIRE} specs through the
 * paced {@code ScheduledNukeExplosion}, whose crater is the old {@code ExplosionBalefire}
 * column/ring engine (the user's ring scheme); {@link #detonate} remains the instant path for
 * non-nuclear blasts (TNT/standard explosions) and small scripted mini-nukes.</p>
 *
 * <p>Order of operations for the instant path (matching the old {@code ExplosionNT} family
 * closely enough for now):</p>
 * <ol>
 *   <li>crater + shockwave — vanilla explosion with the spec radius, so block destruction,
 *       entity knockback and fire all follow vanilla rules;</li>
 *   <li>extra direct damage for nuclear types, scaled by distance;</li>
 *   <li>fallout — contamination deposited over the blast sphere, unless the block at a position
 *       takes it through {@link IFalloutReceiver};</li>
 *   <li>sound, then the registered {@link IExplosionCallback}s (clouds, dust, screenshake).</li>
 * </ol>
 */
public final class DefaultExplosionEngine implements ExplosionEngine.Engine {

    /** Extra damage per {@code entityDamage} unit at the centre of the blast. */
    private static final double DAMAGE_PER_UNIT = 20.0D;

    private DefaultExplosionEngine() {}

    public static void install() {
        ExplosionEngine.install(new DefaultExplosionEngine());
    }

    @Override
    public void detonateScheduled(Level level, BlockPos pos, ExplosionSpec spec) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) return;
        // Every nuclear blast must carve the Balefire column/ring crater, even when it is small
        // enough for the instant path. The threshold only paces non-nuclear (standard/TNT) blasts.
        boolean nuclear = spec.type() == ExplosionType.NUKE
            || spec.type() == ExplosionType.BALEFIRE;
        int threshold = Config.explosionScheduledRadiusThreshold;
        // An explicit shape means the caller wants the paced job, however small.
        if (spec.shape() == null && !nuclear
            && (threshold <= 0 || spec.radius() < threshold)) {
            detonate(level, pos, spec);
            return;
        }
        NukeExplosionScheduler.schedule(serverLevel, pos, spec);
    }

    @Override
    public void detonate(Level level, BlockPos pos, ExplosionSpec spec) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) return;
        ExplosionSpec prepared = ExplosionEngine.prepare(serverLevel, pos, spec);
        if (prepared == null) return;
        spec = prepared;

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;

        if (spec.crater() && spec.radius() > 0.0F) {
            level.explode(null, x, y, z, spec.radius(), spec.fire(), Level.ExplosionInteraction.TNT);
        }

        applyExtraDamage(serverLevel, spec, x, y, z);

        if (spec.radiation() > 0.0F) {
            // Old MK5 did not write chunk radiation (only ExplosionNukeSmall did); the config
            // can re-enable it for worlds that want a lingering field.
            if ((Config.explosionChunkFallout && spec.falloutField())
                || spec.type() != ExplosionType.NUKE) {
                depositFallout(serverLevel, pos, spec);
            }
            if (spec.falloutRain()) {
                for (ExplosionAftermath aftermath : ExplosionEngine.aftermaths()) {
                    aftermath.onInstantBlast(serverLevel, pos, spec);
                }
            }
        }

        if (spec.sound() != null) {
            level.playSound(null, x, y, z, SoundEvent.createVariableRangeEvent(spec.sound()),
                SoundSource.BLOCKS, 4.0F, 1.0F);
        }

        for (IExplosionCallback callback : ExplosionEngine.callbacks()) {
            callback.afterExplosion(serverLevel, x, y, z, spec);
        }
        // Old small nukes (grenades/landmines) reported a low-intensity burst; full nukes are
        // reported by ScheduledNukeExplosion.start.
        if (spec.type() == ExplosionType.MINI_NUKE) {
            com.fireflytech.core.common.satellite.SatelliteDetection.report(serverLevel,
                com.fireflytech.core.common.satellite.SatelliteDetection.DURATION_LOW,
                com.fireflytech.core.common.satellite.SatelliteDetection.Intensity.LOW, x, z);
        }
        ExplosionEngine.notifyFinished(serverLevel, pos, spec, 0);
    }

    private static void applyExtraDamage(ServerLevel level, ExplosionSpec spec,
                                         double x, double y, double z) {
        double multiplier = spec.entityDamage();
        double radius = spec.radius();
        if (multiplier <= 0.0D || radius <= 0.0D) return;

        AABB box = new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
            double distance = Math.sqrt(entity.distanceToSqr(x, y, z));
            if (distance > radius) continue;
            // Old ExplosionNukeGeneric.dealDamage: linear falloff, not squared.
            double falloff = (radius - distance) / radius;
            float damage = (float) (multiplier * DAMAGE_PER_UNIT * falloff);
            if (damage > 0.0F) {
                entity.invulnerableTime = 0;
                entity.hurt(level.damageSources().magic(), damage);
            }
        }
    }

    /**
     * Old fallout deposition, adapted to the chunk-based field: contamination is added once per
     * chunk in a diamond around the blast ({@code |dx|+|dz| <= r+1}), falling off with chunk
     * distance. The old {@code ExplosionNukeSmall} used the same shape with
     * {@code 50 / (|i|+|j|+1)} over a ±2-chunk grid.
     */
    static void depositFallout(ServerLevel level, BlockPos center, ExplosionSpec spec) {
        RadiationSavedData data = RadiationSavedData.get(level);
        int chunkRadius = Math.max(1, (int) Math.round(spec.radius() / 16.0D));
        ChunkPos centerChunk = new ChunkPos(center);
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int manhattan = Math.abs(dx) + Math.abs(dz);
                if (manhattan > chunkRadius + 1) continue;
                double falloff = 1.0D - (double) manhattan / (chunkRadius + 2.0D);
                double amount = spec.radiation() * falloff;
                if (amount <= 0.0D) continue;

                ChunkPos chunk = new ChunkPos(centerChunk.x + dx, centerChunk.z + dz);
                BlockPos target = new BlockPos(chunk.getMinBlockX() + 8, center.getY(),
                    chunk.getMinBlockZ() + 8);
                // Old incrementRad() only worked on existing chunks (setRadiation's blockExists
                // check). The field map now drops unloaded chunks after the save, so depositing
                // into an unloaded chunk would vanish on the next pass — and getBlockState would
                // force-load it. Skip unloaded chunks instead.
                if (!level.isLoaded(target)) continue;
                BlockState state = level.getBlockState(target);
                if (state.getBlock() instanceof IFalloutReceiver receiver) {
                    receiver.receiveFallout(level, target, state, spec, amount);
                } else {
                    data.add(target, amount);
                }
            }
        }
    }
}
