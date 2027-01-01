package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.network.chat.Component;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;

import java.util.List;

/**
 * Field disturber, ported from {@code MachineFieldDisturber}. The old block had no tile entity: it
 * re-scheduled itself every 10 ticks and registered its position in
 * {@code EntityNukeExplosionMK3.at}, i.e. it only affected the MK3 nuclear explosion. The nuclear
 * module does not implement MK3, so the port keeps the block and exposes the dependency in its status
 * line; it becomes functional when the MK3 system lands.
 */
public final class FieldDisturberBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "field_disturber";

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable("status.hbm1201machine.field_disturber.line")
            .getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(MachineStatus.IDLE,
            Component.translatable("status.hbm1201machine.field_disturber.line"));
    }
}
