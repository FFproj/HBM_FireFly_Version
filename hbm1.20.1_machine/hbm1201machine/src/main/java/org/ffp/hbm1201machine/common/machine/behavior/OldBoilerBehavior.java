package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.network.chat.Component;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;

import java.util.List;

/**
 * Old village boiler ({@code machine_boiler_off}): a decorative block with no tile entity logic in
 * the old mod. Registered as a behaviour so the block has a block entity and a look-overlay line.
 */
public final class OldBoilerBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "old_boiler";

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable("status.hbm1201machine.old_boiler.line").getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(MachineStatus.IDLE,
            Component.translatable("status.hbm1201machine.old_boiler.line"));
    }
}
