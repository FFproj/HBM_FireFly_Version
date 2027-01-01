package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201resource.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Pumpjack, ported from {@code TileEntityMachinePumpjack}:
 * <ul>
 *   <li>250,000 FE buffer, 200 FE/t, 25-tick drill delay;</li>
 *   <li>each oil deposit gives 750 mB oil and 50–250 mB gas; 2.5% chance to drain an
 *       {@code ore_oil} block into {@code ore_oil_empty} (bedrock deposits are never drained);</li>
 *   <li>render state drives the rotor/head/carriage animation; speed follows the old
 *       {@code 5 + 2*speedLevel + (overdrive-1)*10} degrees per tick.</li>
 * </ul>
 */
public final class PumpjackBehavior extends OilDrillBehavior implements MachineRenderStateSource {

    public static final String MACHINE = "machine_pumpjack";

    public static final int POWER_REQ = 200;
    public static final int DELAY = 25;
    public static final int OIL_PER_DEPOSIT = 750;
    public static final int GAS_PER_DEPOSIT_MIN = 50;
    public static final int GAS_PER_DEPOSIT_MAX = 250;
    public static final double DRAIN_CHANCE = 0.025D;

    @Override
    protected int powerReq() {
        return POWER_REQ;
    }

    @Override
    protected int delay() {
        return DELAY;
    }

    @Override
    protected void suck(Level level, BlockPos deposit) {
        oil.addInternal(OIL_PER_DEPOSIT);
        int gasAmount = GAS_PER_DEPOSIT_MIN
            + level.random.nextInt(GAS_PER_DEPOSIT_MAX - GAS_PER_DEPOSIT_MIN + 1);
        gas.addInternal(gasAmount);

        BlockState state = level.getBlockState(deposit);
        if (state.is(ModBlocks.ORES.get("ore_oil").get())
            && level.random.nextDouble() < DRAIN_CHANCE) {
            level.setBlockAndUpdate(deposit,
                ModBlocks.ORES.get("ore_oil_empty").get().defaultBlockState());
        }
        dirty = true;
    }

    // --- render state (rotor/head/carriage) ---------------------------------------------------

    @Override
    public boolean renderWorking() {
        return indicator == 0;
    }

    @Override
    public int renderProgress() {
        return 0;
    }

    @Override
    public int renderDuration() {
        return 1;
    }

    /** Old serialized spin speed in degrees per tick. */
    @Override
    public int renderSpeed() {
        return indicator == 0 ? 5 + 2 * speedLevel + (overdriveLevel - 1) * 10 : 0;
    }

    // --- fluid ports (explicit overrides so the audit sees this concrete behaviour) ----------

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return super.fluidPortRole(be, offset, side);
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }
}
