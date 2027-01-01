package org.ffp.hbmaddontemplate;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.radar.RadarScanParams;
import com.fireflytech.core.api.radar.RadarService;
import com.fireflytech.core.api.radar.RadarTarget;

import java.util.List;

/**
 * Demo addon radar (CMD-303): uses only the core {@link RadarService}, so it behaves exactly like a
 * first-party radar without depending on {@code hbm1201machine}. It scans every second, reports the
 * target count/name in its look-overlay line, and outputs redstone 15 while targets exist (the
 * block-level forwarding lives in core {@code AbstractMachineBlock}).
 */
public final class DemoRadarBehavior implements MachineBehavior, StatusLineProvider {

    private static final int RANGE = 32;
    private static final int SCAN_INTERVAL = 20;

    private int targets;
    private String first = "";
    private int lastSignal;

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level.getGameTime() % SCAN_INTERVAL != 0) return;
        List<RadarTarget> found = RadarService.scan(level, be.getBlockPos(), RANGE, 0,
            RadarScanParams.DEFAULT);
        targets = found.size();
        first = found.isEmpty() ? "" : found.get(0).name();

        int signal = targets > 0 ? 15 : 0;
        if (signal != lastSignal) {
            lastSignal = signal;
            level.updateNeighborsAt(be.getBlockPos(),
                level.getBlockState(be.getBlockPos()).getBlock());
        }
    }

    @Override
    public int analogOutputSignal(MachineHost be) {
        return targets > 0 ? 15 : 0;
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(line());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(targets > 0 ? MachineStatus.WORKING : MachineStatus.IDLE,
            Component.literal(line()));
    }

    private String line() {
        return "targets=" + targets + (first.isEmpty() ? "" : " first=" + first);
    }
}
