package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.network.chat.Component;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;

import java.util.List;

/**
 * Transformer shell, ported from {@code MachineTransformer}. The old block has no tile entity and is
 * purely decorative (the actual HE↔RF converters are separate machines), so it only carries a block
 * entity for the look-overlay line.
 */
public final class TransformerBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_transformer";

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable("status.hbm1201machine.machine_transformer.line")
            .getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(MachineStatus.IDLE,
            Component.translatable("status.hbm1201machine.machine_transformer.line"));
    }
}
