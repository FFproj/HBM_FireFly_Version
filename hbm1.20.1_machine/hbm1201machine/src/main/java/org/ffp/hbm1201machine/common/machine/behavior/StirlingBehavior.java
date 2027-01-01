package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Stirling engine ({@code machine_stirling} / {@code machine_stirling_steel}), ported from the old
 * {@code TileEntityStirling}:
 * <ul>
 *   <li>pulls {@code 10%} of the heat stored in the block below each tick (old {@code diffusion});</li>
 *   <li>converts it to FE at {@code 50%} efficiency (old {@code efficiency});</li>
 *   <li>normal max heat 300 TU, steel 1500 TU; every tick with more heat than the cap counts an
 *       overspeed tick, and after {@code overspeedLimit} (300) ticks the engine explodes. The old
 *       explosion does entity damage only ({@code newExplosion(..., false, false)}), so the port
 *       uses {@link net.minecraft.world.level.Level.ExplosionInteraction#NONE}.</li>
 * </ul>
 */
public final class StirlingBehavior implements MachineBehavior, StatusLineProvider,
    MachineRenderStateSource {

    public static final String MACHINE = "machine_stirling";
    public static final String MACHINE_STEEL = "machine_stirling_steel";

    private static final double DIFFUSION = 0.1D;
    private static final double EFFICIENCY = 0.5D;
    private static final int MAX_HEAT_NORMAL = 300;
    private static final int MAX_HEAT_STEEL = 1_500;
    /** Old {@code overspeedLimit} config default. */
    private static final int OVERSPEED_LIMIT = 300;
    /** Old warning sound fires after 60 ticks of overspeed; the port has no warn sound yet. */
    private static final int OVERSPEED_WARN = 60;

    private boolean active;
    private int overspeed;

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        active = false;
        int heat = pullHeat(level, be.getBlockPos().below());
        if (heat <= 0) {
            overspeed = 0;
            return;
        }

        // The old Stirling resets its heat buffer each tick and emits heat * efficiency.
        long generated = (long) (heat * EFFICIENCY);
        if (generated > 0 && be.addEnergyLong(generated) > 0) {
            be.setChanged();
        }
        active = true;

        // Old overspeed: a single tick above the block's cap counts one overspeed tick; dropping
        // back under the cap resets the counter.
        int max = maxHeat(be.definition().id());
        if (heat > max) {
            overspeed++;
            if (overspeed > OVERSPEED_LIMIT) {
                explode(be);
            }
        } else {
            overspeed = 0;
        }
    }

    /**
     * Old {@code overspeed > overspeedLimit}: remove the block and create a 5-strength explosion
     * that damages entities but leaves the terrain intact (the old code also spawned a flying
     * {@code EntityCog}; that entity is not ported yet).
     */
    private void explode(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        BlockPos pos = be.getBlockPos();
        overspeed = 0;
        active = false;
        if (be instanceof MachineBlockEntity machine) {
            machine.deformStructure(null);
        }
        level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
            5.0F, Level.ExplosionInteraction.NONE);
    }

    @Override
    public boolean renderWorking() {
        return active;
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
        return active ? 1 : 0;
    }

    private static int pullHeat(Level level, BlockPos below) {
        if (!level.isLoaded(below)) return 0;
        BlockEntity neighbour = level.getBlockEntity(below);
        if (!(neighbour instanceof IHeatSource source)) return 0;

        int available = (int) (source.getHeatStored() * DIFFUSION);
        if (available <= 0) return 0;
        source.useUpHeat(available);
        return available;
    }

    /** Old per-block heat cap ({@code maxHeat()}). */
    public static int maxHeat(String machineId) {
        return MACHINE_STEEL.equals(machineId) ? MAX_HEAT_STEEL : MAX_HEAT_NORMAL;
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(3);
        Level level = be.getLevel();
        boolean heat = level != null && level.getBlockEntity(be.getBlockPos().below()) instanceof IHeatSource;
        lines.add(heat ? "§aHeat source detected" : "§cNo heat source below");
        lines.add("§7FE: §f" + be.getEnergyStoredLong() + " / " + be.getMaxEnergyStoredLong());
        if (overspeed > 0) {
            lines.add("§cOVERSPEED " + overspeed + "/" + OVERSPEED_LIMIT);
        }
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(active ? MachineStatus.WORKING : MachineStatus.NO_ENERGY);
    }
}
