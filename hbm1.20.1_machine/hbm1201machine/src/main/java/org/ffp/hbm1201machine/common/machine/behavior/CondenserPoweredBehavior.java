package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.client.CondenserClientEffects;

import java.util.List;

/**
 * Powered condenser, ported from {@code TileEntityCondenserPowered}: the passive conversion plus a
 * 10,000,000 FE buffer, 1,000,000 mB tanks and 10 FE per mB with the old 5% tolerance. The two fans
 * spin in opposite directions while the machine condenses; the old cloud particles are spawned
 * client-side from the synced working state.
 */
public final class CondenserPoweredBehavior extends CondenserBehavior
    implements MachineRenderStateSource {

    public static final String MACHINE = "machine_condenser_powered";
    public static final int TANK_CAPACITY = 1_000_000;
    public static final long MAX_POWER = 10_000_000L;
    public static final int POWER_PER_MB = 10;

    public CondenserPoweredBehavior() {
        super(TANK_CAPACITY, TANK_CAPACITY);
    }

    @Override
    protected boolean extraCondition(MachineHost be, int convert) {
        // Old extraCondition: power >= convert * powerConsumption * 0.95.
        return be.getEnergyStoredLong() >= convert * (double) POWER_PER_MB * 0.95D;
    }

    @Override
    protected int limitConvert(MachineHost be, int convert) {
        long affordable = be.getEnergyStoredLong() / POWER_PER_MB;
        if (affordable >= convert) return convert;
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, affordable));
    }

    @Override
    protected void postConvert(MachineHost be, int convert) {
        if (convert > 0) be.extractEnergyLong((long) convert * POWER_PER_MB);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = super.statusLines(be);
        lines.add("§bFE: §f" + be.getEnergyStoredLong() + "/" + be.getMaxEnergyStoredLong());
        if (waterTimer <= 0) {
            int potential = Math.min(inputTank().getAmount(),
                outputTank().getCapacity() - outputTank().getAmount());
            if (potential <= 0) {
                lines.add(inputTank().getAmount() <= 0 ? "§7No spent steam"
                    : "§cOutput tank full");
            } else if (be.getEnergyStoredLong() < POWER_PER_MB) {
                lines.add("§cNo FE — feed the six y+1 ports");
            }
        }
        return lines;
    }

    @Override
    public void clientTick(MachineHost be) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CondenserClientEffects.tick(be));
    }

    // --- MachineRenderStateSource: fans and particles follow the old waterTimer ---

    @Override public boolean renderWorking() { return waterTimer > 0; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }
}
