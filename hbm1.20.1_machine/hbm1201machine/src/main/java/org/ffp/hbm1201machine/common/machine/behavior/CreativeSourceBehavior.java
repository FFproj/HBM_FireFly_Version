package org.ffp.hbm1201machine.common.machine.behavior;

import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.render.MachineRenderStateSource;

import java.util.List;

/**
 * Creative Stirling generator ({@code machine_stirling_creative}): keeps its FE buffer topped up
 * every tick so it can feed the grid indefinitely. The old mod's creative Stirling is a source;
 * we model it as a {@code STORAGE} buffer whose behaviour refills it (the storage is the only
 * storage role that both receives and extracts, which is what the net needs).
 *
 * <p>This is also the practical test source for P1: place a cable between it and the electric
 * heater and the heater can run at any setting.
 */
public final class CreativeSourceBehavior implements MachineBehavior, MachineRenderStateSource,
    StatusLineProvider {

    public static final String MACHINE = "machine_stirling_creative";

    @Override
    public void serverTick(MachineHost be) {
        be.receiveEnergyLong(be.getMaxEnergyStoredLong());
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of("§7FE: §f" + be.getEnergyStoredLong() + " / " + be.getMaxEnergyStoredLong());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(MachineStatus.WORKING);
    }

    @Override public boolean renderWorking() { return true; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }
    @Override public int renderSpeed() { return 1; }
}
