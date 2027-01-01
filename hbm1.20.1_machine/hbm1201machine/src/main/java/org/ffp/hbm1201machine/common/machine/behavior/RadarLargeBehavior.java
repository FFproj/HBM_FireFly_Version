package org.ffp.hbm1201machine.common.machine.behavior;

/**
 * Large radar, ported from {@code TileEntityMachineRadarLarge}: identical to the small radar except
 * for the 3000-block range (old {@code radarLargeRange}).
 */
public final class RadarLargeBehavior extends RadarBehavior {

    public static final String MACHINE = "machine_radar_large";

    @Override
    public int range() {
        return 3_000;
    }
}
