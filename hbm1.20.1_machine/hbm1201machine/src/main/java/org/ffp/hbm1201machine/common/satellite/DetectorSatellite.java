package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.api.satellite.SatelliteType;
import com.fireflytech.core.common.satellite.SatelliteDetection;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Old 1.7.10 {@code SatelliteDetector} (UWB emission detector): lists the radiation bursts
 * reported by {@link SatelliteDetection} for the satellite's dimension.
 *
 * <p>Command surface (old ROR): {@code survey}, {@code count}, {@code gettype <i>},
 * {@code getposition <i>}. Indices are 1-based, like every other satellite.</p>
 *
 * <p>The 1.12.2 community edition dropped this satellite type; the port keeps it because the
 * 1.7.10 nuke path reported every MK5 detonation to it (old
 * {@code EntityNukeExplosionMK5#update}).</p>
 */
public final class DetectorSatellite extends Satellite {

    public static final ResourceLocation ID = new ResourceLocation("hbm1201machine", "detector");

    public static final String CMD_SURVEY = "survey";
    public static final String CMD_COUNT = "count";
    public static final String CMD_GETTYPE = "gettype";
    public static final String CMD_GETPOSITION = "getposition";

    public static final SatelliteType TYPE = new SatelliteType() {
        @Override
        public @NotNull ResourceLocation id() {
            return ID;
        }

        @Override
        public @NotNull Satellite create() {
            return new DetectorSatellite();
        }

        @Override
        public Item item() {
            return ModItems.SAT_DETECTOR.get();
        }
    };

    /** Old {@code cachedResults}: the bursts captured by the last {@code survey}. */
    private final List<SatelliteDetection.Burst> cached = new ArrayList<>();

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
        return EnumSet.of(SatelliteAction.HAS_MAP);
    }

    @Override
    protected void onCommandImpl(ServerLevel level, String... cmd) {
        if (cmd.length == 0) {
            return;
        }
        switch (cmd[0]) {
            case CMD_SURVEY -> survey(level);
            case CMD_COUNT -> setCommandResult(Integer.toString(cached.size()));
            case CMD_GETTYPE -> {
                SatelliteDetection.Burst burst = burstAt(cmd);
                setCommandResult(burst == null ? "" : burst.intensity().name());
            }
            case CMD_GETPOSITION -> {
                SatelliteDetection.Burst burst = burstAt(cmd);
                setCommandResult(burst == null ? "" : burst.x() + ";" + burst.z());
            }
            default -> {
                // Unknown command: leave the result alone, like the old implementation.
            }
        }
    }

    private void survey(ServerLevel level) {
        cached.clear();
        if (level != null) {
            cached.addAll(SatelliteDetection.active(level));
        }
    }

    private SatelliteDetection.Burst burstAt(String[] cmd) {
        if (cmd.length != 2) {
            return null;
        }
        Integer index = parseIndex(cmd[1], cached.size());
        return index == null ? null : cached.get(index);
    }
}
