package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;

import java.util.List;

/**
 * Siren, ported from {@code MachineSiren} / {@code TileEntityMachineSiren}. The old block played the
 * cassette track in slot 0 (loop or one-shot) through {@code TESirenPacket}; the cassette item and
 * sound registry are not ported yet, so this port uses the built-in raid horn while redstone-powered
 * (documented deviation, CMD-300). The single cassette slot + track GUI stay on the backlog.
 */
public final class SirenBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_siren";

    /** Old loop tracks re-sent every tick; one tone per two seconds is enough until cassettes land. */
    private static final int PERIOD = 40;

    private boolean active;
    private int timer;

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        active = level.hasNeighborSignal(be.getBlockPos());
        if (!active) {
            timer = 0;
            return;
        }
        if (++timer < PERIOD) return;
        timer = 0;
        level.playSound(null, be.getBlockPos(), SoundEvents.RAID_HORN.get(), SoundSource.BLOCKS,
            3.0F, 1.0F);
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable(active
            ? "status.hbm1201machine.machine_siren.active"
            : "status.hbm1201machine.machine_siren.idle").getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(active ? MachineStatus.WORKING : MachineStatus.IDLE,
            Component.translatable(active
                ? "status.hbm1201machine.machine_siren.active"
                : "status.hbm1201machine.machine_siren.idle"));
    }
}
