package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.api.satellite.SatelliteRegistry;
import com.fireflytech.core.api.satellite.SatelliteType;
import com.fireflytech.core.common.satellite.SatelliteSavedData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** S4 acceptance checks for the satellite types (nine CE types + the port's detector). */
public final class SatelliteTypesSelfTest {

    private SatelliteTypesSelfTest() {
    }

    public static List<String> run() {
        List<String> out = new ArrayList<>();
        SatelliteSavedData data = new SatelliteSavedData();
        int index = 0;
        Set<ResourceLocation> ids = new HashSet<>();
        for (SatelliteType type : SatelliteTypes.ALL) {
            boolean registered = SatelliteRegistry.get(type.id()) == type;
            check(out, "registered." + type.id().getPath(), registered, type.id());
            Satellite created = type.create();
            check(out, "create." + type.id().getPath(),
                created != null && created.type().id().equals(type.id()), created);
            check(out, "item." + type.id().getPath(), type.item() != null, type.item());
            if (created != null) {
                if (type.id().equals(RadarSatellite.ID)) {
                    created.setTarget(123, -456);
                }
                data.put(100 + index, created);
            }
            ids.add(type.id());
            index++;
        }

        CompoundTag tag = data.save(new CompoundTag());
        SatelliteSavedData loaded = SatelliteSavedData.load(tag);
        check(out, "nbt.count", loaded.size() == SatelliteTypes.ALL.size(), loaded.size());
        boolean idsMatch = true;
        for (Satellite satellite : loaded.satellites().values()) {
            if (!ids.contains(satellite.type().id())) {
                idsMatch = false;
            }
        }
        check(out, "nbt.types", idsMatch, loaded.satellites().keySet());

        Satellite loadedRadar = null;
        for (Satellite satellite : loaded.satellites().values()) {
            if (satellite.type().id().equals(RadarSatellite.ID)) {
                loadedRadar = satellite;
            }
        }
        check(out, "nbt.target", loadedRadar != null
            && loadedRadar.targetX() == 123 && loadedRadar.targetZ() == -456,
            loadedRadar == null ? "missing" : loadedRadar.targetX() + "," + loadedRadar.targetZ());

        Satellite radar = SatelliteTypes.RADAR.create();
        radar.onCommand(null, "settarget", "12", "34");
        check(out, "cmd.settarget", radar.targetX() == 12 && radar.targetZ() == 34,
            radar.targetX() + "," + radar.targetZ());
        radar.onCommand(null, "gettarget");
        check(out, "cmd.gettarget", "12;34".equals(radar.commandResult()),
            radar.commandResult());
        radar.onCommand(null, "gettargetx");
        check(out, "cmd.gettargetx", "12".equals(radar.commandResult()), radar.commandResult());
        radar.onCommand(null, "gettargetz");
        check(out, "cmd.gettargetz", "34".equals(radar.commandResult()), radar.commandResult());
        radar.onCommand(null, "settarget", "7", "64", "9");
        check(out, "cmd.settarget_xyz", radar.targetX() == 7 && radar.targetZ() == 9,
            radar.targetX() + "," + radar.targetZ());
        radar.onCommand(null, "survey");
        radar.onCommand(null, "count");
        check(out, "cmd.radar_count", "0".equals(radar.commandResult()), radar.commandResult());
        radar.onCommand(null, "getposition", "1");
        check(out, "cmd.radar_index", "".equals(radar.commandResult()), radar.commandResult());

        check(out, "flags.mapper", flags(SatelliteTypes.MAPPER, SatelliteInterface.PANEL,
            SatelliteAction.HAS_MAP), "");
        check(out, "flags.scanner", flags(SatelliteTypes.SCANNER, SatelliteInterface.PANEL,
            SatelliteAction.HAS_ORES), "");
        check(out, "flags.radar", flags(SatelliteTypes.RADAR, SatelliteInterface.PANEL,
            SatelliteAction.HAS_MAP, SatelliteAction.HAS_RADAR), "");
        check(out, "flags.laser", flags(LaserSatellite.TYPE, SatelliteInterface.PANEL,
            SatelliteAction.HAS_MAP, SatelliteAction.SHOW_COORDS, SatelliteAction.CAN_CLICK), "");
        check(out, "flags.resonator", flags(ResonatorSatellite.TYPE, SatelliteInterface.COORD), "");
        check(out, "flags.relay", flags(SatelliteTypes.RELAY, SatelliteInterface.NONE), "");
        check(out, "flags.miner", flags(MinerSatelliteType.INSTANCE, SatelliteInterface.NONE), "");
        check(out, "flags.lunar", flags(LunarMinerSatellite.TYPE, SatelliteInterface.NONE), "");
        check(out, "flags.horizons", flags(HorizonsSatellite.TYPE, SatelliteInterface.COORD), "");
        return out;
    }

    public static boolean allPassed(List<String> results) {
        for (String line : results) {
            if (line.startsWith("FAIL")) {
                return false;
            }
        }
        return true;
    }

    private static boolean flags(SatelliteType type, SatelliteInterface iface,
                                 SatelliteAction... actions) {
        Satellite satellite = type.create();
        if (satellite.interfaceType() != iface) {
            return false;
        }
        for (SatelliteAction action : actions) {
            if (!satellite.actions().contains(action)) {
                return false;
            }
        }
        return true;
    }

    private static void check(List<String> out, String name, boolean ok, Object detail) {
        if (ok) {
            out.add("PASS " + name);
        } else {
            out.add("FAIL " + name + " = " + detail);
        }
    }
}
