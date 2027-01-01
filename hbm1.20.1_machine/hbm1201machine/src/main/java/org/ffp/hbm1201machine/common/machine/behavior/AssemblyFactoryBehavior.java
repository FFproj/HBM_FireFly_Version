package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.AssemblyFactoryMenu;
import org.ffp.hbm1201machine.common.recipe.AssemblyRecipe;
import org.ffp.hbm1201machine.common.recipe.AssemblyRecipe.FluidSpec;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Assembly factory, ported from {@code TileEntityMachineAssemblyFactory}:
 * <ul>
 *   <li>60 slots: 0 battery, 1-3 upgrades, then four 14-slot modules
 *       (schematic, 12 inputs, output);</li>
 *   <li>four independent assembly modules using the shared
 *       {@code hbm1201machine:assembly_machine} recipes (old AssemblyMachineRecipes);</li>
 *   <li>four 8,000 mB input/output tank pairs plus the 4,000 mB water/LPS coolant loop;</li>
 *   <li>old formulas with the factory's ×2: speed and power are both doubled for every module;
 *       each working module consumes 100 mB water and produces 100 mB spent steam per tick;</li>
 *   <li>all 16 {@code TilePortShapes.purex} cells carry power + fluid (BOTH).</li>
 * </ul>
 *
 * <p>Deviations: blueprint pools/recipe selection are replaced by deterministic auto-selection
 * (same as the single assembly machine); tank sizes are static instead of the old dynamic
 * {@code max(fill, recipe.fill*2, 4000)} (8,000 covers every seed recipe); the old BER arm
 * animation is not ported.
 */
