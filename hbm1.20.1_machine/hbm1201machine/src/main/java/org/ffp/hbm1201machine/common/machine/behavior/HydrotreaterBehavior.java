package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortConfig;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.fluid.InternalFluidHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.HydrotreaterMenu;
import org.ffp.hbm1201machine.common.recipe.HydrotreatingRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Hydrotreater, ported from {@code TileEntityMachineHydrotreater}: 1M FE, 20k FE per operation,
 * 100 mB oil + pressurised hydrogen (pressure 1) + a catalytic converter in slot 10, producing a
 * desulfated fraction and sour gas. The old machine processes one operation every two ticks.
 */
public final class HydrotreaterBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_hydrotreater";
    public static final long MAX_POWER = 1_000_000L;
    public static final int POWER_PER_OP = 20_000;
    public static final int INPUT_PER_OP = 100;
    public static final int HYDROGEN_PRESSURE = 1;
    public static final int OIL_CAPACITY = 64_000;
    public static final int HYDROGEN_CAPACITY = 64_000;
    public static final int OUTPUT_CAPACITY = 24_000;
    public static final int SLOT_COUNT = 11;

    public static final int BATTERY_SLOT = 0;
    public static final int INPUT_CANISTER_SLOT = 1;
    public static final int INPUT_CANISTER_OUT = 2;
    /** Old {@code SlotDeprecated}: hydrogen requires pressurisation, so no buckets. */
    public static final int HYDROGEN_CANISTER_SLOT = 3;
    public static final int HYDROGEN_CANISTER_OUT = 4;
    public static final int OUTPUT1_IN_SLOT = 5;
    public static final int OUTPUT1_OUT_SLOT = 6;
    public static final int OUTPUT2_IN_SLOT = 7;
    public static final int OUTPUT2_OUT_SLOT = 8;
    public static final int FLUID_ID_SLOT = 9;
    public static final int CATALYST_SLOT = 10;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case INPUT_CANISTER_SLOT, OUTPUT1_IN_SLOT, OUTPUT2_IN_SLOT ->
                    stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case FLUID_ID_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                case CATALYST_SLOT -> CatalyticReformerBehavior.isCatalyst(stack);
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT || slot == FLUID_ID_SLOT || slot == CATALYST_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(BATTERY_SLOT, INPUT_CANISTER_SLOT, OUTPUT1_IN_SLOT, OUTPUT2_IN_SLOT,
            FLUID_ID_SLOT, CATALYST_SLOT)
        .extractAllSides(INPUT_CANISTER_OUT, HYDROGEN_CANISTER_OUT,
            OUTPUT1_OUT_SLOT, OUTPUT2_OUT_SLOT)
        .build();

    private final HbmFluidTank oilInput =
        new HbmFluidTank(null, OIL_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank hydrogenInput =
        new HbmFluidTank(fluid("hydrogen"), HYDROGEN_CAPACITY, 2, HbmFluidTank.Mode.INPUT)
            .withPressure(HYDROGEN_PRESSURE);
    private final HbmFluidTank output1 =
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final HbmFluidTank output2 =
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);

    private final Tanks tanks = new Tanks();
    private final Inputs inputs = new Inputs();
    private final Outputs outputs = new Outputs();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private boolean running;
    private boolean dirty;

    public HydrotreaterBehavior() {
        Fluid oil = fluid("oil");
        if (oil != null) oilInput.setFluid(oil);
        Fluid oilDs = fluid("oil_ds");
        if (oilDs != null) output1.setFluid(oilDs);
        Fluid sourGas = fluid("sourgas");
        if (sourGas != null) output2.setFluid(sourGas);
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank oilTank() { return oilInput; }
    public HbmFluidTank hydrogenTank() { return hydrogenInput; }
    public HbmFluidTank output1Tank() { return output1; }
    public HbmFluidTank output2Tank() { return output2; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        dischargeBattery(be);
        applyIdentifier();
        // Old reform(): one operation every two ticks, no progress bar.
        if (level.getGameTime() % 2 == 0) running = process(level, be);
        else running = false;
        if (level.getGameTime() % 10 == 0) unloadContainers();
        if (running) be.setChanged();
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (identifier.isEmpty() || !oilInput.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null && oilInput.getFluid() != selected) {
                oilInput.setAmount(0);
                oilInput.setFluid(selected);
                dirty = true;
            }
        }
    }

    private boolean process(Level level, MachineHost be) {
        HydrotreatingRecipe recipe = HydrotreatingRecipe.find(level, oilInput.getFluid());
        if (recipe == null) return false;
        if (!hasCatalyst()) return false;
        if (be.getEnergyStoredLong() < POWER_PER_OP) return false;
        if (oilInput.getAmount() < recipe.inputAmount()) return false;
        if (hydrogenInput.getAmount() < recipe.hydrogenAmount()) return false;
        if (!ensureOutput(output1, recipe.output1())) return false;
        if (!ensureOutput(output2, recipe.output2())) return false;

        be.extractEnergyLong(POWER_PER_OP);
        oilInput.setAmount(oilInput.getAmount() - recipe.inputAmount());
        hydrogenInput.setAmount(hydrogenInput.getAmount() - recipe.hydrogenAmount());
        output1.addInternal(recipe.output1().getAmount());
        output2.addInternal(recipe.output2().getAmount());
        dirty = true;
        return true;
    }

    /** Output tanks may switch type only while empty (old setTankType semantics, safely). */
    private boolean ensureOutput(HbmFluidTank tank, FluidStack product) {
        Fluid fluid = FluidIds.canonical(product.getFluid());
        if (tank.getFluid() != fluid) {
            if (!tank.isEmpty()) return false;
            tank.setFluid(fluid);
            dirty = true;
        }
        return tank.getAmount() + product.getAmount() <= tank.getCapacity();
    }

    private boolean hasCatalyst() {
        return CatalyticReformerBehavior.isCatalyst(inventory.getStackInSlot(CATALYST_SLOT));
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    /** Oil container pair plus the two output container pairs; hydrogen slots are deprecated. */
    private void unloadContainers() {
        loadInputContainer(INPUT_CANISTER_SLOT, INPUT_CANISTER_OUT, oilInput);
        unloadContainer(OUTPUT1_IN_SLOT, OUTPUT1_OUT_SLOT, output1);
        unloadContainer(OUTPUT2_IN_SLOT, OUTPUT2_OUT_SLOT, output2);
    }

    private void loadInputContainer(int inSlot, int outSlot, HbmFluidTank tank) {
        ItemStack in = inventory.getStackInSlot(inSlot);
        if (in.isEmpty()) return;
        ItemStack single = in.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewFillTankFromContainer(single, tank, Integer.MAX_VALUE);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, outSlot, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.fillTankFromContainer(single, tank, Integer.MAX_VALUE);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) ItemSlotUtil.insert(inventory, outSlot, moved.container());
        in.shrink(1);
        inventory.setStackInSlot(inSlot, in.isEmpty() ? ItemStack.EMPTY : in);
    }

    private void unloadContainer(int inSlot, int outSlot, HbmFluidTank tank) {
        ItemStack in = inventory.getStackInSlot(inSlot);
        if (in.isEmpty() || tank.isEmpty()) return;
        ItemStack single = in.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewDrainTankToContainer(single, tank, Integer.MAX_VALUE);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, outSlot, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.drainTankToContainer(single, tank, Integer.MAX_VALUE);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) ItemSlotUtil.insert(inventory, outSlot, moved.container());
        in.shrink(1);
        inventory.setStackInSlot(inSlot, in.isEmpty() ? ItemStack.EMPTY : in);
    }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public IFluidHandler fluidHandler() { return tanks; }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return portConfig.view(side, inputs, outputs, tanks);
    }

    @Override public FluidSideMode fluidSideMode(Direction side) { return portConfig.mode(side); }

    @Override
    public boolean setFluidSideMode(Direction side, FluidSideMode mode) {
        portConfig.set(side, mode);
        dirty = true;
        return true;
    }

    @Override
    public @Nullable IFluidHandler fluidHandlerForPort(MachineHost be, BlockPos offset,
                                                       @Nullable Direction side) {
        List<Direction> localDirs = MachinePortDirections.of(MACHINE, offset);
        if (localDirs == null || localDirs.isEmpty()) return fluidHandler(side);
        BlockState state = be.getLevel().getBlockState(be.getBlockPos());
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
            : Direction.NORTH;
        Rotation rotation = MultiblockHelper.rotation(facing);
        List<Direction> worldDirs = new java.util.ArrayList<>(localDirs.size());
        for (Direction local : localDirs) worldDirs.add(rotation.rotate(local));
        return portConfig.viewForPorts(worldDirs, side, inputs, outputs, tanks);
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return portConfig.roleForPorts(MachinePortDirections.worldOf(be, MACHINE, offset), side,
            inputs, outputs, tanks);
    }

    @Override @Nullable public Fluid fluidType() { return oilInput.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return FluidIds.sourceFluids(); }

    /** Tanks behind this machine's fluid ports (分析/215 S3). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(oilInput, hydrogenInput, output1, output2);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new HydrotreaterMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        oilInput.writeTo(tag, "t0");
        hydrogenInput.writeTo(tag, "t1");
        output1.writeTo(tag, "t2");
        output2.writeTo(tag, "t3");
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        oilInput.readFrom(tag, "t0");
        hydrogenInput.readFrom(tag, "t1");
        if (hydrogenInput.getPressure() != HYDROGEN_PRESSURE) {
            hydrogenInput.setPressure(HYDROGEN_PRESSURE);
        }
        output1.readFrom(tag, "t2");
        output2.readFrom(tag, "t3");
        portConfig.load(tag);
    }

    /** Four-tank Forge view plus pressure-layer views for the HBM net. */
    private final class Tanks implements HbmFluidStorage, InternalFluidHandler {
        private final Pressure0 pressure0 = new Pressure0();

        @Override public int getTanks() { return 4; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return switch (tank) {
                case 0 -> oilInput.getFluidStack();
                case 1 -> hydrogenInput.getFluidStack();
                case 2 -> output1.getFluidStack();
                default -> output2.getFluidStack();
            };
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 0 ? OIL_CAPACITY : tank == 1 ? HYDROGEN_CAPACITY : OUTPUT_CAPACITY;
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 && oilInput.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            // Forge/pipes see pressure 0 only; pressurised hydrogen is HBM-net internal.
            return oilInput.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return drainOutputs(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return drainOutputs(maxDrain, action);
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public boolean acceptsPressure(int pressure) {
            return pressure == 0 || pressure == HYDROGEN_PRESSURE;
        }
        @Override public int pressureMask() {
            return (1 << 0) | (1 << HYDROGEN_PRESSURE);
        }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "hydrotreater"; }

        @Override
        public @Nullable IFluidHandler viewAtPressure(int pressure) {
            if (pressure == HYDROGEN_PRESSURE) return hydrogenInput;
            if (pressure == 0) return pressure0;
            return null;
        }

        @Override public int fillInternal(FluidStack resource, FluidAction action) {
            return pressure0.fillInternal(resource, action);
        }
        @Override public FluidStack drainInternal(FluidStack resource, FluidAction action) {
            return drainOutputs(resource, action);
        }
        @Override public FluidStack drainInternal(int maxDrain, FluidAction action) {
            return drainOutputs(maxDrain, action);
        }
    }

    /** Pressure-0 layer: oil input + both output tanks. */
    private final class Pressure0 implements HbmFluidStorage, InternalFluidHandler {
        @Override public int getTanks() { return 3; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? oilInput.getFluidStack()
                : tank == 1 ? output1.getFluidStack() : output2.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 0 ? OIL_CAPACITY : OUTPUT_CAPACITY;
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 && oilInput.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return oilInput.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return drainOutputs(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return drainOutputs(maxDrain, action);
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "hydrotreater"; }

        @Override public int fillInternal(FluidStack resource, FluidAction action) {
            return oilInput.fillInternal(resource, action);
        }
        @Override public FluidStack drainInternal(FluidStack resource, FluidAction action) {
            return drainOutputs(resource, action);
        }
        @Override public FluidStack drainInternal(int maxDrain, FluidAction action) {
            return drainOutputs(maxDrain, action);
        }
    }

    /** Input-only view for sides configured as INPUT; keeps both pressure layers. */
    private final class Inputs implements HbmFluidStorage, InternalFluidHandler {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? oilInput.getFluidStack() : hydrogenInput.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 0 ? OIL_CAPACITY : HYDROGEN_CAPACITY;
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 ? oilInput.isFluidValid(0, stack) : hydrogenInput.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            // Forge buckets: oil only (the old hydrogen slots were deprecated for this reason).
            return oilInput.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public boolean acceptsPressure(int pressure) {
            return pressure == 0 || pressure == HYDROGEN_PRESSURE;
        }
        @Override public int pressureMask() {
            return (1 << 0) | (1 << HYDROGEN_PRESSURE);
        }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "hydrotreater"; }

        @Override
        public @Nullable IFluidHandler viewAtPressure(int pressure) {
            if (pressure == HYDROGEN_PRESSURE) return hydrogenInput;
            if (pressure == 0) return oilInput;
            return null;
        }

        @Override public int fillInternal(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            Fluid incoming = FluidIds.canonical(resource.getFluid());
            if (hydrogenInput.getFluid() != null && incoming == hydrogenInput.getFluid()) {
                return hydrogenInput.fillInternal(resource, action);
            }
            return oilInput.fillInternal(resource, action);
        }
        @Override public FluidStack drainInternal(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public FluidStack drainInternal(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }

    /** Pressure-0 output-only view. */
    private final class Outputs implements HbmFluidStorage, InternalFluidHandler {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? output1.getFluidStack() : output2.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) { return OUTPUT_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return drainOutputs(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return drainOutputs(maxDrain, action);
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "hydrotreater"; }

        @Override public int fillInternal(FluidStack resource, FluidAction action) { return 0; }
        @Override public FluidStack drainInternal(FluidStack resource, FluidAction action) {
            return drainOutputs(resource, action);
        }
        @Override public FluidStack drainInternal(int maxDrain, FluidAction action) {
            return drainOutputs(maxDrain, action);
        }
    }

    private FluidStack drainOutputs(FluidStack resource, FluidAction action) {
        FluidStack drained = output1.drainInternal(resource, action);
        return drained.isEmpty() ? output2.drainInternal(resource, action) : drained;
    }

    private FluidStack drainOutputs(int maxDrain, FluidAction action) {
        FluidStack drained = output1.drainInternal(maxDrain, action);
        return drained.isEmpty() ? output2.drainInternal(maxDrain, action) : drained;
    }
}
