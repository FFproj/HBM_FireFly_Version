package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import com.fireflytech.core.api.radar.RadarService;
import com.fireflytech.core.api.radar.RadarTarget;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Old {@code SatelliteRadar} (LEO_RADAR): instead of scanning itself it iterates the shared radar
 * entity list (old {@code TileEntityMachineRadarNT.matchingEntities}, now
 * {@link RadarService#detectableTargets}) and filters it by the satellite's target column and
 * {@link #MAX_SCAN_RANGE}. The list is maintained by the server tick, so no ground radar is needed.
 *
 * <p>Command surface (old ROR): {@code survey}, {@code filter <text>}, {@code count},
 * {@code gettargetid <i>}, {@code getposition <i>}, {@code getname <i>}. Indices are 1-based.
 * The old {@code getname} returned the entity class simple name; the port returns the radar name
 * already carried by {@link RadarTarget} (player name for players).
 */
public final class RadarSatellite extends Satellite {

    public static final ResourceLocation ID = new ResourceLocation("hbm1201machine", "radar");

    /** Old {@code MAX_SCAN_RANGE}. */
    public static final int MAX_SCAN_RANGE = 1_000;

    public static final String CMD_SURVEY = "survey";
    public static final String CMD_FILTER = "filter";
    public static final String CMD_COUNT = "count";
    public static final String CMD_GETTARGETID = "gettargetid";
    public static final String CMD_GETPOSITION = "getposition";
    public static final String CMD_GETNAME = "getname";

    public static final SatelliteType TYPE = new SatelliteType() {
        @Override
        public @NotNull ResourceLocation id() {
            return ID;
        }

        @Override
        public @NotNull Satellite create() {
            return new RadarSatellite();
        }

        @Override
        public Item item() {
            return ModItems.SAT_RADAR.get();
        }
    };

    /** Survey results before filtering (old {@code cachedRadarResults}), transient. */
    private final List<RadarTarget> cached = new ArrayList<>();
    /** Survey results after the last {@code filter} (old {@code filteredRadarResults}). */
    private final List<RadarTarget> filtered = new ArrayList<>();

    @Override
    public SatelliteType type() {
        return TYPE;
    }

    @Override
    public SatelliteInterface interfaceType() {
        return SatelliteInterface.PANEL;
    }

    @Override
    public Set<SatelliteAction> actions() {
        return EnumSet.of(SatelliteAction.HAS_MAP, SatelliteAction.HAS_RADAR);
    }

    @Override
    protected void onCommandImpl(ServerLevel level, String... cmd) {
        if (cmd.length == 0) {
            return;
        }
        switch (cmd[0]) {
            case CMD_SURVEY -> survey(level);
            case CMD_FILTER -> {
                if (cmd.length == 2) {
                    filter(cmd[1]);
                }
            }
            case CMD_COUNT -> setCommandResult(Integer.toString(filtered.size()));
            case CMD_GETTARGETID -> {
                RadarTarget target = targetAt(cmd, filtered);
                setCommandResult(target == null ? "" : Integer.toString(target.entityId()));
            }
            case CMD_GETPOSITION -> {
                RadarTarget target = targetAt(cmd, filtered);
                setCommandResult(target == null ? ""
                    : target.x() + ";" + target.y() + ";" + target.z());
            }
            case CMD_GETNAME -> {
                RadarTarget target = targetAt(cmd, filtered);
                setCommandResult(target == null ? ""
                    : target.name().toLowerCase(Locale.ROOT));
            }
            default -> {
                // Unknown command: leave the result alone, like the old implementation.
            }
        }
    }

    private void survey(ServerLevel level) {
        cached.clear();
        if (level != null) {
            long maxDistanceSq = (long) MAX_SCAN_RANGE * MAX_SCAN_RANGE;
            int targetX = targetX();
            int targetZ = targetZ();
            for (RadarTarget target : RadarService.detectableTargets(level)) {
                double dX = target.x() - targetX;
                double dZ = target.z() - targetZ;
                if (dX * dX + dZ * dZ <= maxDistanceSq) {
                    cached.add(target);
                }
            }
        }
        filtered.clear();
        filtered.addAll(cached);
    }

    private void filter(String text) {
        filtered.clear();
        String needle = text.toLowerCase(Locale.ROOT);
        for (RadarTarget target : cached) {
            if (target.name().toLowerCase(Locale.ROOT).contains(needle)) {
                filtered.add(target);
            }
        }
    }

    private static RadarTarget targetAt(String[] cmd, List<RadarTarget> list) {
        if (cmd.length != 2) {
            return null;
        }
        Integer index = parseIndex(cmd[1], list.size());
        return index == null ? null : list.get(index);
    }
}
