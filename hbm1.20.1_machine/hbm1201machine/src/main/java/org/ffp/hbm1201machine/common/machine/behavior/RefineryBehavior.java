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
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.RefineryMenu;
import org.ffp.hbm1201machine.common.recipe.RefineryRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Oil refinery, ported from {@code TileEntityMachineRefinery}: 1,000 FE buffer, 5 FE per 100 mB
 * operation, HOTOIL/HOTCRACKOIL inputs, four fluid outputs and a solid byproduct every ten
 * operations. The old explosion/fire behavior is intentionally not ported in this first pass.
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-270): the old machine had no progress
 * bar and completed one operation per tick. That maps to {@code duration=1} + {@code workPerTick=1}
 * with the recipe's per-operation energy; the base loop owns energy and status while this class
 * keeps recipe lookup, output-tank typing, the sulfur counter and container unloading.
 */
public final class RefineryBehavior extends ProcessingMachineBehavior {

    public static final String MACHINE = "machine_refinery";
    public static final long MAX_POWER = 1_000L;
    public static final int POWER_PER_OP = 5;
    public static final int INPUT_PER_OP = 100;
    public static final int INPUT_CAPACITY = 64_000;
    public static final int OUTPUT_CAPACITY = 24_000;
    public static final int SLOT_COUNT = 13;

    public static final int BATTERY_SLOT = 0;
    public static final int INPUT_CANISTER_SLOT = 1;
    public static final int INPUT_CANISTER_OUT = 2;
    public static final int[] OUTPUT_IN_SLOTS = {3, 5, 7, 9};
    public static final int[] OUTPUT_OUT_SLOTS = {4, 6, 8, 10};
    public static final int SOLID_SLOT = 11;
    public static final int FLUID_ID_SLOT = 12;
    public static final int SOLID_PER = 10;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case INPUT_CANISTER_SLOT, 3, 5, 7, 9 ->
                    stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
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

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(BATTERY_SLOT, INPUT_CANISTER_SLOT, 3, 5, 7, 9, FLUID_ID_SLOT)
        .extractAllSides(INPUT_CANISTER_OUT, 4, 6, 8, 10, SOLID_SLOT)
        .build();

    private final HbmFluidTank input = new HbmFluidTank(null, INPUT_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank[] outputs = {
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT),
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT),
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT),
        new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT)
    };
    private final Tanks tanks = new Tanks();
    private final Outputs outputView = new Outputs();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private int sulfur;
    @Nullable private RefineryRecipe activeRecipe;
    private long activeEnergy;
    private boolean dirty;

    public RefineryBehavior() {
        setDuration(1);
        Fluid hot = fluid("hotoil");
        if (hot != null) input.setFluid(hot);
        Fluid[] defaults = {fluid("heavyoil"), fluid("naphtha"), fluid("lightoil"), fluid("petroleum")};
        for (int i = 0; i < outputs.length; i++) {
            if (defaults[i] != null) outputs[i].setFluid(defaults[i]);
        }
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank outputTank(int index) { return outputs[index]; }
    public int sulfur() { return sulfur; }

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
        return activeEnergy;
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
        RefineryRecipe recipe = RefineryRecipe.find(level, input.getFluid());
        if (recipe == null) {
            activeRecipe = null;
            return false;
        }

        List<FluidStack> products = recipe.outputs();
        for (int i = 0; i < products.size(); i++) {
            FluidStack product = products.get(i);
            Fluid fluid = FluidIds.canonical(product.getFluid());
            HbmFluidTank tank = outputs[i];
            if (tank.getFluid() != fluid) {
                if (!tank.isEmpty()) {
                    activeRecipe = null;
                    return false;
                }
                tank.setFluid(fluid);
                dirty = true;
            }
            if (tank.getAmount() + product.getAmount() > tank.getCapacity()) {
                activeRecipe = null;
                return false;
            }
        }

        if (input.getAmount() < recipe.inputAmount()) {
            activeRecipe = null;
            return false;
        }
        activeRecipe = recipe;
        activeEnergy = recipe.energy();
        return true;
    }

    @Override
    protected void finishProcess(MachineHost host) {
        if (activeRecipe == null) return;
        List<FluidStack> products = activeRecipe.outputs();
        input.setAmount(input.getAmount() - activeRecipe.inputAmount());
        for (int i = 0; i < products.size(); i++) outputs[i].addInternal(products.get(i).getAmount());
        sulfur++;
        if (sulfur >= SOLID_PER) {
            ItemStack solid = activeRecipe.solid();
            if (solid.isEmpty()) {
                sulfur = 0;
            } else if (ItemSlotUtil.insert(inventory, SOLID_SLOT, solid)) {
                sulfur = 0;
            }
        }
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
        // Old TileEntityMachineRefinery: SOOT_PER_SECOND * 5 every second while working.
        if (status() == MachineStatus.WORKING && level.getGameTime() % 20L == 0L) {
            PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.2F);
        }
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

    /** Input container (slot 1 -> tank) and four output container pairs. */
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
        return List.of(input, outputs[0], outputs[1], outputs[2], outputs[3]);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new RefineryMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        input.writeTo(tag, "input");
        outputs[0].writeTo(tag, "heavy");
        outputs[1].writeTo(tag, "naphtha");
        outputs[2].writeTo(tag, "light");
        outputs[3].writeTo(tag, "petroleum");
        tag.putInt("sulfur", sulfur);
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        input.readFrom(tag, "input");
        outputs[0].readFrom(tag, "heavy");
        outputs[1].readFrom(tag, "naphtha");
        outputs[2].readFrom(tag, "light");
        outputs[3].readFrom(tag, "petroleum");
        sulfur = Math.max(0, Math.min(SOLID_PER, tag.getInt("sulfur")));
        portConfig.load(tag);
        activeRecipe = null;
        if (tag.contains("processing")) super.load(tag, be);
    }

    /** Five-tank external view (input fill, outputs drain). */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 5; }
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
        @Override public String name() { return "refinery"; }
    }

    private final class Outputs implements IFluidHandler {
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