public final class AssemblyFactoryBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_assembly_factory";

    public static final int BATTERY = 0;
    public static final int UPGRADE_A = 1;
    public static final int UPGRADE_B = 2;
    public static final int UPGRADE_C = 3;
    public static final int MODULES = 4;
    public static final int MODULE_SLOTS = 14;
    public static final int INPUT_COUNT = 12;
    public static final int SLOT_COUNT = 60;

    public static final int TANK_CAPACITY = 8_000;
    public static final int COOLANT_CAPACITY = 4_000;
    public static final int TANK_TIER = 2;
    public static final long CAPACITY = 25_000_000L;
    public static final int COOLANT_PER_TICK = 100;

    public static int moduleBase(int module) {
        return 4 + module * MODULE_SLOTS;
    }

    public static int schematicSlot(int module) {
        return moduleBase(module);
    }

    public static int inputStart(int module) {
        return moduleBase(module) + 1;
    }

    public static int outputSlot(int module) {
        return moduleBase(module) + 13;
    }

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == BATTERY) return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            if (slot >= UPGRADE_A && slot <= UPGRADE_C) return stack.getItem() instanceof UpgradeItem;
            for (int module = 0; module < MODULES; module++) {
                int start = inputStart(module);
                if (slot >= start && slot < start + INPUT_COUNT) return true;
            }
            return false;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Old accessible slots: the four 12-input blocks and the four outputs. */
    private final SidedItemHandler sided = buildSided();

    private SidedItemHandler buildSided() {
        SidedItemHandler.Builder builder = SidedItemHandler.builder(inventory);
        int[] inputs = new int[MODULES * INPUT_COUNT];
        int[] outputs = new int[MODULES];
        for (int module = 0; module < MODULES; module++) {
            int start = inputStart(module);
            for (int i = 0; i < INPUT_COUNT; i++) inputs[module * INPUT_COUNT + i] = start + i;
            outputs[module] = outputSlot(module);
        }
        return builder
            .insertAllSides(inputs)
            .extractAllSides(outputs)
            .build();
    }

    private final HbmFluidTank[] inputTanks = new HbmFluidTank[MODULES];
    private final HbmFluidTank[] outputTanks = new HbmFluidTank[MODULES];
    private final HbmFluidTank water =
        new HbmFluidTank(Fluids.WATER, COOLANT_CAPACITY, TANK_TIER, HbmFluidTank.Mode.INPUT);
    // Typed lazily: a fixed type resolved in the field initializer can be null while the fluid
    // registry is still warming up, leaving a typeless tank that never persists its content.
    private final HbmFluidTank lps =
        new HbmFluidTank(null, COOLANT_CAPACITY, TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private final ModuleState[] modules = new ModuleState[MODULES];
    private List<AssemblyRecipe> recipes = List.of();
    @Nullable
    private RecipeManager recipeManager;
    private boolean dirty;

    public AssemblyFactoryBehavior() {
        for (int i = 0; i < MODULES; i++) {
            inputTanks[i] = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.INPUT);
            outputTanks[i] = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.OUTPUT);
            modules[i] = new ModuleState();
        }
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank(int module) { return inputTanks[module]; }
    public HbmFluidTank outputTank(int module) { return outputTanks[module]; }
    public HbmFluidTank waterTank() { return water; }
    public HbmFluidTank lpsTank() { return lps; }
    public int progress(int module) { return modules[module].progress; }
    public int duration(int module) { return Math.max(1, modules[module].duration); }
    public boolean isWorking(int module) { return modules[module].working; }
    public boolean canCool() {
        return water.getAmount() >= COOLANT_PER_TICK
            && lps.getAmount() <= lps.getCapacity() - COOLANT_PER_TICK;
    }

    private static final class ModuleState {
        int progress;
        int duration = 1;
        long usage;
        boolean working;
        @Nullable AssemblyRecipe recipe;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        refreshRecipes(level);
        ensureCoolantTypes();
        dischargeBattery(be);

        int speed = upgradeLevel(UpgradeType.SPEED);
        int powerSaving = upgradeLevel(UpgradeType.POWER);
        int overdrive = upgradeLevel(UpgradeType.OVERDRIVE);
        double speedFactor = 2.0D
            * (1.0D + Math.min(3, speed) / 3.0D + Math.min(3, overdrive));
        double powerFactor = 2.0D * Math.max(0.25D,
            1.0D - Math.min(3, powerSaving) * 0.25D + Math.min(3, speed)
                + Math.min(3, overdrive) * 10.0D / 3.0D);

        boolean coolant = canCool();
        for (int module = 0; module < MODULES; module++) {
            ModuleState state = modules[module];
            state.working = false;
            if (!coolant) {
                state.progress = 0;
                continue;
            }
            AssemblyRecipe recipe = ensureRecipe(level, module);
            if (recipe == null || !matches(module, recipe) || !outputFits(module, recipe)) {
                state.progress = 0;
                continue;
            }
            long cost = Math.max(1L, Math.round(recipe.power() * powerFactor));
            if (be.getEnergyStoredLong() < cost) {
                state.progress = 0;
                continue;
            }
            be.extractEnergyLong(cost);
            state.usage = cost;
            state.duration = Math.max(1, (int) Math.ceil(recipe.duration() / speedFactor));
            state.working = true;
            state.progress++;
            water.setAmount(Math.max(0, water.getAmount() - COOLANT_PER_TICK));
            lps.setAmount(Math.min(lps.getCapacity(), lps.getAmount() + COOLANT_PER_TICK));
            if (state.progress >= state.duration) {
                state.progress = 0;
                finish(module, recipe);
            }
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void ensureCoolantTypes() {
        if (lps.getFluid() == null) {
            lps.setFluid(FluidIds.byName("hbm1201resource:spentsteam"));
        }
    }

    private void refreshRecipes(Level level) {
        RecipeManager manager = level.getRecipeManager();
        if (recipeManager == manager) return;
        recipeManager = manager;
        List<AssemblyRecipe> found = AssemblyRecipe.findAll(level);
        found.sort(Comparator.comparing(recipe -> recipe.getId().toString()));
        recipes = found;
    }

    @Nullable
    private AssemblyRecipe ensureRecipe(Level level, int module) {
        ModuleState state = modules[module];
        if (state.recipe != null && matches(module, state.recipe)) return state.recipe;
        state.recipe = null;
        List<ItemStack> slots = inputSlots(module);
        for (AssemblyRecipe candidate : recipes) {
            if (!candidate.matchesInputs(slots)) continue;
            if (!hasFluid(module, candidate)) continue;
            state.recipe = candidate;
            applyTankTypes(module, candidate);
            return candidate;
        }
        return null;
    }

    private boolean matches(int module, AssemblyRecipe recipe) {
        if (!recipe.matchesInputs(inputSlots(module))) return false;
        return hasFluid(module, recipe);
    }

    private boolean hasFluid(int module, AssemblyRecipe recipe) {
        FluidSpec in = recipe.fluidInput();
        if (in == null) return true;
        HbmFluidTank tank = inputTanks[module];
        return tank.getFluid() == in.fluid() && tank.getAmount() >= in.amount();
    }

    private void applyTankTypes(int module, AssemblyRecipe recipe) {
        FluidSpec in = recipe.fluidInput();
        if (in != null && inputTanks[module].isEmpty()) inputTanks[module].setFluid(in.fluid());
        FluidSpec out = recipe.fluidOutput();
        if (out != null && outputTanks[module].isEmpty()) outputTanks[module].setFluid(out.fluid());
    }

    private boolean outputFits(int module, AssemblyRecipe recipe) {
        ItemStack result = recipe.output();
        if (result.isEmpty()) return false;
        ItemStack existing = inventory.getStackInSlot(outputSlot(module));
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameTags(existing, result)) return false;
            if (existing.getCount() + result.getCount() > existing.getMaxStackSize()) return false;
        }
        FluidSpec out = recipe.fluidOutput();
        if (out != null) {
            HbmFluidTank tank = outputTanks[module];
            if (tank.getFluid() != out.fluid() && tank.getAmount() > 0) return false;
            if (tank.getAmount() + out.amount() > tank.getCapacity()) return false;
        }
        return true;
    }

    private void finish(int module, AssemblyRecipe recipe) {
        List<ItemStack> slots = inputSlots(module);
        int[] taken = recipe.takeCounts(slots);
        if (taken == null) return;
        for (int i = 0; i < taken.length; i++) {
            if (taken[i] <= 0) continue;
            int slot = inputStart(module) + i;
            ItemStack stack = inventory.getStackInSlot(slot);
            stack.shrink(taken[i]);
            inventory.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        FluidSpec in = recipe.fluidInput();
        if (in != null) {
            inputTanks[module].setAmount(Math.max(0, inputTanks[module].getAmount() - in.amount()));
        }
        ItemStack result = recipe.output();
        ItemStack existing = inventory.getStackInSlot(outputSlot(module));
        if (existing.isEmpty()) {
            inventory.setStackInSlot(outputSlot(module), result);
        } else {
            existing.grow(result.getCount());
            inventory.setStackInSlot(outputSlot(module), existing);
        }
        FluidSpec out = recipe.fluidOutput();
        if (out != null) {
            HbmFluidTank tank = outputTanks[module];
            if (tank.getFluid() != out.fluid()) {
                tank.setAmount(0);
                tank.setFluid(out.fluid());
            }
            tank.setAmount(tank.getAmount() + out.amount());
        }
        dirty = true;
    }

    private List<ItemStack> inputSlots(int module) {
        List<ItemStack> slots = new ArrayList<>(INPUT_COUNT);
        int start = inputStart(module);
        for (int i = 0; i < INPUT_COUNT; i++) slots.add(inventory.getStackInSlot(start + i));
        return slots;
    }

    private int upgradeLevel(UpgradeType type) {
        return MachineUpgrades.level(inventory,
            new int[]{UPGRADE_A, UPGRADE_B, UPGRADE_C}, type);
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 1_000_000) > 0) {
            inventory.setStackInSlot(BATTERY, stack);
        }
    }

    // --- status -----------------------------------------------------------------------------

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(6);
        lines.add("§bPower: §f" + be.getEnergyStoredLong() + " / " + CAPACITY + " FE");
        lines.add("§7Water: §f" + water.getAmount() + " mB §7LPS: §f" + lps.getAmount() + " mB");
        for (int i = 0; i < MODULES; i++) {
            ModuleState s = modules[i];
            lines.add("§7Module " + (i + 1) + ": §f" + s.progress + " / " + Math.max(1, s.duration)
                + (s.working ? " §aRUNNING" : " §8IDLE"));
        }
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        for (ModuleState state : modules) {
            if (state.working) return MachineStatusLine.of(MachineStatus.WORKING);
        }
        if (!canCool()) return MachineStatusLine.of(MachineStatus.NO_FLUID);
        return MachineStatusLine.of(MachineStatus.IDLE);
    }

    // --- fluid / item interfaces -------------------------------------------------------------

    @Override
    public IFluidHandler fluidHandler() {
        return tanks;
    }

    @Override
    @Nullable
    public Fluid fluidType() {
        return inputTanks[0].getFluid();
    }

    @Override
    public List<Fluid> fluidTypes() {
        return FluidIds.sourceFluids();
    }

    /** Old getPowerPorts + getFluidPorts: every purex cell is power + fluid. */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.BOTH;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        List<HbmFluidTank> all = new ArrayList<>(MODULES * 2 + 2);
        for (int i = 0; i < MODULES; i++) {
            all.add(inputTanks[i]);
            all.add(outputTanks[i]);
        }
        all.add(water);
        all.add(lps);
        return PortFluids.forPort(FluidPortRole.BOTH, all, fluidTypes());
    }

    @Override
    public IItemHandler itemHandler() {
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
        return new AssemblyFactoryMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        for (int i = 0; i < MODULES; i++) {
            inputTanks[i].writeTo(tag, "i" + i);
            outputTanks[i].writeTo(tag, "o" + i);
            tag.putInt("prog" + i, modules[i].progress);
            tag.putInt("dur" + i, modules[i].duration);
        }
        water.writeTo(tag, "w");
        lps.writeTo(tag, "s");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        for (int i = 0; i < MODULES; i++) {
            inputTanks[i].readFrom(tag, "i" + i);
            outputTanks[i].readFrom(tag, "o" + i);
            modules[i].progress = Math.max(0, tag.getInt("prog" + i));
            modules[i].duration = Math.max(1, tag.getInt("dur" + i));
            modules[i].recipe = null;
        }
        water.readFrom(tag, "w");
        lps.readFrom(tag, "s");
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return MODULES * 2 + 2; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            if (index < MODULES) return inputTanks[index].getFluidStack();
            if (index < MODULES * 2) return outputTanks[index - MODULES].getFluidStack();
            return index == MODULES * 2 ? water.getFluidStack() : lps.getFluidStack();
        }
        @Override public int getTankCapacity(int index) {
            return index < MODULES * 2 ? TANK_CAPACITY : COOLANT_CAPACITY;
        }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            if (index < MODULES) return true;
            return index == MODULES * 2;
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            Fluid incoming = FluidIds.canonical(resource.getFluid());
            if (incoming == Fluids.WATER) return water.fill(resource, action);
            for (int i = 0; i < MODULES; i++) {
                HbmFluidTank tank = inputTanks[i];
                if (tank.getFluid() == null || tank.getFluid() == incoming) {
                    int filled = tank.fill(resource, action);
                    if (filled > 0 || action == FluidAction.SIMULATE) return filled;
                }
            }
            return 0;
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            for (int i = 0; i < MODULES; i++) {
                FluidStack drained = outputTanks[i].drainInternal(resource, action);
                if (!drained.isEmpty()) return drained;
            }
            return lps.drainInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            for (int i = 0; i < MODULES; i++) {
                FluidStack drained = outputTanks[i].drainInternal(maxDrain, action);
                if (!drained.isEmpty()) return drained;
            }
            return lps.drainInternal(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public com.fireflytech.core.api.fluid.FluidPriority getPriority() {
            return com.fireflytech.core.api.fluid.FluidPriority.NORMAL;
        }
        @Override public String name() { return "assembly_factory"; }
    }
}
