package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.network.chat.Component;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;

import java.util.List;

/**
 * The industrial generator is a memorial in current HBM: the old multiblock was retired and the
 * block only shows "In memory of all that we have lost". Kept as a registered machine so the
 * gold shell has a block entity and the look overlay (no function, no GUI).
 */
public final class MemorialBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_industrial_generator";

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable("status.hbm1201machine.memorial.line").getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(MachineStatus.IDLE,
            Component.translatable("status.hbm1201machine.memorial.line"));
    }
}
