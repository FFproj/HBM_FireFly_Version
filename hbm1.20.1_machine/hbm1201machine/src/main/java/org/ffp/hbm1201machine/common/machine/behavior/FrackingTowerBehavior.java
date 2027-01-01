package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import org.ffp.hbm1201resource.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Fracking tower, ported from {@code TileEntityMachineFrackingTower}:
 * <ul>
 *   <li>5,000,000 FE buffer, 5,000 FE/t, 20-tick delay, drills down to <b>Y=0</b>;</li>
 *   <li>three 64,000 mB tanks: oil and gas are outputs, fracksol is a fluid input;</li>
 *   <li>each {@code ore_oil} deposit gives 1,000 oil + 100–500 gas (2% drain); bedrock deposits
 *       give 100 oil + 10–50 gas and are never drained;</li>
 *   <li>every suck consumes 10 mB fracksol; without it the machine reports indicator 3.</li>
 * </ul>
 */
public final class FrackingTowerBehavior extends OilDrillBehavior {

    public static final String MACHINE = "machine_fracking_tower";

    public static final int POWER_REQ = 5_000;
    public static final int DELAY = 20;
    public static final int OIL_PER_DEPOSIT = 1_000;
    public static final int GAS_PER_DEPOSIT_MIN = 100;
    public static final int GAS_PER_DEPOSIT_MAX = 500;
    public static final double DRAIN_CHANCE = 0.02D;
    public static final int OIL_PER_BEDROCK_DEPOSIT = 100;
    public static final int GAS_PER_BEDROCK_MIN = 10;
    public static final int GAS_PER_BEDROCK_MAX = 50;
    public static final int SOLUTION_REQUIRED = 10;

    private final HbmFluidTank fracksol = new HbmFluidTank(
        ResourceFluids.byId("fracksol"), TANK_CAPACITY, 1, HbmFluidTank.Mode.INPUT);

    public HbmFluidTank fracksolTank() {
        return fracksol;
    }

    @Override
    protected int powerReq() {
        return POWER_REQ;
    }

    @Override
    protected int delay() {
        return DELAY;
    }

    @Override
    protected int drillFloorY(Level level) {
        return level.getMinBuildHeight();
    }

    @Override
    protected List<HbmFluidTank> fluidTanks() {
        return List.of(oil, gas, fracksol);
    }

    @Override
    public List<Fluid> fluidTypes() {
        return List.of(ResourceFluids.byId("oil"), ResourceFluids.byId("gas"),
            ResourceFluids.byId("fracksol"));
    }

    @Override
    protected boolean canPump() {
        if (fracksol.getAmount() < SOLUTION_REQUIRED) {
            indicator = 3;
            return false;
        }
        return super.canPump();
    }

    @Override
    protected void suck(Level level, BlockPos deposit) {
        BlockState state = level.getBlockState(deposit);
        int oilAmount = 0;
        int gasAmount = 0;
        if (state.is(ModBlocks.ORES.get("ore_oil").get())) {
            oilAmount = OIL_PER_DEPOSIT;
            gasAmount = GAS_PER_DEPOSIT_MIN
                + level.random.nextInt(GAS_PER_DEPOSIT_MAX - GAS_PER_DEPOSIT_MIN + 1);
            if (level.random.nextDouble() < DRAIN_CHANCE) {
                level.setBlockAndUpdate(deposit,
                    ModBlocks.ORES.get("ore_oil_empty").get().defaultBlockState());
            }
        } else if (state.is(ModBlocks.ORES.get("ore_bedrock_oil").get())) {
            oilAmount = OIL_PER_BEDROCK_DEPOSIT;
            gasAmount = GAS_PER_BEDROCK_MIN
                + level.random.nextInt(GAS_PER_BEDROCK_MAX - GAS_PER_BEDROCK_MIN + 1);
        }
        oil.addInternal(oilAmount);
        gas.addInternal(gasAmount);
        // The fracksol tank is INPUT-mode, so drainInternal() refuses by design; consume by amount.
        fracksol.setAmount(fracksol.getAmount() - SOLUTION_REQUIRED);
        dirty = true;
    }

    // --- fluid ports (fill fracksol, drain oil/gas) -------------------------------------------

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.BOTH;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        fracksol.writeTo(tag, "fracksol");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        super.load(tag, be);
        fracksol.readFrom(tag, "fracksol");
    }
}
