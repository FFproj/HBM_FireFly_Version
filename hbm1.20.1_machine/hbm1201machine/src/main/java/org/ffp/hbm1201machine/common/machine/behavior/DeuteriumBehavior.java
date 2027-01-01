package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.capability.IFluidHandler;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Deuterium extractor / deuterium tower, ported from {@code TileEntityDeuteriumExtractor} and
 * {@code TileEntityDeuteriumTower}. Water is converted into heavy water at 50:1 while the buffer
 * holds at least one twentieth of its capacity.
 *
 * <ul>
 *   <li>extractor: 1,000 mB water in, 100 mB heavy water out, 10,000 FE;</li>
 *   <li>tower: 50,000 mB water in, 5,000 mB heavy water out, 100,000 FE.</li>
 * </ul>
 */
public final class DeuteriumBehavior implements MachineBehavior, StatusLineProvider {

    public static final String EXTRACTOR = "machine_deuterium_extractor";
    public static final String TOWER = "machine_deuterium_tower";

    private final String machine;
    private final long maxPower;
    private final int waterCapacity;
    private final int heavyCapacity;
    private final int minWater;

    private final HbmFluidTank water;
    private final HbmFluidTank heavyWater;

    private boolean dirty;
    private boolean running;

    public DeuteriumBehavior(String machine, long maxPower, int waterCapacity, int heavyCapacity) {
        this.machine = machine;
        this.maxPower = maxPower;
        this.waterCapacity = waterCapacity;
        this.heavyCapacity = heavyCapacity;
        this.minWater = 100;
        this.water = new HbmFluidTank(Fluids.WATER, waterCapacity, 0, HbmFluidTank.Mode.INPUT);
        this.heavyWater = new HbmFluidTank(
            FluidIds.byName("hbm1201resource:heavywater"), heavyCapacity, 0,
            HbmFluidTank.Mode.OUTPUT);
    }

    public HbmFluidTank water() { return water; }
    public HbmFluidTank heavyWater() { return heavyWater; }
    public long maxPower() { return maxPower; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        running = false;
        long cost = maxPower / 20;
        if (be.getEnergyStoredLong() >= cost && water.getAmount() >= minWater
            && heavyWater.getAmount() < heavyCapacity) {
            int convert = Math.min(heavyCapacity, water.getAmount()) / 50;
            convert = Math.min(convert, heavyCapacity - heavyWater.getAmount());
            if (convert > 0) {
                water.setAmount(water.getAmount() - convert * 50);
                heavyWater.setAmount(heavyWater.getAmount() + convert);
                be.extractEnergyLong(cost);
                running = true;
                dirty = true;
            }
        }
    }

    @Override
    public IFluidHandler fluidHandler() {
        return FluidHandlers.both(water, heavyWater);
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) { return fluidHandler(); }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, net.minecraft.core.BlockPos offset, @Nullable Direction side) {
        return com.fireflytech.core.api.fluid.FluidPortRole.BOTH;
    }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> types = new java.util.ArrayList<>(2);
        types.add(Fluids.WATER);
        Fluid heavy = FluidIds.byName("hbm1201resource:heavywater");
        if (heavy != null) types.add(heavy);
        return types;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, net.minecraft.core.BlockPos offset) {
        return fluidTypes();
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Water: §f" + water.getAmount() + " / " + waterCapacity + " mB",
            "§7Heavy water: §f" + heavyWater.getAmount() + " / " + heavyCapacity + " mB",
            "§7Energy: §f" + be.getEnergyStoredLong() + " / " + be.getMaxEnergyStoredLong());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        water.writeTo(tag, "water");
        heavyWater.writeTo(tag, "heavy");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        water.readFrom(tag, "water");
        heavyWater.readFrom(tag, "heavy");
    }
}
