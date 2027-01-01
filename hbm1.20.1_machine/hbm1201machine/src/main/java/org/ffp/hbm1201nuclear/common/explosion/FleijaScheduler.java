package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.common.satellite.SatelliteDetection;

/**
 * Entry point for F.L.E.I.J.A. The old {@code NukeFleija} spawned
 * {@code EntityNukeExplosionMK3.statFacFleija} plus {@code EntityCloudFleija} in the same tick;
 * this class queues the {@link FleijaBlast} sphere, whose first tick spawns the dedicated
 * {@code FleijaCloudEntity}. No generic mushroom cloud callback runs for this warhead.
 *
 * <p>Like {@link SoliniumScheduler} this bypasses {@link NukeExplosionScheduler}: no crater
 * engine, no fallout, no chunk radiation, no blast freeze.</p>
 */
public final class FleijaScheduler {

    private FleijaScheduler() {}

    public static void schedule(ServerLevel level, BlockPos pos, int radius, ExplosionSpec spec) {
        FleijaBlastSavedData.get(level).add(
            new FleijaBlast(pos, radius, spec.entityDamage()));

        SatelliteDetection.report(level, SatelliteDetection.DURATION_HIGH,
            SatelliteDetection.Intensity.HIGH, pos.getX() + 0.5D, pos.getZ() + 0.5D);
    }

    public static int pending(ServerLevel level) {
        FleijaBlastSavedData data = FleijaBlastSavedData.peek(level);
        return data == null ? 0 : data.size();
    }

    public static void clear(ServerLevel level) {
        FleijaBlastSavedData data = FleijaBlastSavedData.peek(level);
        if (data != null) data.clear();
    }

    public static void tick(ServerLevel level) {
        FleijaBlastSavedData data = FleijaBlastSavedData.peek(level);
        if (data != null && !data.isEmpty()) data.tick(level);
    }
}
