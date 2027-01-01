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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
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
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.CokerMenu;
import org.ffp.hbm1201machine.common.recipe.CokerRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Coker, ported from {@code TileEntityMachineCoker}: no FE. It pulls heat from the block below
 * (25% diffusion), holds 100,000 TU, and turns 16,000 mB heavy oil (or another coker input) into
 * petroleum coke plus a fluid byproduct. Process time is 20,000 TU of progress.
 */
public final class CokerBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_coker";
    public static final int INPUT_CAPACITY = 16_000;
    public static final int BYPRODUCT_CAPACITY = 8_000;
    public static final int MAX_HEAT = 100_000;
    public static final int PROCESS_TIME = 20_000;
    public static final double DIFFUSION = 0.25D;
    public static final int SLOT_COUNT = 2;

    public static final int IDENTIFIER_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == IDENTIFIER_SLOT && stack.getItem() instanceof FluidIdentifierItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == IDENTIFIER_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(IDENTIFIER_SLOT)
        .extractAllSides(OUTPUT_SLOT)
        .build();

    private final HbmFluidTank input = new HbmFluidTank(null, INPUT_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank byproduct = new HbmFluidTank(null, BYPRODUCT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();
    private final Outputs outputView = new Outputs();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private int heat;
    private int progress;
    private boolean wasOn;
    private boolean dirty;

    public CokerBehavior() {
        // Keep both tanks generic. The old TE pre-typed the input tank to heavyoil, which made
        // every other coker fluid (oil, lightoil, diesel, biofuel, bitumen, …) impossible to pipe
        // or bucket in until the player found a fluid identifier. The first fluid now types the
        // tank; the identifier slot still overrides it while the tank is empty.
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank byproductTank() { return byproduct; }
    public int heat() { return heat; }
    public int progress() { return progress; }
    public boolean isRunning() { return wasOn; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        applyIdentifier();
        pullHeat(level, be);
        wasOn = process(level);
        // Old TileEntityMachineCoker: SOOT_PER_SECOND * 5 every 5 ticks while running.
        if (wasOn && level.getGameTime() % 5L == 0L) {
            PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.2F);
        }
        if (wasOn) be.setChanged();
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER_SLOT);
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

    private void pullHeat(Level level, MachineHost be) {
        BlockPos below = be.getBlockPos().below();
        if (level.isLoaded(below)) {
            BlockEntity neighbour = level.getBlockEntity(below);
            if (neighbour instanceof IHeatSource source) {
                int diff = source.getHeatStored() - heat;
                if (diff > 0) {
                    diff = (int) Math.ceil(diff * DIFFUSION);
                    diff = Math.min(diff, MAX_HEAT - heat);
                    source.useUpHeat(diff);
                    heat += diff;
                    if (heat > MAX_HEAT) heat = MAX_HEAT;
                    return;
                }
            }
        }
        heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
    }

    private boolean process(Level level) {
        CokerRecipe recipe = CokerRecipe.find(level, input.getFluid());
        if (recipe == null || !canProcess(recipe)) return false;
        int burn = heat / 100;
        if (burn <= 0) return false;
        heat -= burn;
        progress += burn;
        dirty = true;
        if (progress >= PROCESS_TIME) {
            progress -= PROCESS_TIME;
            if (!recipe.output().isEmpty()) {
                ItemSlotUtil.insert(inventory, OUTPUT_SLOT, recipe.output());
            }
            if (!recipe.byproduct().isEmpty()) {
                byproduct.addInternal(recipe.byproduct().getAmount());
            }
            input.setAmount(input.getAmount() - recipe.inputAmount());
        }
        return true;
    }

    private boolean canProcess(CokerRecipe recipe) {
        if (input.getAmount() < recipe.inputAmount()) return false;
        FluidStack by = recipe.byproduct();
        if (!by.isEmpty()) {
            Fluid fluid = FluidIds.canonical(by.getFluid());
            if (byproduct.getFluid() != fluid) {
                if (!byproduct.isEmpty()) return false;
                byproduct.setFluid(fluid);
                dirty = true;
            }
            if (byproduct.getAmount() + by.getAmount() > byproduct.getCapacity()) return false;
        }
        if (!recipe.output().isEmpty()) {
            ItemStack existing = inventory.getStackInSlot(OUTPUT_SLOT);
            if (!existing.isEmpty()) {
                if (!ItemStack.isSameItemSameTags(existing, recipe.output())) return false;
                if (existing.getCount() + recipe.output().getCount() > existing.getMaxStackSize()) return false;
            }
        }
        return true;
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
        return List.of(input, byproduct);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new CokerMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        input.writeTo(tag, "t0");
        byproduct.writeTo(tag, "t1");
        tag.putInt("progress", progress);
        tag.putInt("heat", heat);
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        input.readFrom(tag, "t0");
        byproduct.readFrom(tag, "t1");
        progress = Math.max(0, Math.min(PROCESS_TIME, tag.getInt("progress")));
        heat = Math.max(0, Math.min(MAX_HEAT, tag.getInt("heat")));
        portConfig.load(tag);
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack() : byproduct.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 0 ? INPUT_CAPACITY : BYPRODUCT_CAPACITY;
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 && input.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return input.fillInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return byproduct.drainInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return byproduct.drainInternal(maxDrain, action);
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "coker"; }
    }

    private final class Outputs implements IFluidHandler {
        @Override public int getTanks() { return 1; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) { return byproduct.getFluidStack(); }
        @Override public int getTankCapacity(int tank) { return BYPRODUCT_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return byproduct.drainInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return byproduct.drainInternal(maxDrain, action);
        }
    }
}
