package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.fireflytech.core.api.fluid.FluidPortRole;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Industrial turbine, first-pass port of {@code TileEntityMachineIndustrialTurbine}: 750,000 mB
 * steam / 3,000,000 mB spent, 50,000,000 FE buffer. Steam conversion follows the large turbine
 * (100 mB -> 1 mB + 200 FE, 20% cap); the old multi-stage flywheel spin/energy curve is simplified.
 */
public final class IndustrialTurbineBehavior implements MachineBehavior, MachineRenderStateSource,
    StatusLineProvider {

    public static final String MACHINE = "machine_industrial_turbine";
    public static final int INPUT_CAPACITY = 750_000;
    public static final int OUTPUT_CAPACITY = 3_000_000;
    public static final int TANK_TIER = 3;
    public static final long MAX_POWER = 50_000_000L;
    public static final int STEAM_PER_OP = 100;
    public static final int SPENT_PER_OP = 1;
    public static final int FE_PER_OP = 200;

    private final HbmFluidTank steam = new HbmFluidTank(fluid("steam"), INPUT_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank spent = new HbmFluidTank(fluid("spentsteam"), OUTPUT_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private boolean running;
    private boolean dirty;
    private int lastOps;

    public HbmFluidTank steamTank() { return steam; }
    public HbmFluidTank spentTank() { return spent; }
    public int lastOps() { return lastOps; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        int inputOps = steam.getAmount() / STEAM_PER_OP;
        int outputOps = (spent.getCapacity() - spent.getAmount()) / SPENT_PER_OP;
        int cap = (int) Math.ceil(steam.getAmount() / (double) STEAM_PER_OP / 5.0D);
        int ops = Math.min(inputOps, Math.min(outputOps, cap));
        lastOps = Math.max(0, ops);
        running = ops > 0;
        if (ops > 0) {
            steam.setAmount(steam.getAmount() - ops * STEAM_PER_OP);
            spent.addInternal(ops * SPENT_PER_OP);
            be.addEnergyLong((long) ops * FE_PER_OP);
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override @Nullable public Fluid fluidType() { return steam.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return List.of(steam.getFluid(), spent.getFluid()); }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(steam, spent);
    }

    /**
     * Explicit port role (分析/215 S4): the old machines expose every tank on every port, so the
     * role follows the tank set — input-only tanks, output-only tanks, or a plain transceiver.
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset,
                                       @org.jetbrains.annotations.Nullable Direction side) {
        return PortFluids.roleOf(fluidTanks());
    }

    /** Only the machine's own fluids join each port's graph (分析/215 S4). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(4);
        lines.add("§a→ §fSteam: " + tankLine(steam));
        lines.add("§c← §fSpent Steam: " + tankLine(spent));
        lines.add("§bOutput: §f" + (lastOps * FE_PER_OP) + " FE/t");
        lines.add("§7State: " + (running ? "§aRunning" : "§8Idle"));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        if (running) return MachineStatusLine.of(MachineStatus.WORKING);
        return MachineStatusLine.of(steam.getAmount() < STEAM_PER_OP
            ? MachineStatus.NO_FLUID : MachineStatus.IDLE);
    }

    private static String tankLine(HbmFluidTank tank) {
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty"
            : new FluidStack(fluid, 1).getDisplayName().getString();
        return name + " " + tank.getAmount() + "/" + tank.getCapacity();
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        steam.writeTo(tag, "steam");
        spent.writeTo(tag, "spent");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        steam.readFrom(tag, "steam");
        spent.readFrom(tag, "spent");
        if (steam.getFluid() == null) steam.setFluid(fluid("steam"));
        if (spent.getFluid() == null) spent.setFluid(fluid("spentsteam"));
    }

    @Override public boolean renderWorking() { return running; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            return index == 0 ? steam.getFluidStack() : spent.getFluidStack();
        }
        @Override public int getTankCapacity(int index) {
            return index == 0 ? INPUT_CAPACITY : OUTPUT_CAPACITY;
        }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return index == 0 && steam.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return steam.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return spent.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return spent.drain(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "industrial_turbine"; }
    }
}
