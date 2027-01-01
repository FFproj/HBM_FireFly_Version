package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.block.DetectorBlock;

import java.util.List;

/**
 * Power detector, ported from {@code PowerDetector} + {@code TileEntityMachineDetector}. The old
 * tile entity stored at most 5 FE, drained one per tick and set metadata 1 while {@code power > 0};
 * the block emitted redstone 15 in that state. The port keeps the same 5 FE pulse: the front of a
 * live cable keeps the buffer topped up, and the signal drops one tick at a time after it stops.
 */
public final class DetectorBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_detector";
    /** Old {@code getMaxPower()}. */
    public static final long CAPACITY = 5L;
    /** Old {@code power--} in {@code updateEntity}. */
    private static final long DRAIN = 1L;

    private boolean lit;

    @Override
    public void serverTick(MachineHost be) {
        boolean on = be.getEnergyStoredLong() > 0;
        if (on) be.extractEnergyLong(DRAIN);
        if (on == lit) return;

        lit = on;
        Level level = be.getLevel();
        BlockState state = level.getBlockState(be.getBlockPos());
        if (state.hasProperty(DetectorBlock.LIT)) {
            level.setBlock(be.getBlockPos(), state.setValue(DetectorBlock.LIT, on), Block.UPDATE_ALL);
        }
        level.updateNeighborsAt(be.getBlockPos(), state.getBlock());
    }

    @Override
    public int analogOutputSignal(MachineHost be) {
        return be.getEnergyStoredLong() > 0 ? 15 : 0;
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable(lit
            ? "status.hbm1201machine.machine_detector.on"
            : "status.hbm1201machine.machine_detector.off").getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(lit ? MachineStatus.WORKING : MachineStatus.IDLE,
            Component.translatable(lit
                ? "status.hbm1201machine.machine_detector.on"
                : "status.hbm1201machine.machine_detector.off"));
    }
}
