package org.ffp.hbm1201machine.common.machine.behavior;

import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.render.MachineRenderStateSource;

/**
 * FEnSU (flywheel energy storage unit), ported from {@code TileEntityMachineFENSU}. Reuses the
 * battery behaviour (2 item slots, redstone modes, priority) with the machine definition's
 * Long.MAX_VALUE capacity and 1e16 transfer, and exposes the flywheel state:
 *
 * <ul>
 *   <li>{@code fill} = stored / capacity (the disc controller integrates rotation from speed);</li>
 *   <li>{@code speed} = old {@code (log(power * 0.75 + 1) * 0.05)^5} deg/tick, capped at 200.</li>
 * </ul>
 */
public final class FensuBehavior extends BatteryBehavior implements MachineRenderStateSource {

    private float fill;
    private int speed;

    @Override
    public void serverTick(MachineHost be) {
        super.serverTick(be);
        long capacity = be.getMaxEnergyStoredLong();
        long stored = be.getEnergyStoredLong();
        fill = capacity <= 0 ? 0.0F : (float) ((double) stored / (double) capacity);
        double power = stored;
        double value = Math.pow(Math.log(power * 0.75D + 1.0D) * 0.05D, 5.0D);
        speed = (int) Math.max(0.0D, Math.min(200.0D, Math.round(value)));
    }

    @Override
    public boolean renderWorking() {
        return fill > 0.0F;
    }

    @Override
    public int renderProgress() {
        return 0;
    }

    @Override
    public int renderDuration() {
        return 0;
    }

    @Override
    public int renderSpeed() {
        return speed;
    }

    @Override
    public float renderFill() {
        return fill;
    }
}
