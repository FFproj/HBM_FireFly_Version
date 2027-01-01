package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import com.fireflytech.core.common.satellite.SatelliteDetection;

/**
 * Entry point for The Blue Rinse. Unlike {@link NukeExplosionScheduler} this never queues a crater:
 * the old warhead walked a spiral over the sphere and only erased vegetation, with no fallout and
 * no mushroom cloud.
 *
 * <p>The old {@code statFacFleija} 300-block guard came from {@code MachineFieldDisturber}
 * entries, not from other nukes, so this port has no anti-stacking rule until that machine is
 * ported.</p>
 */
public final class SoliniumScheduler {

    private SoliniumScheduler() {}

    public static void schedule(ServerLevel level, BlockPos pos, int radius) {
        SoliniumBlastSavedData.get(level).add(new SoliniumBlast(pos, radius));
        SatelliteDetection.report(level, SatelliteDetection.DURATION_HIGH,
            SatelliteDetection.Intensity.HIGH, pos.getX() + 0.5D, pos.getZ() + 0.5D);
    }

    public static int pending(ServerLevel level) {
        SoliniumBlastSavedData data = SoliniumBlastSavedData.peek(level);
        return data == null ? 0 : data.size();
    }

    public static void clear(ServerLevel level) {
        SoliniumBlastSavedData data = SoliniumBlastSavedData.peek(level);
        if (data != null) data.clear();
    }

    public static void tick(ServerLevel level) {
        SoliniumBlastSavedData data = SoliniumBlastSavedData.peek(level);
        if (data != null && !data.isEmpty()) data.tick(level);
    }
}
