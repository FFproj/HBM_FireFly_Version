package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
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
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.ElectrolyserMenu;
import org.ffp.hbm1201machine.common.menu.ElectrolyserMetalMenu;
import org.ffp.hbm1201machine.common.recipe.ElectrolysisRecipe;
import org.ffp.hbm1201machine.common.recipe.ElectrolyserMetalRecipe;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.material.CrucibleUtil;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Electrolyser, ported from {@code TileEntityElectrolyser}: 20,000,000 FE, 10,000 FE per
 * operation.
 *
 * <p>Two modes share one block entity and run simultaneously, like the old TE:</p>
 * <ul>
 *   <li><b>fluid</b> — water/heavy water/etc. into two fluid outputs plus solid byproducts;</li>
 *   <li><b>metal</b> — one crystal + 100 mB nitric acid per operation into two molten material
 *       stacks (capped at 16 blocks' worth each) that are poured out to crucibles/basins on the
 *       front and back faces.</li>
 * </ul>
 * Old slots: 0 battery, 1-2 upgrades, 3-4 fluid id, 5-10 fluid IO, 11-13 fluid byproducts,
 * 14 metal input, 15-20 metal byproducts.
 */
public final class ElectrolyserBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_electrolyser";
    public static final long MAX_POWER = 20_000_000L;
    public static final int USAGE_BASE = 10_000;
    public static final int USAGE_METAL_BASE = 10_000;
    public static final int TANK_CAPACITY = 16_000;
    public static final int SLOT_COUNT = 21;

    public static final int BATTERY_SLOT = 0;
    public static final int UPGRADE_A = 1;
    public static final int UPGRADE_B = 2;
    public static final int FLUID_ID_SLOT = 3;
    public static final int ID_SPARE_SLOT = 4;
    public static final int INPUT_CANISTER_SLOT = 5;
    public static final int INPUT_CANISTER_OUT = 6;
    public static final int OUT1_CANISTER_SLOT = 7;
    public static final int OUT1_CANISTER_OUT = 8;
    public static final int OUT2_CANISTER_SLOT = 9;
    public static final int OUT2_CANISTER_OUT = 10;
    public static final int BYPRODUCT_SLOT = 11;
    public static final int BYPRODUCT_SLOTS = 3;

    public static final int METAL_INPUT_SLOT = 14;
    public static final int METAL_BYPRODUCT_SLOT = 15;
    public static final int METAL_BYPRODUCT_SLOTS = 6;

    /** Old {@code processOreTime} default and {@code tanks[3]} consumption per operation. */
    public static final int METAL_DURATION_BASE = 600;
    public static final int ACID_PER_OPERATION = 100;

    /** Old {@code maxMaterial = MaterialShapes.BLOCK.q(16)}. */
    public static final int MAX_MATERIAL = MaterialShape.BLOCK.q(16);

    public static final int MODE_FLUID = 0;
    public static final int MODE_METAL = 1;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case UPGRADE_A, UPGRADE_B -> stack.getItem() instanceof UpgradeItem;
                case FLUID_ID_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                case INPUT_CANISTER_SLOT, OUT1_CANISTER_SLOT, OUT2_CANISTER_SLOT ->
                    stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                // The metal input accepts anything: the recipe lookup needs a level, and a stack
                // without a recipe simply never processes (old rejected it in isItemValidForSlot).
                case METAL_INPUT_SLOT -> true;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT || slot == FLUID_ID_SLOT
                || slot == UPGRADE_A || slot == UPGRADE_B || slot == METAL_INPUT_SLOT ? 1 : 64;
        }

        @Override
        public void setSize(int size) {
            // Old saves and command-built tags carry 14 slots; the handler must always keep the
            // full 21 so the metal slots (14-20) stay addressable.
            super.setSize(SLOT_COUNT);
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(BATTERY_SLOT, UPGRADE_A, UPGRADE_B, FLUID_ID_SLOT,
            INPUT_CANISTER_SLOT, OUT1_CANISTER_SLOT, OUT2_CANISTER_SLOT, METAL_INPUT_SLOT)
        .extractAllSides(ID_SPARE_SLOT, INPUT_CANISTER_OUT, OUT1_CANISTER_OUT,
            OUT2_CANISTER_OUT, BYPRODUCT_SLOT, BYPRODUCT_SLOT + 1, BYPRODUCT_SLOT + 2,
            METAL_BYPRODUCT_SLOT, METAL_BYPRODUCT_SLOT + 1, METAL_BYPRODUCT_SLOT + 2,
            METAL_BYPRODUCT_SLOT + 3, METAL_BYPRODUCT_SLOT + 4, METAL_BYPRODUCT_SLOT + 5)
        .build();

    private final HbmFluidTank input = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank output1 = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final HbmFluidTank output2 = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    /** Old {@code tanks[3]}: nitric acid, consumed by the metal mode. */
    private final HbmFluidTank acid = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final Tanks tanks = new Tanks();
    private final Inputs inputs = new Inputs();
    private final Outputs outputs = new Outputs();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private int progress;
    private int duration = 20;
    private int usage = USAGE_BASE;
    private int progressMetal;
    private int durationMetal = METAL_DURATION_BASE;
    private int usageMetal = USAGE_METAL_BASE;
    private boolean running;
    private boolean runningMetal;
    private boolean dirty;

    /** Old {@code lastSelectedGUI}: 0 = fluid, 1 = metal. Decides which menu opens. */
    private int mode = MODE_FLUID;
    /** Old {@code leftStack} / {@code rightStack}: molten output buffers, poured out each tick. */
    @Nullable private MaterialStack leftStack;
    @Nullable private MaterialStack rightStack;

    public ElectrolyserBehavior() {
        // The resource module deliberately does not register hbm1201resource:water (ModFluids
        // skips water/lava). ForgeRegistries returns EMPTY for an unknown id, which would lock the
        // generic tank to EMPTY and reject every water fill — use the vanilla fluid directly.
        input.setFluid(Fluids.WATER);
        output1.setFluid(fluid("hydrogen"));
        output2.setFluid(fluid("oxygen"));
        acid.setFluid(fluid("nitric_acid"));
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank output1Tank() { return output1; }
    public HbmFluidTank output2Tank() { return output2; }
    public HbmFluidTank acidTank() { return acid; }
    public int progress() { return progress; }
    public int duration() { return duration; }
    public int usage() { return usage; }
    public int progressMetal() { return progressMetal; }
    public int durationMetal() { return durationMetal; }
    public int usageMetal() { return usageMetal; }
    public boolean isRunning() { return running; }
    public boolean isRunningMetal() { return runningMetal; }
    public int mode() { return mode; }
    public void setMode(int mode) {
        this.mode = mode == MODE_METAL ? MODE_METAL : MODE_FLUID;
        dirty = true;
    }
    @Nullable public MaterialStack leftStack() {
        return leftStack == null ? null : leftStack.copy();
    }
    @Nullable public MaterialStack rightStack() {
        return rightStack == null ? null : rightStack.copy();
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

        int speed = upgradeLevel("SPEED");
        int powerSave = upgradeLevel("POWER");
        int overdrive = upgradeLevel("OVERDRIVE");
        usage = Math.max(1, USAGE_BASE - USAGE_BASE * powerSave / 4 + USAGE_BASE * speed);
        ElectrolysisRecipe recipe = ElectrolysisRecipe.find(level, input.getFluid());
        int baseDuration = recipe == null ? 20 : recipe.duration();
        int speedDelta = speed - Math.min(powerSave, 1);
        duration = (int) Math.ceil(baseDuration * Math.max(1.0F - 0.25F * speedDelta, 0.2F));
        int cycles = Math.min(1 + overdrive * 2, 7);

        running = false;
        for (int i = 0; i < cycles; i++) {
            if (!canProcess(recipe, be)) break;
            progress++;
            be.extractEnergyLong(usage);
            running = true;
            if (progress >= duration) {
                progress = 0;
                process(recipe);
                dirty = true;
            }
        }

        // Metal mode runs alongside the fluid mode, like the old TE (both were always ticked).
        usageMetal = Math.max(1,
            USAGE_METAL_BASE - USAGE_METAL_BASE * powerSave / 4 + USAGE_METAL_BASE * speed);
        ElectrolyserMetalRecipe metalRecipe =
            ElectrolyserMetalRecipe.find(level, inventory.getStackInSlot(METAL_INPUT_SLOT));
        durationMetal = (int) Math.ceil(
            METAL_DURATION_BASE * Math.max(1.0F - 0.25F * speedDelta, 0.2F));

        runningMetal = false;
        for (int i = 0; i < cycles; i++) {
            if (!canProcessMetal(metalRecipe, be)) break;
            progressMetal++;
            be.extractEnergyLong(usageMetal);
            runningMetal = true;
            if (progressMetal >= durationMetal) {
                progressMetal = 0;
                processMetal(metalRecipe);
                dirty = true;
            }
        }

        // Old pour ran every tick, independent of power/progress.
        pourStacks(level, be, cycles, speed);

        if (running || runningMetal) be.setChanged();
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (identifier.isEmpty() || !input.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null && input.getFluid() != selected) {
                input.setAmount(0);
                input.setFluid(selected);
                progress = 0;
                dirty = true;
            }
        }
    }

    private boolean canProcess(@Nullable ElectrolysisRecipe recipe, MachineHost be) {
        if (recipe == null) return false;
        if (be.getEnergyStoredLong() < usage) return false;
        if (input.getAmount() < recipe.inputAmount()) return false;

        if (!recipe.output1().isEmpty() && !ensureOutput(output1, recipe.output1())) return false;
        if (!recipe.output2().isEmpty() && !ensureOutput(output2, recipe.output2())) return false;

        List<ItemStack> byproducts = recipe.byproducts();
        for (int i = 0; i < byproducts.size() && i < BYPRODUCT_SLOTS; i++) {
            if (!ItemSlotUtil.canInsert(inventory, BYPRODUCT_SLOT + i, byproducts.get(i))) return false;
        }
        return true;
    }

    private boolean ensureOutput(HbmFluidTank tank, FluidStack product) {
        Fluid fluid = FluidIds.canonical(product.getFluid());
        if (tank.getFluid() != fluid) {
            if (!tank.isEmpty()) return false;
            tank.setFluid(fluid);
            dirty = true;
        }
        return tank.getAmount() + product.getAmount() <= tank.getCapacity();
    }

    private void process(ElectrolysisRecipe recipe) {
        input.setAmount(input.getAmount() - recipe.inputAmount());
        if (!recipe.output1().isEmpty()) output1.addInternal(recipe.output1().getAmount());
        if (!recipe.output2().isEmpty()) output2.addInternal(recipe.output2().getAmount());
        List<ItemStack> byproducts = recipe.byproducts();
        for (int i = 0; i < byproducts.size() && i < BYPRODUCT_SLOTS; i++) {
            ItemSlotUtil.insert(inventory, BYPRODUCT_SLOT + i, byproducts.get(i));
        }
    }

    private boolean canProcessMetal(@Nullable ElectrolyserMetalRecipe recipe, MachineHost be) {
        if (recipe == null) return false;
        if (be.getEnergyStoredLong() < usageMetal) return false;
        if (acid.getAmount() < ACID_PER_OPERATION) return false;

        MaterialStack out1 = recipe.output1();
        if (leftStack != null && out1 != null) {
            if (!leftStack.matches(out1.material())) return false;
            if (leftStack.amount() + out1.amount() > MAX_MATERIAL) return false;
        }
        MaterialStack out2 = recipe.output2();
        if (rightStack != null && out2 != null) {
            if (!rightStack.matches(out2.material())) return false;
            if (rightStack.amount() + out2.amount() > MAX_MATERIAL) return false;
        }

        List<ItemStack> byproducts = recipe.byproducts();
        for (int i = 0; i < byproducts.size() && i < METAL_BYPRODUCT_SLOTS; i++) {
            if (!ItemSlotUtil.canInsert(inventory, METAL_BYPRODUCT_SLOT + i, byproducts.get(i))) {
                return false;
            }
        }
        return true;
    }

    private void processMetal(ElectrolyserMetalRecipe recipe) {
        ItemStack inputStack = inventory.getStackInSlot(METAL_INPUT_SLOT);
        if (inputStack.isEmpty()) return;

        MaterialStack out1 = recipe.output1();
        if (out1 != null) {
            if (leftStack == null) {
                leftStack = out1.copy();
            } else {
                leftStack.setAmount(leftStack.amount() + out1.amount());
            }
        }
        MaterialStack out2 = recipe.output2();
        if (out2 != null) {
            if (rightStack == null) {
                rightStack = out2.copy();
            } else {
                rightStack.setAmount(rightStack.amount() + out2.amount());
            }
        }

        List<ItemStack> byproducts = recipe.byproducts();
        for (int i = 0; i < byproducts.size() && i < METAL_BYPRODUCT_SLOTS; i++) {
            ItemSlotUtil.insert(inventory, METAL_BYPRODUCT_SLOT + i, byproducts.get(i));
        }

        acid.setAmount(acid.getAmount() - ACID_PER_OPERATION);
        inputStack.shrink(1);
        inventory.setStackInSlot(METAL_INPUT_SLOT,
            inputStack.isEmpty() ? ItemStack.EMPTY : inputStack);
    }

    private int pourParticleTicks;

    /**
     * Old pour: {@code 5.875} blocks in front of the core at {@code y + 2}, straight down 6.
     * The left buffer pours toward {@code facing.getOpposite()} and the right one toward
     * {@code facing}; the per-tick amount scales with overdrive cycles and speed upgrades.
     */
    private void pourStacks(Level level, MachineHost be, int cycles, int speed) {
        if (leftStack == null && rightStack == null) return;
        BlockState state = level.getBlockState(be.getBlockPos());
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
            : Direction.NORTH;
        int quanta = MaterialShape.NUGGET.q(3) * Math.max(cycles * speed, 1);

        if (leftStack != null) {
            pour(level, be.getBlockPos(), facing.getOpposite(), leftStack, quanta);
            if (leftStack.isEmpty()) leftStack = null;
        }
        if (rightStack != null) {
            pour(level, be.getBlockPos(), facing, rightStack, quanta);
            if (rightStack.isEmpty()) rightStack = null;
        }
    }

    private void pour(Level level, BlockPos pos, Direction dir, MaterialStack stack, int quanta) {
        Vec3 start = new Vec3(
            pos.getX() + 0.5D + dir.getStepX() * 5.875D,
            pos.getY() + 2.0D,
            pos.getZ() + 0.5D + dir.getStepZ() * 5.875D);
        CrucibleUtil.PourTarget target = CrucibleUtil.getPouringTarget(level, start, 6.0D);
        if (target.acceptor() == null) return;

        int before = stack.amount();
        CrucibleUtil.pourFullStack(level, start, 6.0D, true, List.of(stack), quanta);
        if (stack.amount() == before) return;

        // Old HBM sent a "foundry" stream particle; the port approximates it with lava sparks
        // at the impact every other tick, like the crucible.
        if (level instanceof ServerLevel server && target.hit() != null
            && ++pourParticleTicks % 2 == 0) {
            Vec3 hit = target.hit().getLocation();
            server.sendParticles(ParticleTypes.LAVA, hit.x, hit.y + 0.05D, hit.z,
                1, 0.05D, 0.0D, 0.05D, 0.0D);
        }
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

    private void unloadContainers() {
        loadContainer(INPUT_CANISTER_SLOT, INPUT_CANISTER_OUT, input);
        unloadContainer(OUT1_CANISTER_SLOT, OUT1_CANISTER_OUT, output1);
        unloadContainer(OUT2_CANISTER_SLOT, OUT2_CANISTER_OUT, output2);
    }

    private void loadContainer(int inSlot, int outSlot, HbmFluidTank tank) {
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

    @Override @Nullable public Fluid fluidType() { return input.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return FluidIds.sourceFluids(); }

    /** Tanks behind this machine's fluid ports (分析/215 S3). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input, output1, output2, acid);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        // Separate returns: a reference-typed ternary here breaks the dev verifier
        // (AnalyzerException / VerifyError "Bad return type").
        MachineBlockEntity machine = (MachineBlockEntity) be;
        if (mode == MODE_METAL) {
            return new ElectrolyserMetalMenu(windowId, inv, machine);
        }
        return new ElectrolyserMenu(windowId, inv, machine);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        input.writeTo(tag, "t0");
        output1.writeTo(tag, "t1");
        output2.writeTo(tag, "t2");
        acid.writeTo(tag, "t3");
        tag.putInt("progress", progress);
        tag.putInt("progressMetal", progressMetal);
        tag.putInt("mode", mode);
        if (leftStack != null) tag.put("leftStack", leftStack.save());
        if (rightStack != null) tag.put("rightStack", rightStack.save());
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        input.readFrom(tag, "t0");
        output1.readFrom(tag, "t1");
        output2.readFrom(tag, "t2");
        acid.readFrom(tag, "t3");
        // Migrate saves from the build where fluid("water") resolved to EMPTY and locked t0.
        if (input.getFluid() == null || input.getFluid() == Fluids.EMPTY) {
            input.setFluid(Fluids.WATER);
        }
        if (output1.getFluid() == null) output1.setFluid(fluid("hydrogen"));
        if (output2.getFluid() == null) output2.setFluid(fluid("oxygen"));
        if (acid.getFluid() == null) acid.setFluid(fluid("nitric_acid"));
        progress = Math.max(0, tag.getInt("progress"));
        progressMetal = Math.max(0, tag.getInt("progressMetal"));
        mode = tag.getInt("mode") == MODE_METAL ? MODE_METAL : MODE_FLUID;
        leftStack = tag.contains("leftStack") ? MaterialStack.load(tag.getCompound("leftStack")) : null;
        rightStack = tag.contains("rightStack") ? MaterialStack.load(tag.getCompound("rightStack")) : null;
        portConfig.load(tag);
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 4; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack()
                : tank == 1 ? output1.getFluidStack()
                : tank == 2 ? output2.getFluidStack() : acid.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return (tank == 0 || tank == 3) && (tank == 0
                ? input.isFluidValid(0, stack) : acid.isFluidValid(0, stack));
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            // Old tanks[3] only ever held nitric acid; any other fluid goes to the water tank.
            if (acid.getFluid() == resource.getFluid()) return acid.fillInternal(resource, action);
            return input.fillInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack drained = output1.drainInternal(resource, action);
            return drained.isEmpty() ? output2.drainInternal(resource, action) : drained;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack drained = output1.drainInternal(maxDrain, action);
            return drained.isEmpty() ? output2.drainInternal(maxDrain, action) : drained;
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "electrolyser"; }
    }

    private final class Inputs implements IFluidHandler {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack() : acid.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 ? input.isFluidValid(0, stack) : acid.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (acid.getFluid() == resource.getFluid()) return acid.fillInternal(resource, action);
            return input.fillInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) { return FluidStack.EMPTY; }
    }

    private final class Outputs implements IFluidHandler {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? output1.getFluidStack() : output2.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack drained = output1.drainInternal(resource, action);
            return drained.isEmpty() ? output2.drainInternal(resource, action) : drained;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack drained = output1.drainInternal(maxDrain, action);
            return drained.isEmpty() ? output2.drainInternal(maxDrain, action) : drained;
        }
    }
}
