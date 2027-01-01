package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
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
 * Steam engine (A5 first machine), ported from {@code TileEntitySteamEngine}: 2,000 mB steam in,
 * 20 mB spent steam out, 100 mB steam -> 1 mB spent steam and 200 TU, multiplied by the old 0.85
 * engine efficiency (170 FE per 100 mB). No GUI; live state is shown by the look-at panel.
 */
public final class SteamEngineBehavior implements MachineBehavior, MachineRenderStateSource,
    StatusLineProvider {

    public static final String MACHINE = "machine_steam_engine";
    public static final int STEAM_CAPACITY = 2_000;
    public static final int SPENT_CAPACITY = 20;
    public static final int STEAM_PER_OP = 100;
    public static final int SPENT_PER_OP = 1;
    public static final int HEAT_PER_OP = 200;
    public static final double EFFICIENCY = 0.85D;
    public static final int TANK_TIER = 2;

    private final HbmFluidTank steam = new HbmFluidTank(fluid("steam"), STEAM_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank spent = new HbmFluidTank(fluid("spentsteam"), SPENT_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private int lastOps;
    private boolean running;
    private boolean dirty;

    public HbmFluidTank steamTank() { return steam; }
    public HbmFluidTank spentTank() { return spent; }
    public int lastOps() { return lastOps; }
    public long outputPerTick() { return Math.round(lastOps * HEAT_PER_OP * EFFICIENCY); }

    @Override
    public void serverTick(MachineHost be) {
        int inputOps = steam.getAmount() / STEAM_PER_OP;
        int outputOps = (spent.getCapacity() - spent.getAmount()) / SPENT_PER_OP;
        int ops = Math.min(inputOps, outputOps);
        lastOps = Math.max(0, ops);
        running = ops > 0;
        if (ops > 0) {
            steam.setAmount(steam.getAmount() - ops * STEAM_PER_OP);
            spent.addInternal(ops * SPENT_PER_OP);
            long power = Math.round(ops * HEAT_PER_OP * EFFICIENCY);
            be.addEnergyLong(power);
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tanks;
    }

    @Override public @Nullable Fluid fluidType() { return steam.getFluid(); }
    @Override public List<Fluid> fluidTypes() {
        List<Fluid> result = new ArrayList<>(2);
        if (steam.getFluid() != null) result.add(steam.getFluid());
        if (spent.getFluid() != null && spent.getFluid() != steam.getFluid()) {
            result.add(spent.getFluid());
        }
        return List.copyOf(result);
    }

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
        lines.add("§bOutput: §f" + outputPerTick() + " FE/t");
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

    /** Two-tank view: fill steam, drain spent steam. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? steam.getFluidStack() : spent.getFluidStack();
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? STEAM_CAPACITY : SPENT_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            if (tank != 0) return false;
            return FluidIds.canonical(stack.getFluid()) == FluidIds.canonical(steam.getFluid());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return steam.fill(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return spent.drain(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return spent.drain(maxDrain, action);
        }

        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "steam_engine"; }
    }
}
