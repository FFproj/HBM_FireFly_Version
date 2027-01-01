package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.pollution.PollutionSystem;
import org.ffp.hbm1201machine.common.menu.GasTurbineMenu;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Combined-cycle gas turbine, ported from {@code TileEntityMachineTurbineGas}: 100,000 mB fuel
 * gas, 16,000 mB lubricant, 16,000 mB water, 160,000 mB hot steam, 1,000,000 FE. The old
 * startup/shutdown sequence (counter, rpm, temperature) and power/water formulas are preserved;
 * the sound loop, pollution and the per-tick smooth ramp of {@code instantPowerOutput} are
 * simplified (the target value is assigned directly).
 */
public final class GasTurbineBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_turbinegas";
    public static final int SLOT_COUNT = 2;
    public static final int BATTERY_SLOT = 0;
    public static final int IDENTIFIER_SLOT = 1;
    public static final int GAS_CAPACITY = 100_000;
    public static final int LUBE_CAPACITY = 16_000;
    public static final int WATER_CAPACITY = 16_000;
    public static final int STEAM_CAPACITY = 160_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 1_000_000L;
    public static final int RPM_IDLE = 10;
    public static final int TEMP_IDLE = 300;
    public static final int MAX_SLIDER = 60;
    public static final int STARTUP_TICKS = 580;

    /** Old {@code fuelMaxCons}: gas consumed per tick at full throttle. */
    private static final Map<String, Double> FUEL_MAX_CONS = new HashMap<>();
    static {
        FUEL_MAX_CONS.put("gas", 50D);
        FUEL_MAX_CONS.put("syngas", 10D);
        FUEL_MAX_CONS.put("oxyhydrogen", 100D);
        FUEL_MAX_CONS.put("reformgas", 5D);
    }

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case IDENTIFIER_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(BATTERY_SLOT, IDENTIFIER_SLOT)
        .extractAllSides(BATTERY_SLOT, IDENTIFIER_SLOT)
        .build();

    private final HbmFluidTank gas = new HbmFluidTank(fluid("gas"), GAS_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank lubricant = new HbmFluidTank(fluid("lubricant"), LUBE_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.INPUT);
    /** Water is vanilla's fluid: ModFluids deliberately skips its own "water" entry. */
    private final HbmFluidTank water = new HbmFluidTank(Fluids.WATER, WATER_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank hotsteam = new HbmFluidTank(fluid("hotsteam"), STEAM_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private int state; // 0 offline, -1 starting up, 1 online
    private int counter;
    private int rpm;
    private int temp = 20;
    private int powerSliderPos;
    private int throttle;
    private boolean autoMode;
    private int instantPowerOutput;
    private double waterToBoil;
    private double fuelToConsume;
    private boolean dirty;
    private int tickCounter;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank gasTank() { return gas; }
    public HbmFluidTank lubricantTank() { return lubricant; }
    public HbmFluidTank waterTank() { return water; }
    public HbmFluidTank hotsteamTank() { return hotsteam; }
    public int state() { return state; }
    public int rpm() { return rpm; }
    public int temp() { return temp; }
    public int slider() { return powerSliderPos; }
    public int throttle() { return throttle; }
    public boolean autoMode() { return autoMode; }
    public int instantPowerOutput() { return instantPowerOutput; }

    public void toggleState() {
        if (state == 0) state = -1;
        else if (state == 1) state = 0;
        dirty = true;
    }

    public void setSlider(int value) {
        powerSliderPos = Math.max(0, Math.min(MAX_SLIDER, value));
        dirty = true;
    }

    public void setAutoMode(boolean value) {
        autoMode = value;
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        tickCounter++;
        applyIdentifier();
        dischargeBattery(be);

        throttle = powerSliderPos * 100 / MAX_SLIDER;
        if (autoMode) updateAutoSlider(be);

        switch (state) {
            case 0 -> shutdown();
            case -1 -> {
                if (!ready()) state = 0;
                else startup();
            }
            case 1 -> {
                if (!ready()) state = 0;
                else run(be, level.getGameTime());
            }
            default -> state = 0;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void updateAutoSlider(MachineHost be) {
        int powerPercent = be.getMaxEnergyStoredLong() <= 0 ? 0
            : (int) (MAX_SLIDER * be.getEnergyStoredLong() / be.getMaxEnergyStoredLong());
        int target;
        if (gas.getAmount() * 10 > gas.getCapacity()) {
            target = MAX_SLIDER - powerPercent;
        } else {
            target = (int) (gas.getAmount() * 0.0001 * (MAX_SLIDER - powerPercent));
        }
        target = Math.max(0, Math.min(MAX_SLIDER, target));
        if (target > powerSliderPos) powerSliderPos++;
        else if (target < powerSliderPos) powerSliderPos--;
    }

    private void applyIdentifier() {
        if (!gas.isEmpty()) return;
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER_SLOT);
        if (!(identifier.getItem() instanceof FluidIdentifierItem item)) return;
        if (!item.hasExplicitFluid(identifier)) return;
        Fluid selected = item.selected(identifier);
        FluidInfo info = infoOf(selected);
        if (info == null || info.fuelGrade() != FluidInfo.FuelGrade.GAS) return;
        if (selected != gas.getFluid()) {
            gas.setFluid(selected);
            dirty = true;
        }
    }

    private boolean ready() {
        return gas.getAmount() > 0 && lubricant.getAmount() > 0 && hasAcceptableFuel();
    }

    private void startup() {
        counter++;
        if (counter <= 20) rpm = 5 * counter;
        else if (counter <= 40) rpm = 100 - 5 * (counter - 20);
        else if (counter > 50) {
            rpm = RPM_IDLE * (counter - 50) / 530;
            temp = TEMP_IDLE * (counter - 50) / 530;
        }
        if (counter >= STARTUP_TICKS) {
            counter = 225;
            state = 1;
        }
    }

    /**
     * Simplified old shutdown: ramps rpm/temp down instead of running the 225-tick counter
     * backwards, then resets. The old counter-based shutdown also skipped the reset when the
     * turbine was re-started mid-ramp; this version restarts cleanly from idle.
     */
    private void shutdown() {
        autoMode = false;
        instantPowerOutput = 0;
        if (powerSliderPos > 0) powerSliderPos--;
        if (rpm > 0) rpm = Math.max(0, rpm - 2);
        if (temp > 20) temp = Math.max(20, temp - 2);
        if (rpm <= 0) {
            rpm = 0;
            temp = 20;
            counter = 0;
        }
        dirty = true;
    }

    private void run(MachineHost be, long worldTime) {
        int targetRpmEff = (int) (throttle * 0.9D);
        if (targetRpmEff > rpm - RPM_IDLE) {
            if (worldTime % 5 == 0 && rpm < 100) rpm++;
        } else if (targetRpmEff < rpm - RPM_IDLE) {
            if (worldTime % 2 == 0 && rpm > RPM_IDLE) rpm--;
        }

        int maxTemp = burnTemp();
        int targetTemp = throttle * 5 * (maxTemp - TEMP_IDLE) / 500;
        if (targetTemp > temp - TEMP_IDLE) {
            if (worldTime % 2 == 0 && temp < maxTemp) temp++;
        } else if (targetTemp < temp - TEMP_IDLE) {
            if (worldTime % 2 == 0 && temp > TEMP_IDLE) temp--;
        }

        makePower(be, worldTime);
    }

    private void makePower(MachineHost be, long worldTime) {
        double consMax = consMax(gas.getFluid());
        double consumption = consMax * 0.05D + consMax * throttle / 100D;

        // Old TileEntityMachineTurbineGas: pollute(BURN, consumption * 0.5) every 5 ticks.
        Level level = be.getLevel();
        if (level != null && worldTime % 5 == 0) {
            PollutionSystem.burnFluid(level, be.getBlockPos(), gas.getFluid(),
                (float) consumption * 0.5F);
        }

        fuelToConsume += consumption;
        int whole = (int) Math.floor(fuelToConsume);
        fuelToConsume -= whole;
        if (whole > gas.getAmount()) whole = gas.getAmount();
        if (whole > 0) gas.setAmount(gas.getAmount() - whole);

        if (worldTime % 10 == 0 && lubricant.getAmount() > 0) {
            lubricant.setAmount(lubricant.getAmount() - 1);
        }
        if (gas.isEmpty() || lubricant.isEmpty()) {
            state = 0;
            instantPowerOutput = 0;
            dirty = true;
            return;
        }

        FluidInfo info = infoOf(gas.getFluid());
        long energyPerMb = info == null ? 0L : info.combustionEnergy() / 1000L;
        int rpmEff = Math.max(0, rpm - RPM_IDLE);
        instantPowerOutput = (int) Math.min(Integer.MAX_VALUE,
            consMax * energyPerMb * rpmEff / 90D);
        if (instantPowerOutput > 0) be.addEnergyLong(instantPowerOutput);

        waterToBoil = consMax * energyPerMb * Math.max(0, temp - TEMP_IDLE) / 220_000D;
        int heatCycles = (int) Math.floor(waterToBoil);
        int cycles = Math.min(heatCycles, water.getAmount());
        int steamSpace = (hotsteam.getCapacity() - hotsteam.getAmount()) / 10;
        cycles = Math.min(cycles, Math.max(0, steamSpace));
        if (cycles > 0) {
            water.setAmount(water.getAmount() - cycles);
            hotsteam.addInternal(cycles * 10);
        }
        dirty = true;
    }

    /** Old {@code getFluidBurnTemp}: 800 - e^(-E/100000) * 300. */
    private int burnTemp() {
        FluidInfo info = infoOf(gas.getFluid());
        double energy = info == null ? 0D : info.combustionEnergy();
        return (int) Math.floor(800D - Math.exp(-energy / 100_000D) * 300D);
    }

    private double consMax(@Nullable Fluid fuel) {
        ResourceLocation key = fuel == null ? null : ForgeRegistries.FLUIDS.getKey(fuel);
        return key == null ? 5D : FUEL_MAX_CONS.getOrDefault(key.getPath(), 5D);
    }

    private boolean hasAcceptableFuel() {
        FluidInfo info = infoOf(gas.getFluid());
        return info != null && info.fuelGrade() == FluidInfo.FuelGrade.GAS;
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    @Nullable
    private static FluidInfo infoOf(@Nullable Fluid fluid) {
        if (fluid == null) return null;
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        return key == null ? null : FluidTraits.get(key.getPath());
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(8);
        lines.add("§a→ §fFuel: " + tankLine(gas));
        lines.add("§6→ §fLubricant: " + tankLine(lubricant));
        lines.add("§b→ §fWater: " + tankLine(water));
        lines.add("§c← §fHot Steam: " + tankLine(hotsteam));
        lines.add("§eRPM: §f" + rpm + " §7| §eTemp: §f" + temp + " °C");
        lines.add("§bOutput: §f" + instantPowerOutput + " FE/t");
        lines.add("§7State: " + switch (state) {
            case -1 -> "§6Starting";
            case 1 -> "§aRunning";
            default -> "§8Offline";
        } + (autoMode ? " §7(auto)" : ""));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(state == 1 || state == -1
            ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    private static String tankLine(HbmFluidTank tank) {
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty"
            : new FluidStack(fluid, 1).getDisplayName().getString();
        return name + " " + tank.getAmount() + "/" + tank.getCapacity();
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override @Nullable public Fluid fluidType() { return gas.getFluid(); }

    @Override
    public List<Fluid> fluidTypes() {
        return List.of(gas.getFluid() == null ? fluid("gas") : gas.getFluid(),
            fluid("lubricant"), Fluids.WATER, fluid("hotsteam"));
    }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(gas, lubricant, water, hotsteam);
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

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new GasTurbineMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        gas.writeTo(tag, "gas");
        lubricant.writeTo(tag, "lube");
        water.writeTo(tag, "water");
        hotsteam.writeTo(tag, "hotsteam");
        tag.putInt("state", state);
        tag.putInt("counter", counter);
        tag.putInt("rpm", rpm);
        tag.putInt("temp", temp);
        tag.putInt("slider", powerSliderPos);
        tag.putInt("output", instantPowerOutput);
        tag.putBoolean("auto", autoMode);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        gas.readFrom(tag, "gas");
        lubricant.readFrom(tag, "lube");
        water.readFrom(tag, "water");
        hotsteam.readFrom(tag, "hotsteam");
        if (gas.getFluid() == null) gas.setFluid(fluid("gas"));
        if (lubricant.getFluid() == null) lubricant.setFluid(fluid("lubricant"));
        water.setFluid(Fluids.WATER);
        if (hotsteam.getFluid() == null) hotsteam.setFluid(fluid("hotsteam"));
        // Old writeToNBT reset everything except a running turbine on save.
        if (tag.getInt("state") == 1) {
            state = 1;
            rpm = tag.getInt("rpm");
            temp = tag.getInt("temp");
            powerSliderPos = Math.max(0, Math.min(MAX_SLIDER, tag.getInt("slider")));
            instantPowerOutput = tag.getInt("output");
            counter = 225;
        } else {
            state = 0;
            rpm = 0;
            temp = 20;
            powerSliderPos = 0;
            instantPowerOutput = 0;
            counter = 0;
        }
        autoMode = tag.getBoolean("auto");
    }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 4; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            return switch (index) {
                case 0 -> gas.getFluidStack();
                case 1 -> lubricant.getFluidStack();
                case 2 -> water.getFluidStack();
                default -> hotsteam.getFluidStack();
            };
        }
        @Override public int getTankCapacity(int index) {
            return switch (index) {
                case 0 -> GAS_CAPACITY;
                case 1 -> LUBE_CAPACITY;
                case 2 -> WATER_CAPACITY;
                default -> STEAM_CAPACITY;
            };
        }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return index >= 0 && index <= 2 && switch (index) {
                case 0 -> gas.isFluidValid(0, stack);
                case 1 -> lubricant.isFluidValid(0, stack);
                default -> water.isFluidValid(0, stack);
            };
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (gas.isFluidValid(0, resource)) return gas.fill(resource, action);
            if (lubricant.isFluidValid(0, resource)) return lubricant.fill(resource, action);
            if (water.isFluidValid(0, resource)) return water.fill(resource, action);
            return 0;
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return hotsteam.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return hotsteam.drain(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "turbinegas"; }
    }
}
