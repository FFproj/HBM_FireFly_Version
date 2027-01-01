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
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.InternalFluidHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.VacuumDistillMenu;
import org.ffp.hbm1201machine.common.recipe.VacuumDistillRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Vacuum distillation tower, ported from {@code TileEntityMachineVacuumDistill}: 1,000,000 FE
 * buffer, 10,000 FE per 100 mB input, pressure-2 oil input and four pressure-0 output tanks.
 * Recipes are data-driven ({@code hbm1201machine:vacuum_distill}).
 */
public final class VacuumDistillBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_vacuum_distill";
    public static final long MAX_POWER = 1_000_000L;
    public static final int POWER_PER_OP = 10_000;
    public static final int INPUT_PER_OP = 100;
    public static final int INPUT_CAPACITY = 64_000;
    public static final int OUTPUT_CAPACITY = 24_000;
    public static final int SLOT_COUNT = 12;
    public static final int BATTERY_SLOT = 0;
    public static final int INPUT_CANISTER_SLOT = 1;
    public static final int INPUT_CANISTER_OUT = 2;
    public static final int[] OUTPUT_IN_SLOTS = {3, 5, 7, 9};
    public static final int[] OUTPUT_OUT_SLOTS = {4, 6, 8, 10};
    public static final int FLUID_ID_SLOT = 11;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case 3, 5, 7, 9 -> stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case FLUID_ID_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT || slot == FLUID_ID_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Battery/identifier/container-in insert; filled containers out; canister in/out slots 1/2 are old-deprecated. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(BATTERY_SLOT, 3, 5, 7, 9, FLUID_ID_SLOT)
        .extractAllSides(4, 6, 8, 10)
        .build();

    private final HbmFluidTank input = new HbmFluidTank(null, INPUT_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank[] outputs = {
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT),
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT),
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT),
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT)
    };
    private final Tanks tanks = new Tanks();
    private final OutputsView outputView = new OutputsView();

    /** Per-world-face port mode, configured with the fluid configurator on a port part. */
    private final EnumMap<Direction, FluidSideMode> sides = new EnumMap<>(Direction.class);

    private boolean dirty;
    private boolean running;

    public VacuumDistillBehavior() {
        Fluid oil = fluid("oil");
        if (oil != null) input.setFluid(oil);
        input.setPressure(2);
        Fluid[] defaults = {fluid("heavyoil_vacuum"), fluid("reformate"), fluid("lightoil_vacuum"), fluid("sourgas")};
        for (int i = 0; i < outputs.length; i++) {
            if (defaults[i] != null) outputs[i].setFluid(defaults[i]);
        }
        for (Direction side : Direction.values()) sides.put(side, FluidSideMode.BOTH);
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank outputTank(int index) { return outputs[index]; }
    public boolean isRunning() { return running; }

    @Override
    public FluidSideMode fluidSideMode(Direction side) {
        return sides.getOrDefault(side, FluidSideMode.BOTH);
    }

    @Override
    public boolean setFluidSideMode(Direction side, FluidSideMode mode) {
        sides.put(side, mode == null ? FluidSideMode.BOTH : mode);
        dirty = true;
        return true;
    }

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
        if (level.getGameTime() % 10 == 0) unloadContainers();
        running = process(level, be);
        if (running) be.setChanged();
    }

    /** Identifier changes clear the input tank, matching old FluidTank#setType. */
    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (identifier.isEmpty() || !input.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null && input.getFluid() != selected) {
                input.setAmount(0);
                input.setFluid(selected);
                input.setPressure(2);
                dirty = true;
            }
        }
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    private boolean process(Level level, MachineHost be) {
        VacuumDistillRecipe recipe = VacuumDistillRecipe.find(level, input.getFluid());
        if (recipe == null) return false;

        List<FluidStack> products = recipe.outputs();
        for (int i = 0; i < products.size(); i++) {
            FluidStack product = products.get(i);
            HbmFluidTank tank = outputs[i];
            Fluid fluid = FluidIds.canonical(product.getFluid());
            if (tank.getFluid() != fluid) {
                if (!tank.isEmpty()) return false;
                tank.setFluid(fluid);
                dirty = true;
            }
            if (tank.getAmount() + product.getAmount() > tank.getCapacity()) return false;
        }

        if (input.getAmount() < recipe.inputAmount()) return false;
        if (be.getEnergyStoredLong() < recipe.energy()) return false;

        be.extractEnergyLong(recipe.energy());
        input.setAmount(input.getAmount() - recipe.inputAmount());
        for (int i = 0; i < products.size(); i++) {
            outputs[i].addInternal(products.get(i).getAmount());
        }
        return true;
    }

    /**
     * Fills empty containers from the four output tanks and moves them to the paired output
     * slots (old {@code unloadTank(3,4)} etc.). Runs throttled; a blocked slot leaves the tank
     * untouched. The pressure-2 input canister pair (slots 1/2) stays disabled, as in old HBM.
     */
    private void unloadContainers() {
        for (int i = 0; i < outputs.length; i++) {
            HbmFluidTank tank = outputs[i];
            if (tank.isEmpty()) continue;
            ItemStack in = inventory.getStackInSlot(OUTPUT_IN_SLOTS[i]);
            if (in.isEmpty()) continue;
            ItemStack single = in.copyWithCount(1);
            MachineItemInteractions.ContainerTransfer preview =
                MachineItemInteractions.previewDrainTankToContainer(single, tank, Integer.MAX_VALUE);
            if (!preview.moved()) continue;
            if (!ItemSlotUtil.canInsert(inventory, OUTPUT_OUT_SLOTS[i], preview.container())) continue;
            MachineItemInteractions.ContainerTransfer moved =
                MachineItemInteractions.drainTankToContainer(single, tank, Integer.MAX_VALUE);
            if (!moved.moved()) continue;
            if (!moved.container().isEmpty()) {
                ItemSlotUtil.insert(inventory, OUTPUT_OUT_SLOTS[i], moved.container());
            }
            in.shrink(1);
            inventory.setStackInSlot(OUTPUT_IN_SLOTS[i], in.isEmpty() ? ItemStack.EMPTY : in);
        }
    }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override @Nullable public IFluidHandler fluidHandler() { return tanks; }

    @Override
    public @Nullable IFluidHandler fluidHandler(Direction side) {
        // Old canConnect excluded the bottom face.
        return side == Direction.DOWN ? null : tanks;
    }

    /**
     * A corner port has two old directions (e.g. WEST+NORTH). A pipe on a non-port face gets
     * nothing; a face-mode query uses that single direction; the unsided net query combines both
     * directions, so a port is input-only only when both of its faces are input.
     */
    @Override
    public @Nullable IFluidHandler fluidHandlerForPort(MachineHost be, BlockPos offset,
                                                       @Nullable Direction side) {
        List<Direction> localDirs = MachinePortDirections.of(MACHINE, offset);
        if (localDirs == null || localDirs.isEmpty()) return tanks;

        BlockState state = be.getLevel().getBlockState(be.getBlockPos());
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
            : Direction.NORTH;
        Rotation rotation = MultiblockHelper.rotation(facing);

        boolean anyInput = false;
        boolean anyOutput = false;
        if (side != null) {
            boolean matched = false;
            for (Direction local : localDirs) {
                Direction world = rotation.rotate(local);
                if (world != side) continue;
                matched = true;
                FluidSideMode mode = fluidSideMode(world);
                anyInput |= mode == FluidSideMode.INPUT || mode == FluidSideMode.BOTH;
                anyOutput |= mode == FluidSideMode.OUTPUT || mode == FluidSideMode.BOTH;
            }
            if (!matched) return null; // pipe on a face the old port never exposed
        } else {
            for (Direction local : localDirs) {
                FluidSideMode mode = fluidSideMode(rotation.rotate(local));
                anyInput |= mode == FluidSideMode.INPUT || mode == FluidSideMode.BOTH;
                anyOutput |= mode == FluidSideMode.OUTPUT || mode == FluidSideMode.BOTH;
            }
        }
        if (!anyInput && !anyOutput) return null;
        if (anyInput && anyOutput) return tanks;
        return anyInput ? input : outputView;
    }

    @Override @Nullable public Fluid fluidType() { return input.getFluid(); }

    @Override
    public List<Fluid> fluidTypes() {
        return FluidIds.sourceFluids();
    }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input, outputs[0], outputs[1], outputs[2], outputs[3]);
    }

    /**
     * Explicit port role (分析/215 S4): transceiver tanks narrowed by the port's world faces'
     * INPUT/OUTPUT/NONE modes (the same faces {@link #fluidHandlerForPort} honours).
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return PortFluids.forFacePorts(PortFluids.roleOf(fluidTanks()),
            MachinePortDirections.worldOf(be, MACHINE, offset), side, sides);
    }

    /** Only this port's side of the machine joins its fluid graph (分析/215 S4). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new VacuumDistillMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        input.writeTo(tag, "input");
        outputs[0].writeTo(tag, "heavy");
        outputs[1].writeTo(tag, "reformate");
        outputs[2].writeTo(tag, "light");
        outputs[3].writeTo(tag, "gas");
        for (Direction side : Direction.values()) {
            tag.putString("side_" + side.getSerializedName(), fluidSideMode(side).name());
        }
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        input.readFrom(tag, "input");
        outputs[0].readFrom(tag, "heavy");
        outputs[1].readFrom(tag, "reformate");
        outputs[2].readFrom(tag, "light");
        outputs[3].readFrom(tag, "gas");
        input.setPressure(2);
        for (Direction side : Direction.values()) {
            String key = "side_" + side.getSerializedName();
            if (!tag.contains(key)) continue;
            try {
                sides.put(side, FluidSideMode.valueOf(tag.getString(key)));
            } catch (IllegalArgumentException ignored) {
                sides.put(side, FluidSideMode.BOTH);
            }
        }
    }

    /** Five-tank external view (outputs drain-only) plus pressure-layer views for the HBM net. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 5; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack() : outputs[tank - 1].getFluidStack();
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 0 ? INPUT_CAPACITY : OUTPUT_CAPACITY;
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return false;
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            // Pressure-2 input is internal-only; Forge callers see the pressure-0 output side.
            return 0;
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return drainOutputs(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return drainOutputs(maxDrain, action);
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public boolean acceptsPressure(int pressure) { return pressure == 0 || pressure == 2; }
        @Override public int pressureMask() { return (1 << 0) | (1 << 2); }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "vacuum_distill"; }

        @Override
        public @Nullable IFluidHandler viewAtPressure(int pressure) {
            if (pressure == 2) return input;
            if (pressure == 0) return outputView;
            return null;
        }
    }

    private FluidStack drainOutputs(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) return FluidStack.EMPTY;
        for (HbmFluidTank tank : outputs) {
            FluidStack drained = tank.drainInternal(resource, action);
            if (!drained.isEmpty()) return drained;
        }
        return FluidStack.EMPTY;
    }

    private FluidStack drainOutputs(int maxDrain, FluidAction action) {
        for (HbmFluidTank tank : outputs) {
            FluidStack drained = tank.drainInternal(maxDrain, action);
            if (!drained.isEmpty()) return drained;
        }
        return FluidStack.EMPTY;
    }

    /** Pressure-0 output-side handler used by the fluid network. */
    private final class OutputsView implements IFluidHandler, InternalFluidHandler {
        @Override public int getTanks() { return 4; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) { return outputs[tank].getFluidStack(); }
        @Override public int getTankCapacity(int tank) { return OUTPUT_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return drainOutputs(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return drainOutputs(maxDrain, action);
        }
        @Override public int fillInternal(FluidStack resource, FluidAction action) { return 0; }
        @Override public FluidStack drainInternal(FluidStack resource, FluidAction action) {
            return drainOutputs(resource, action);
        }
        @Override public FluidStack drainInternal(int maxDrain, FluidAction action) {
            return drainOutputs(maxDrain, action);
        }
    }
}
