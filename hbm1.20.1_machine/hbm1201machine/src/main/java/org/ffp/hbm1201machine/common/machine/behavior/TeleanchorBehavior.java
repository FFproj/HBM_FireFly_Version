package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.network.chat.Component;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;

import java.util.List;

/**
 * Teleport anchor, ported from {@code MachineTeleanchor}. The old block is a plain marker
 * ({@code BlockBase}, no tile entity) that the teleporter scans for; it becomes functional with the
 * teleporter batch. The block entity only exists for the look-overlay line.
 */
public final class TeleanchorBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "teleanchor";

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable("status.hbm1201machine.teleanchor.line")
            .getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(MachineStatus.IDLE,
            Component.translatable("status.hbm1201machine.teleanchor.line"));
    }
}
