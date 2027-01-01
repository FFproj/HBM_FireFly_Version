package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.machine.MachineHost;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201resource.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Oil derrick, ported from {@code TileEntityMachineOilWell}:
 * <ul>
 *   <li>100,000 FE buffer, 100 FE/t, 50-tick drill delay;</li>
 *   <li>each deposit gives 500 mB oil and 100–500 mB gas; 5% chance to drain {@code ore_oil}
 *       into {@code ore_oil_empty} (bedrock deposits are never drained).</li>
 * </ul>
 *
 * <p>Shares {@link OilDrillBehavior} and the 176x166 {@code OilWellMenu}/{@code OilWellScreen}
 * with the pumpjack. Static 3x3x10 sliced derrick, no animation.
 */
public final class OilWellBehavior extends OilDrillBehavior {

    public static final String MACHINE = "machine_well";

    public static final int POWER_REQ = 100;
    public static final int DELAY = 50;
    public static final int OIL_PER_DEPOSIT = 500;
    public static final int GAS_PER_DEPOSIT_MIN = 100;
    public static final int GAS_PER_DEPOSIT_MAX = 500;
    public static final double DRAIN_CHANCE = 0.05D;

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
