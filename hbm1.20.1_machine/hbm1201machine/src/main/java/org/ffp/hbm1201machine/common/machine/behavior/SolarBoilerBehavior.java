package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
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
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Solar boiler, ported from {@code TileEntitySolarBoiler}: 100 mB water, 10,000 mB steam, no GUI.
 * Heat is pushed in by linked {@link SolarMirrorBehavior} mirrors each tick; process = heat/50,
 * each unit consumes 1 mB water and produces 100 mB steam. Heat resets every tick.
 */
public final class SolarBoilerBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_solar_boiler";
    public static final int WATER_CAPACITY = 100;
    public static final int STEAM_CAPACITY = 10_000;
    public static final int TANK_TIER = 1;

    private final HbmFluidTank water = new HbmFluidTank(Fluids.WATER, WATER_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank steam = new HbmFluidTank(fluid("steam"), STEAM_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private int heat;
    private int display;
    private boolean dirty;

    public HbmFluidTank waterTank() { return water; }
    public HbmFluidTank steamTank() { return steam; }
    public int heat() { return heat; }
    public int display() { return display; }

    /** Called by mirrors during their own tick, before the boiler tick order is guaranteed. */
    public void addHeat(int amount) {
        if (amount > 0) heat += amount;
    }

    @Override
    public void serverTick(MachineHost be) {
        int process = heat / 50;
        display = process;
        process = Math.min(process, water.getAmount());
        process = Math.min(process, (steam.getCapacity() - steam.getAmount()) / 100);
        if (process < 0) process = 0;
        if (process > 0) {
            water.setAmount(water.getAmount() - process);
            steam.addInternal(process * 100);
            dirty = true;
        }
        heat = 0;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(4);
        lines.add("§b→ §fWater: " + tankLine(water));
        lines.add("§a← §fSteam: " + tankLine(steam));
        lines.add("§eHeat: §f" + display + " §7(mirror input)");
        lines.add("§7State: " + (display > 0 ? "§aBoiling" : "§8Idle (no mirrors/heat)"));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(display > 0 ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    private static String tankLine(HbmFluidTank tank) {
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty"
            : new FluidStack(fluid, 1).getDisplayName().getString();
        return name + " " + tank.getAmount() + "/" + tank.getCapacity();
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override @Nullable public Fluid fluidType() { return Fluids.WATER; }

    @Override
    public List<Fluid> fluidTypes() {
        return List.of(Fluids.WATER, steam.getFluid() == null ? fluid("steam") : steam.getFluid());
    }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(water, steam);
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
    public void save(CompoundTag tag, MachineHost be) {
        water.writeTo(tag, "water");
        steam.writeTo(tag, "steam");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        water.readFrom(tag, "water");
        steam.readFrom(tag, "steam");
        water.setFluid(Fluids.WATER);
        if (steam.getFluid() == null) steam.setFluid(fluid("steam"));
    }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            return index == 0 ? water.getFluidStack() : steam.getFluidStack();
        }
        @Override public int getTankCapacity(int index) {
            return index == 0 ? WATER_CAPACITY : STEAM_CAPACITY;
        }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return index == 0 && water.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return water.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return steam.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return steam.drain(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "solar_boiler"; }
    }
}
