package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.FluidSideView;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.CompressorMenu;
import org.ffp.hbm1201machine.common.recipe.CompressorRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Compressor family, ported from {@code TileEntityMachineCompressorBase}:
 * <ul>
 *   <li>4 slots: 0 fluid identifier, 1 battery, 2-3 upgrades;</li>
 *   <li>input tank 16,000 mB at the selected compression (0-4); output tank 16,000 mB at the
 *       recipe's output pressure, or compression+1 for the generic 1000→1000 step;</li>
 *   <li>100,000 FE; 2,500 FE/t base cost, 100 t base time; speed/power/overdrive upgrades;</li>
 *   <li>recipes keyed by (input fluid, input pressure) in datapack JSON;</li>
 *   <li>old compressor has no item automation (default ISidedInventory); side views stay empty.</li>
 * </ul>
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-267): SPEED/POWER/OVERDRIVE still use
 * the old custom formulas, so {@code canProcess} updates duration and {@code powerRequirement}
 * each tick and {@code energyPerTick} returns the latter. The old code required strictly more
 * energy than the cost ({@code <=} guard) and reset progress on every failed precondition, so
 * the energy guard stays in {@code canProcess} and {@code resetProgressOnNoEnergy=true}.
 */
public final class CompressorBehavior extends ProcessingMachineBehavior
    implements MachineRenderStateSource {

    public static final List<String> MACHINES = List.of("machine_compressor", "machine_compressor_compact");

    public static final int FLUID_ID_SLOT = 0;
    public static final int BATTERY_SLOT = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int SLOT_COUNT = 4;

    public static final int TANK_CAPACITY = 16_000;
    public static final long MAX_POWER = 100_000;
    public static final int BASE_TIME = 100;
    public static final int BASE_POWER = 2_500;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case FLUID_ID_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case UPGRADE_A, UPGRADE_B -> stack.getItem() instanceof UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == FLUID_ID_SLOT || slot == BATTERY_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    // Old compressor does not override getAccessibleSlotsFromSide (default empty).
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory).build();

    // Input is receive-only, output is send-only; this mirrors the old
    // getReceivingTanks()/getSendingTanks() split and prevents the input from draining into the
    // output (or vice versa) when both pressures coincide on a pipe network.
    private final HbmFluidTank input = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank output = new HbmFluidTank(null, TANK_CAPACITY, 2,
        HbmFluidTank.Mode.OUTPUT).withPressure(1);
    private final Tanks tanks = new Tanks();
    private final java.util.EnumMap<Direction, FluidSideMode> sides =
        new java.util.EnumMap<>(Direction.class);

    private int compression;
    private int powerRequirement = BASE_POWER;
    private int activeInputAmount = 1_000;
    private int activeOutputAmount = 1_000;
    private boolean dirty;

    public CompressorBehavior() {
        setDuration(BASE_TIME);
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank inputTank() {
        return input;
    }

    public HbmFluidTank outputTank() {
        return output;
    }

    public int compression() {
        return compression;
    }

    public int processTime() {
        return Math.max(1, duration());
    }

    public int powerRequirement() {
        return powerRequirement;
    }

    public boolean isRunning() {
        return status() == MachineStatus.WORKING;
    }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return BASE_TIME;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        return powerRequirement;
    }

    /** Old code zeroed progress whenever a precondition failed (including power loss). */
    @Override
    protected boolean resetProgressOnNoEnergy(MachineHost host) {
        return true;
    }

    /** Old tile entity never reacted to redstone. */
    @Override
    protected boolean redstonePaused(MachineHost host) {
        return false;
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        Level level = host.getLevel();
        if (level == null) return false;
        applyUpgrades(level);

        // Old guard was strictly greater than the cost; keep it so the boundary is identical.
        if (host.getEnergyStoredLong() <= powerRequirement) return false;

        CompressorRecipe recipe = recipe(level);
        activeInputAmount = recipe == null ? 1_000 : recipe.inputAmount();
        activeOutputAmount = recipe == null ? 1_000 : recipe.outputAmount();
        if (input.getAmount() < activeInputAmount) return false;
        return output.getAmount() + activeOutputAmount <= output.getCapacity();
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        return output.getAmount() + activeOutputAmount <= output.getCapacity();
    }

    @Override
    protected void finishProcess(MachineHost host) {
        input.setAmount(input.getAmount() - activeInputAmount);
        output.addInternal(activeOutputAmount);
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost host) {
        Level level = host.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            host.setChanged();
            dirty = false;
        }
        dischargeBattery(host);
        applyIdentifier();
        input.setPressure(compression);
        setupOutput(level);
        super.serverTick(host);
        if (dirty) {
            host.setChanged();
            dirty = false;
        }
    }

    public FluidSideMode sideMode(Direction side) {
        return sides.getOrDefault(side, FluidSideMode.BOTH);
    }

    public void setSideMode(Direction side, FluidSideMode mode) {
        sides.put(side, mode == null ? FluidSideMode.NONE : mode);
        dirty = true;
    }

    @Override
    public FluidSideMode fluidSideMode(Direction side) {
        return sideMode(side);
    }

    @Override
    public boolean setFluidSideMode(Direction side, FluidSideMode mode) {
        setSideMode(side, mode);
        return true;
    }

    /** GUI button: select compression 0-4 (old five-position selector). */
    public void setCompression(int compression) {
        int next = Math.max(0, Math.min(4, compression));
        if (next == this.compression) return;
        this.compression = next;
        input.setPressure(next);
        resetProgress();
        dirty = true;
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (identifier.isEmpty() || !input.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item && item.hasExplicitFluid(identifier)) {
            Fluid selected = item.selected(identifier);
            if (input.getFluid() != selected) {
                input.setFluid(selected);
                dirty = true;
            }
        }
    }

    private void applyUpgrades(Level level) {
        int speed = upgradeLevel("SPEED");
        int power = upgradeLevel("POWER");
        int overdrive = upgradeLevel("OVERDRIVE");
        CompressorRecipe recipe = recipe(level);
        int timeBase = recipe == null ? BASE_TIME : Math.max(1, recipe.duration());

        int processTime;
        if (recipe == null) {
            processTime = speed == 3 ? 10 : speed == 2 ? 20 : speed == 1 ? 60 : timeBase;
        } else {
            processTime = timeBase / (speed + 1);
        }
        powerRequirement = BASE_POWER / (power + 1);
        processTime = processTime / (overdrive + 1);
        powerRequirement = powerRequirement * ((overdrive * 2) + 1);
        if (processTime <= 0) processTime = 1;
        if (powerRequirement <= 0) powerRequirement = 1;
        setDuration(processTime);
    }

    private void setupOutput(Level level) {
        CompressorRecipe recipe = recipe(level);
        if (recipe == null) {
            // A generic input tank releases its type when it empties; without this guard the
            // next tick would clear the output tank right after a completed operation.
            Fluid inputFluid = input.getFluid();
            if (inputFluid == null) return;
            setType(output, inputFluid);
            output.setPressure(Math.min(5, compression + 1));
        } else {
            setType(output, recipe.outputFluid());
            output.setPressure(recipe.outputPressure());
        }
    }

    private static void setType(HbmFluidTank tank, @Nullable Fluid type) {
        if (tank.getFluid() == type) return;
        tank.setAmount(0);
        tank.setFluid(type);
    }

    @Nullable
    private CompressorRecipe recipe(Level level) {
        return CompressorRecipe.find(level, input.getFluid(), compression);
    }

    private int upgradeLevel(String type) {
        UpgradeType upgradeType = UpgradeType.byName(type);
        if (upgradeType == null) return 0;
        return MachineUpgrades.level(inventory, new int[]{UPGRADE_A, UPGRADE_B}, upgradeType);
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    // --- MachineRenderStateSource ---

    @Override public boolean renderWorking() { return status() == MachineStatus.WORKING; }
    @Override public int renderProgress() { return progress(); }
    @Override public int renderDuration() { return Math.max(1, duration()); }
    @Override public int renderSpeed() { return status() == MachineStatus.WORKING ? 1 : 0; }

    @Override
    public IFluidHandler fluidHandler() {
        return tanks;
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        if (side == null) return tanks;
        return switch (sideMode(side)) {
            case NONE -> new FluidSideView(input, false, false);
            case INPUT -> input;
            case OUTPUT -> output;
            case BOTH -> tanks;
        };
    }

    @Override
    public Fluid fluidType() {
        return input.getFluid();
    }

    @Override
    public List<Fluid> fluidTypes() {
        // Both tanks are generic; register the machine in every source-fluid network.
        return FluidIds.sourceFluids();
    }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input, output);
    }

    /** Explicit port role (分析/215 S4): transceiver tanks narrowed by the port's face modes. */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return PortFluids.forFacePorts(PortFluids.roleOf(fluidTanks()),
            MachinePortDirections.worldOf(be, be.definition().id(), offset), side, sides);
    }

    /** Only this port's side of the machine joins its fluid graph (分析/215 S4). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override
    public ItemStackHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new CompressorMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        input.writeTo(tag, "inputTank");
        output.writeTo(tag, "outputTank");
        tag.putInt("compression", compression);
        // Legacy root key kept for old saves and external tools.
        tag.putInt("progress", progress());
        for (Direction direction : Direction.values()) {
            tag.putString("side_" + direction.getSerializedName(), sideMode(direction).name());
        }
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        input.readFrom(tag, "inputTank");
        output.readFrom(tag, "outputTank");
        compression = Math.max(0, Math.min(4, tag.getInt("compression")));
        input.setPressure(compression);
        for (Direction direction : Direction.values()) {
            String key = "side_" + direction.getSerializedName();
            if (!tag.contains(key)) continue;
            String name = tag.getString(key);
            for (FluidSideMode mode : FluidSideMode.values()) {
                if (mode.name().equals(name)) {
                    sides.put(direction, mode);
                    break;
                }
            }
        }
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress(Math.max(0, tag.getInt("progress")));
        }
    }

    /** Two-tank Forge view + pressure-layer views for the HBM net. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack() : output.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            // An empty input tank can be retyped by a bucket/pipe; this also rescues machines whose
            // input was accidentally locked to water by an unset identifier in older builds.
            if (tank == 0 && input.isEmpty()) return true;
            return (tank == 0 ? input : output).isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (!resource.isEmpty() && input.isEmpty()) {
                Fluid incoming = FluidIds.canonical(resource.getFluid());
                if (input.getFluid() != null && input.getFluid() != incoming) {
                    input.setFluid(incoming);
                }
            }
            // Deliberate exception for the compressor's machine tanks: buckets remain usable at
            // compression > 0 (the generic HbmFluidTank Forge view still gates pressure 0).
            return input.fillInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return output.drainInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return output.drainInternal(maxDrain, action);
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return input.getPressure(); }
        @Override public int pressureMask() {
            int in = Math.max(0, Math.min(5, input.getPressure()));
            int out = Math.max(0, Math.min(5, output.getPressure()));
            return (1 << in) | (1 << out);
        }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "compressor"; }

        @Override
        public @Nullable IFluidHandler viewAtPressure(int pressure) {
            boolean in = input.acceptsPressure(pressure);
            boolean out = output.acceptsPressure(pressure);
            if (in && out) return this;
            if (in) return input;
            if (out) return output;
            return null;
        }
    }
}
