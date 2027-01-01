package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.network.chat.Component;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;

import java.util.List;

/**
 * Fraction tower spacer, ported from {@code FractionSpacer} / {@code TileEntitySpacer}. The old
 * 3×3×1 dummyable is a pure structural filler between fraction-tower segments; it has no tick and no
 * GUI. The slice manifest already provides the 21 cells, so the behaviour is status-only.
 */
public final class FractionSpacerBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "fraction_spacer";

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable("status.hbm1201machine.fraction_spacer.line")
            .getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(MachineStatus.IDLE,
            Component.translatable("status.hbm1201machine.fraction_spacer.line"));
    }
}
