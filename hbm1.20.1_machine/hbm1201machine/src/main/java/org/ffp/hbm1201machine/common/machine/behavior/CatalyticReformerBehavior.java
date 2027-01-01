package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortConfig;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.CatalyticReformerMenu;
import org.ffp.hbm1201machine.common.recipe.ReformingRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Catalytic reformer, ported from {@code TileEntityMachineCatalyticReformer}: 1,000,000 FE buffer,
 * 20,000 FE per 100 mB operation, three fluid outputs, 11 slots (battery, input/output containers,
 * fluid identifier, catalytic converter). Requires the catalytic converter in slot 10.
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-270): the old machine had no progress
 * bar and completed one operation per tick. That maps to {@code duration=1} + {@code workPerTick=1}
 * with a constant {@link #POWER_PER_OP} cost; the base loop then owns energy and status while
 * this class keeps recipe lookup, output-tank typing and container unloading.
 */
public final class CatalyticReformerBehavior extends ProcessingMachineBehavior {

    public static final String MACHINE = "machine_catalytic_reformer";
    public static final long MAX_POWER = 1_000_000L;
    public static final int POWER_PER_OP = 20_000;
    public static final int INPUT_CAPACITY = 64_000;
    public static final int OUTPUT_CAPACITY = 24_000;
    public static final int SLOT_COUNT = 11;

    public static final int BATTERY_SLOT = 0;
    public static final int INPUT_CANISTER_SLOT = 1;
    public static final int INPUT_CANISTER_OUT = 2;
    public static final int[] OUTPUT_IN_SLOTS = {3, 5, 7};
    public static final int[] OUTPUT_OUT_SLOTS = {4, 6, 8};
    public static final int FLUID_ID_SLOT = 9;
    public static final int CATALYST_SLOT = 10;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case INPUT_CANISTER_SLOT, 3, 5, 7 ->
                    stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case FLUID_ID_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                case CATALYST_SLOT -> isCatalyst(stack);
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
        .insertAllSides(BATTERY_SLOT, INPUT_CANISTER_SLOT, 3, 5, 7, FLUID_ID_SLOT, CATALYST_SLOT)
        .extractAllSides(INPUT_CANISTER_OUT, 4, 6, 8)
        .build();

    private final HbmFluidTank input = new HbmFluidTank(null, INPUT_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank[] outputs = {
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT),
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT),
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT)
    };
    private final Tanks tanks = new Tanks();
    private final Outputs outputView = new Outputs();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    @Nullable private ReformingRecipe activeRecipe;
    private boolean dirty;

    public CatalyticReformerBehavior() {
        setDuration(1);
        input.setFluid(fluid("naphtha"));
        Fluid[] defaults = {fluid("reformate"), fluid("petroleum"), fluid("hydrogen")};
        for (int i = 0; i < outputs.length; i++) outputs[i].setFluid(defaults[i]);
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank outputTank(int index) { return outputs[index]; }

    public boolean isRunning() {
        return status() == MachineStatus.WORKING;
    }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return 1;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        return POWER_PER_OP;
    }

    /** Old machine never reacted to redstone. */
    @Override
    protected boolean redstonePaused(MachineHost host) {
        return false;
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        Level level = host.getLevel();
        if (level == null) return false;
        ReformingRecipe recipe = ReformingRecipe.find(level, input.getFluid());
        if (recipe == null) {
            activeRecipe = null;
            return false;
        }

        FluidStack[] products = {recipe.output1(), recipe.output2(), recipe.output3()};
        for (int i = 0; i < products.length; i++) {
            Fluid fluid = FluidIds.canonical(products[i].getFluid());
            HbmFluidTank tank = outputs[i];
            if (tank.getFluid() != fluid) {
                if (!tank.isEmpty()) {
                    activeRecipe = null;
                    return false;
                }
                tank.setFluid(fluid);
                dirty = true;
            }
            if (tank.getAmount() + products[i].getAmount() > tank.getCapacity()) {
                activeRecipe = null;
                return false;
            }
        }

        if (input.getAmount() < recipe.inputAmount()) {
            activeRecipe = null;
            return false;
        }
        if (!hasCatalyst()) {
            activeRecipe = null;
            return false;
        }
        activeRecipe = recipe;
        return true;
    }

    @Override
    protected void finishProcess(MachineHost host) {
        if (activeRecipe == null) return;
        FluidStack[] products = {activeRecipe.output1(), activeRecipe.output2(), activeRecipe.output3()};
        input.setAmount(input.getAmount() - activeRecipe.inputAmount());
        for (int i = 0; i < products.length; i++) outputs[i].addInternal(products[i].getAmount());
        activeRecipe = null;
        dirty = true;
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
        super.serverTick(be);
        if (level.getGameTime() % 10 == 0) unloadContainers();
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (identifier.isEmpty() || !input.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null && input.getFluid() != selected) {
                input.setAmount(0);
                input.setFluid(selected);
                dirty = true;
            }
        }
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 1_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    private boolean hasCatalyst() {
        return isCatalyst(inventory.getStackInSlot(CATALYST_SLOT));
    }

    public static boolean isCatalyst(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item catalyst = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm1201resource", "catalytic_converter"));
        return catalyst != null && stack.is(catalyst);
    }

    /** Input container (slot 1 -> tank) and three output container pairs. */
    private void unloadContainers() {
        loadInputContainer();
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

    private void loadInputContainer() {
        ItemStack in = inventory.getStackInSlot(INPUT_CANISTER_SLOT);
        if (in.isEmpty()) return;
        ItemStack single = in.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewFillTankFromContainer(single, input, Integer.MAX_VALUE);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, INPUT_CANISTER_OUT, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.fillTankFromContainer(single, input, Integer.MAX_VALUE);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) {
            ItemSlotUtil.insert(inventory, INPUT_CANISTER_OUT, moved.container());
        }
        in.shrink(1);
        inventory.setStackInSlot(INPUT_CANISTER_SLOT, in.isEmpty() ? ItemStack.EMPTY : in);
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
        return portConfig.view(side, input, outputView, tanks);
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
        return portConfig.viewForPorts(worldDirs, side, input, outputView, tanks);
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return portConfig.roleForPorts(MachinePortDirections.worldOf(be, MACHINE, offset), side,
            input, outputView, tanks);
    }

    @Override @Nullable public Fluid fluidType() { return input.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return FluidIds.sourceFluids(); }

    /** Tanks behind this machine's fluid ports (分析/215 S3). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input, outputs[0], outputs[1], outputs[2]);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new CatalyticReformerMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        input.writeTo(tag, "input");
        outputs[0].writeTo(tag, "o1");
        outputs[1].writeTo(tag, "o2");
        outputs[2].writeTo(tag, "o3");
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        input.readFrom(tag, "input");
        outputs[0].readFrom(tag, "o1");
        outputs[1].readFrom(tag, "o2");
        outputs[2].readFrom(tag, "o3");
        portConfig.load(tag);
        activeRecipe = null;
        if (tag.contains("processing")) super.load(tag, be);
    }

    /** Four-tank external view (input fill, outputs drain). */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 4; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack() : outputs[tank - 1].getFluidStack();
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 0 ? INPUT_CAPACITY : OUTPUT_CAPACITY;
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 && input.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return input.fillInternal(resource, action);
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
        @Override public String name() { return "catalytic_reformer"; }
    }

    private final class Outputs implements IFluidHandler {
        @Override public int getTanks() { return 3; }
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
}
