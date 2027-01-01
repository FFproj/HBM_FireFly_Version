package org.ffp.hbm1201machine.common.satellite;

import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.api.satellite.SatelliteRegistry;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.ffp.hbm1201machine.common.init.ModItems;

import java.util.List;

/**
 * The nine 1.0.27 satellite types, registered in the old order (0..8): mapper, scanner, radar,
 * laser, resonator, relay (foeq), miner, lunar miner, horizons (gerald). The port appends the
 * 1.7.10 UWB emission detector, which the community edition dropped.
 */
public final class SatelliteTypes {

    public static final SatelliteType MAPPER = new SimpleSatelliteType("mapper",
        ModItems.SAT_MAPPER::get, SatelliteInterface.PANEL, SatelliteAction.HAS_MAP);
    public static final SatelliteType SCANNER = new SimpleSatelliteType("scanner",
        ModItems.SAT_SCANNER::get, SatelliteInterface.PANEL, SatelliteAction.HAS_ORES);
    public static final SatelliteType RADAR = RadarSatellite.TYPE;
    public static final SatelliteType RELAY = new SimpleSatelliteType("relay",
        ModItems.SAT_FOEQ::get, SatelliteInterface.NONE);
    /** Science probe: queues raw flight data every 15 minutes for the drive enclosure. */
    public static final SatelliteType SCIENCE =
        new ScienceSatelliteType("science", ModItems.SAT_SCIENCE::get);

    public static final List<SatelliteType> ALL = List.of(
        MAPPER,
        SCANNER,
        RADAR,
        LaserSatellite.TYPE,
        ResonatorSatellite.TYPE,
        RELAY,
        MinerSatelliteType.INSTANCE,
        LunarMinerSatellite.TYPE,
        HorizonsSatellite.TYPE,
        // Port extra: the 1.7.10 UWB emission detector, kept for the nuclear aftermath.
        DetectorSatellite.TYPE,
        // 1.7.10 science probe (drive-data producer).
        SCIENCE
    );

    private SatelliteTypes() {
    }

    public static void registerAll() {
        for (SatelliteType type : ALL) {
            SatelliteRegistry.register(type);
        }
    }
}
