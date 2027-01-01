package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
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
 * Air intake, ported from {@code TileEntityMachineIntake}: 2,000 FE buffer, consumes 100 FE/t
 * and refills a 1,000 mB AIR tank. No GUI; the old fan rotation is exposed as the working state
 * for the render descriptor.
 */
public final class IntakeBehavior implements MachineBehavior, MachineRenderStateSource,
    StatusLineProvider {

    public static final String MACHINE = "machine_intake";
    public static final int AIR_CAPACITY = 1_000;
    public static final int TANK_TIER = 1;
    public static final long MAX_POWER = 2_000L;
    public static final long COST = 100L;

    private final HbmFluidTank air = new HbmFluidTank(fluid("air"), AIR_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private boolean running;
    private boolean dirty;

    public HbmFluidTank airTank() { return air; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        boolean powered = be.getEnergyStoredLong() >= COST;
        running = false;
        if (powered) {
            be.extractEnergyLong(COST);
            if (air.getAmount() < air.getCapacity()) {
                // addInternal also sets the mutable fluid field; setAmount alone leaves it null
                // for a fixed tank, so the tank would not serialize.
                air.addInternal(air.getCapacity() - air.getAmount());
                dirty = true;
            }
            running = true;
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override @Nullable public Fluid fluidType() { return air.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return List.of(air.getFluid()); }

    /**
     * The old intake implements {@code IFluidStandardSenderMK2} only: {@code setupAllPorts} adds
     * an out port (it is a sender) but no in port. The port must never be probed as a receiver
     * (分析/215 S6, 分析/224 P1).
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.OUTPUT;
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(3);
        lines.add("§b← §fAir: " + air.getAmount() + "/" + air.getCapacity());
        lines.add("§ePower: §f" + be.getEnergyStoredLong() + "/" + be.getMaxEnergyStoredLong() + " FE");
        lines.add("§7State: " + (running ? "§aCompressing" : "§8Idle"));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.NO_ENERGY);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        air.writeTo(tag, "air");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        air.readFrom(tag, "air");
        if (air.getFluid() == null) air.setFluid(fluid("air"));
    }

    @Override public boolean renderWorking() { return running; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 1; }
        @Override public @NotNull FluidStack getFluidInTank(int index) { return air.getFluidStack(); }
        @Override public int getTankCapacity(int index) { return AIR_CAPACITY; }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return air.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return air.drain(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "intake"; }
    }
}
