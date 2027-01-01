package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.radiation.RadiationSavedData;

/**
 * Initial chunk-radiation field deposited at detonation, before the crater is carved.
 *
 * <p>The old MK5 spawned its fallout rain only after the crater was complete. That was invisible
 * because a 1.7.10 crater finished almost instantly; the port's Balefire column engine spreads a
 * full Tsar over minutes, so waiting for {@code finish()} left the whole area without fog,
 * dose or world destruction until the crater was done. This pass writes the field over the blast
 * radius (the area already covered by the blast's chunk tickets) at {@code start()}; the fallout
 * rain later fills only the outer ring {@code R..1.25R}.</p>
 *
 * <p>The deposit is a {@link RadiationSavedData#set} of the strongest value, not an {@code add},
 * so a reload or a second call cannot double the centre.</p>
 */
public final class FalloutField {

    private FalloutField() {}

    /**
     * Writes the initial field and returns the covered chunk radius ({@code 0} = nothing
     * deposited). The radius is stored by the blast so the fallout rain can skip that inner
     * square.
     */
    public static int depositInitial(ServerLevel level, BlockPos center, ExplosionSpec spec,
                                     boolean balefire) {
        if (!Config.explosionChunkFallout) return 0;
        float strength = ScheduledNukeExplosion.falloutRadiation(spec, balefire);
        if (strength <= 0.0F) return 0;

        int radius = (int) spec.radius();
        if (radius <= 0) return 0;
        // Only the blast's own ticket area: a full Tsar's 1.25R ring is ~5000 chunks, and loading
        // it at detonation would cost more than the field is worth. The rain covers the ring.
        int chunkRadius = Math.max(1, (radius + 15) >> 4);
        ChunkPos centerChunk = new ChunkPos(center);
        RadiationSavedData data = RadiationSavedData.get(level);

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int manhattan = Math.abs(dx) + Math.abs(dz);
                if (manhattan > chunkRadius + 1) continue;
                double falloff = 1.0D - (double) manhattan / (chunkRadius + 2.0D);
                double amount = strength * falloff;
                if (amount <= 0.0D) continue;
                ChunkPos chunk = new ChunkPos(centerChunk.x + dx, centerChunk.z + dz);
                // Keep an existing, stronger field (e.g. a previous blast) instead of lowering it.
                data.set(chunk, Math.max(data.doseAtChunk(chunk), amount));
            }
        }
        return chunkRadius;
    }
}
