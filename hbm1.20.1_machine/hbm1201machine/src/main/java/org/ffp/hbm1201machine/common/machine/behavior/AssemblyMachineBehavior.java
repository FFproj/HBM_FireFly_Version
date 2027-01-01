package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.api.recipe.ModuleSelection;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import com.fireflytech.core.common.util.StatusLines;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.AssemblyMachineMenu;
import org.ffp.hbm1201machine.common.recipe.AssemblyCatalogBuilder;
import org.ffp.hbm1201machine.common.recipe.AssemblyRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Assembly machine, ported from {@code TileEntityMachineAssemblyMachine}:
 * <ul>
 *   <li>3x3x3 multiblock (slices/ports already existed); 17 slots: 0 battery, 1 blueprint
 *       (reserved), 2-3 upgrades, 4-15 inputs (position-specific), 16 output;</li>
 *   <li>4,000 mB input and output tanks; power/duration from the recipe;</li>
 *   <li>SPEED / POWER / OVERDRIVE use the old formula:
 *       speed = 1 + SPEED/3 + OVERDRIVE,
 *       power = 1 - POWER*0.25 + SPEED + OVERDRIVE*10/3 (clamped at 0.25);</li>
 *   <li>old blueprint pools and auto-switch groups are replaced by a deterministic recipe list,
 *       auto-selection by the current inputs, and a GUI cycle button;</li>
 *   <li>ring + two arms use the descriptor's built-in hierarchy (OCSILLATE_ROT / OSCILLATE).</li>
 * </ul>
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-268). The old progress was a
 * {@code double} incremented by {@code 1 + SPEED/3 + OVERDRIVE}; to keep the tick maths exact the
 * base progress runs at a 3× fixed-point scale ({@code duration = recipe.duration*3},
 * {@code workPerTick = 3 + SPEED + 3*OVERDRIVE}) and the public/display accessors divide by 3.
 * Power dips pause (progress preserved); missing inputs/recipes/output space reset it, as before.
 */
public final class AssemblyMachineBehavior extends ProcessingMachineBehavior
    implements MachineRenderStateSource {

    public static final String MACHINE = "machine_assembly_machine";

    public static final int SLOT_COUNT = 17;
    public static final int BATTERY = 0;
    public static final int SCHEMATIC = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int INPUT_START = 4;
    public static final int INPUT_COUNT = 12;
    public static final int OUTPUT = 16;

    public static final int TANK_CAPACITY = 4_000;
    public static final int TANK_TIER = 2;
    /** Old {@code maxPower = recipe.power * 100}; the largest old recipe (250k FE/t) needs 25M. */
    public static final long MAX_POWER = 25_000_000L;

    public static final int STATUS_NO_RECIPE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_MISSING_INPUT = 2;
    public static final int STATUS_OUTPUT_BLOCKED = 3;
    public static final int STATUS_NO_ENERGY = 4;

    /** Fixed-point scale for the old double progress (thirds from SPEED). */
    private static final int PROGRESS_SCALE = 3;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == BATTERY) return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            if (slot == SCHEMATIC) return false; // reserved; blueprint pools are not ported
            if (slot == UPGRADE_A || slot == UPGRADE_B) {
                return stack.getItem() instanceof UpgradeItem;
            }
            if (slot >= INPUT_START && slot < INPUT_START + INPUT_COUNT) {
                // Modern behaviour: the input grid accepts anything. Auto-selection ignores
                // unrelated items; a locked recipe simply waits until its inputs are complete.
                return true;
            }
            return false;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY || slot == SCHEMATIC ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_START, INPUT_START + 1, INPUT_START + 2, INPUT_START + 3,
            INPUT_START + 4, INPUT_START + 5, INPUT_START + 6, INPUT_START + 7,
            INPUT_START + 8, INPUT_START + 9, INPUT_START + 10, INPUT_START + 11)
        .extractAllSides(INPUT_START, INPUT_START + 1, INPUT_START + 2, INPUT_START + 3,
            INPUT_START + 4, INPUT_START + 5, INPUT_START + 6, INPUT_START + 7,
            INPUT_START + 8, INPUT_START + 9, INPUT_START + 10, INPUT_START + 11,
            OUTPUT)
        .build();

    private final HbmFluidTank inputTank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank outputTank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    @Nullable private AssemblyRecipe recipe;
    @Nullable private String selectedRecipeId;
    @Nullable private RecipeManager recipeManager;
    private List<AssemblyRecipe> recipes = List.of();
    private List<Fluid> possibleFluids = List.of();
    private int recipeIndex;
    private int catalogRevision;
    private boolean autoSelected = true;
    private int lastFailure = STATUS_NO_RECIPE;
    private long activeUsage;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank() { return inputTank; }
    public HbmFluidTank outputTank() { return outputTank; }

    /** Display progress (base progress is stored at a 3× fixed-point scale). */
    @Override
    public int progress() {
        return Math.round(super.progress() / (float) PROGRESS_SCALE);
    }

    /** Display duration in recipe ticks. */
    @Override
    public int duration() {
        return super.duration() / PROGRESS_SCALE;
    }

    public boolean isRunning() { return status() == MachineStatus.WORKING; }

    /** Diagnostic state shown in the GUI: NO_RECIPE / RUNNING / MISSING_INPUT / ... */
    public int assemblyStatus() {
        return switch (status()) {
            case WORKING -> STATUS_RUNNING;
            case NO_ENERGY -> STATUS_NO_ENERGY;
            case NO_OUTPUT_SPACE -> STATUS_OUTPUT_BLOCKED;
            case NO_INPUT -> lastFailure;
            default -> lastFailure;
        };
    }

    public int recipeIndex() { return recipeIndex; }
    public int recipeCount() { return recipes.size(); }
    @Nullable public AssemblyRecipe selectedRecipe() { return recipe; }
    @Nullable public String selectedRecipeId() { return recipe == null ? null : recipe.getId().toString(); }

    public long usage() {
        if (recipe == null) return 0;
        return Math.max(1L, (long) (recipe.power() * powerMultiplier()));
    }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return 1;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        return activeUsage;
    }

    @Override
    protected int workPerTick(MachineHost host) {
        // 3 × (1 + SPEED/3 + OVERDRIVE) == 3 + SPEED + 3*OVERDRIVE, exact integer maths.
        return PROGRESS_SCALE
            + Math.min(3, upgradeLevel("SPEED"))
            + PROGRESS_SCALE * Math.min(3, upgradeLevel("OVERDRIVE"));
    }

    /** Old code preserved progress across a power dip (missing inputs still reset). */
    @Override
    protected boolean redstonePaused(MachineHost host) {
        return false;
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        Level level = host.getLevel();
        if (level == null) return false;

        if (recipe != null && autoSelected && !matches(recipe)) {
            recipe = null;
            selectedRecipeId = null;
            resetProgress();
        }
        ensureRecipe();

        if (recipe == null) {
            lastFailure = STATUS_NO_RECIPE;
            return false;
        }
        if (!matches(recipe)) {
            lastFailure = STATUS_MISSING_INPUT;
            return false;
        }
        setDuration(recipe.duration() * PROGRESS_SCALE);
        activeUsage = usage();
        return true;
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        return recipe != null && canFitOutputs(recipe);
    }

    @Override
    protected void finishProcess(MachineHost host) {
        if (recipe == null) return;
        consume(recipe);
        produce(recipe);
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
        dischargeBattery(be);
        super.serverTick(be);
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void refreshRecipes(Level level) {
        RecipeManager manager = level.getRecipeManager();
        if (recipeManager == manager) return;
        recipeManager = manager;
        recipes = AssemblyRecipe.findAll(level);
        // Deterministic order so the client can resolve the same index for the GUI preview.
        recipes.sort(java.util.Comparator.comparing(recipe -> recipe.getId().toString()));
        catalogRevision++;
        List<Fluid> found = collectFluids(recipes);
        List<Fluid> all = new ArrayList<>(found);
        for (Fluid fluid : legacyFluids()) {
            if (!all.contains(fluid)) all.add(fluid);
        }
        possibleFluids = List.copyOf(all);
        if (recipes.isEmpty()) {
            recipe = null;
            recipeIndex = 0;
            return;
        }
        if (selectedRecipeId != null) {
            for (int i = 0; i < recipes.size(); i++) {
                if (recipes.get(i).getId().toString().equals(selectedRecipeId)) {
                    recipe = recipes.get(i);
                    recipeIndex = i;
                    return;
                }
            }
            // A locked recipe disappeared after /reload: fall back to Auto.
            if (!autoSelected) {
                autoSelected = true;
                selectedRecipeId = null;
                recipe = null;
                resetProgress();
                dirty = true;
            }
        }
        if (recipe != null) {
            for (int i = 0; i < recipes.size(); i++) {
                if (recipes.get(i) == recipe) {
                    recipeIndex = i;
                    return;
                }
            }
            recipe = null;
            resetProgress();
        }
    }

    private void ensureRecipe() {
        if (recipe != null) return;
        for (int i = 0; i < recipes.size(); i++) {
            AssemblyRecipe candidate = recipes.get(i);
            if (tankCompatible(candidate) && matches(candidate) && canFitOutputs(candidate)) {
                select(i, candidate, true);
                return;
            }
        }
    }

    private void select(int index, AssemblyRecipe next, boolean auto) {
        boolean changed = recipe == null || !recipe.getId().equals(next.getId());
        recipe = next;
        recipeIndex = index;
        selectedRecipeId = next.getId().toString();
        autoSelected = auto;
        if (changed) resetProgress();
        applyTankTypes(next);
        dirty = true;
    }

    // --- recipe catalog / selection (shared core widgets + packets) ---------------------------

    /** Server-side directory for the client recipe panel; opened once per screen. */
    public RecipeCatalog catalog(Level level) {
        refreshRecipes(level);
        return AssemblyCatalogBuilder.build(recipes, catalogRevision);
    }

    public ModuleSelection selection() {
        if (autoSelected || selectedRecipeId == null) {
            return new ModuleSelection(0, RecipeSelectionMode.FIRST_MATCH, null);
        }
        ResourceLocation id = ResourceLocation.tryParse(selectedRecipeId);
        return new ModuleSelection(0, id == null ? RecipeSelectionMode.FIRST_MATCH
            : RecipeSelectionMode.LOCKED, id);
    }

    /** Lock a concrete recipe from the selection panel. */
    public boolean selectRecipe(@Nullable ResourceLocation id) {
        if (id == null) return false;
        for (int i = 0; i < recipes.size(); i++) {
            AssemblyRecipe candidate = recipes.get(i);
            if (candidate.getId().equals(id)) {
                select(i, candidate, false);
                return true;
            }
        }
        return false;
    }

    /** Release the lock and go back to first-match selection. */
    public boolean selectAuto() {
        autoSelected = true;
        selectedRecipeId = null;
        recipe = null;
        resetProgress();
        dirty = true;
        return true;
    }

    /** GUI recipe button: walk the deterministic list, skipping recipes whose tanks don't fit. */
    public boolean cycleRecipe() {
        if (recipes.isEmpty()) return false;
        int next = (recipeIndex + 1) % recipes.size();
        for (int attempt = 0; attempt < recipes.size(); attempt++) {
            AssemblyRecipe candidate = recipes.get(next);
            if (tankCompatible(candidate)) {
                select(next, candidate, false);
                return true;
            }
            next = (next + 1) % recipes.size();
        }
        select(next, recipes.get(next), false);
        return true;
    }

    /** Whether the current tank contents can hold this recipe's fluids. */
    private boolean tankCompatible(AssemblyRecipe candidate) {
        AssemblyRecipe.FluidSpec in = candidate.fluidInput();
        if (in != null && !inputTank.isEmpty()
            && FluidIds.canonical(inputTank.getFluid()) != FluidIds.canonical(in.fluid())) {
            return false;
        }
        AssemblyRecipe.FluidSpec out = candidate.fluidOutput();
        return out == null || outputTank.isEmpty()
            || FluidIds.canonical(outputTank.getFluid()) == FluidIds.canonical(out.fluid());
    }

    /** Type the empty tanks for the selected recipe (old ModuleMachineBase.setupTanks). */
    private void applyTankTypes(AssemblyRecipe candidate) {
        AssemblyRecipe.FluidSpec in = candidate.fluidInput();
        if (in != null && inputTank.isEmpty()) inputTank.setFluid(in.fluid());
        AssemblyRecipe.FluidSpec out = candidate.fluidOutput();
        if (out != null && outputTank.isEmpty()) outputTank.setFluid(out.fluid());
    }

    private boolean matches(AssemblyRecipe candidate) {
        List<ItemStack> slots = new ArrayList<>(INPUT_COUNT);
        for (int i = 0; i < INPUT_COUNT; i++) slots.add(inventory.getStackInSlot(INPUT_START + i));
        if (!candidate.matchesInputs(slots)) return false;
        AssemblyRecipe.FluidSpec in = candidate.fluidInput();
        if (in != null) {
            if (inputTank.getAmount() < in.amount()) return false;
            if (inputTank.isEmpty()
                || FluidIds.canonical(inputTank.getFluid()) != FluidIds.canonical(in.fluid())) {
                return false;
            }
        }
        return true;
    }

    private boolean canFitOutputs(AssemblyRecipe candidate) {
        ItemStack result = candidate.output();
        if (result.isEmpty()) return false;
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (!output.isEmpty()) {
            if (!ItemStack.isSameItemSameTags(output, result)) return false;
            if (output.getCount() + result.getCount() > output.getMaxStackSize()) return false;
        }
        AssemblyRecipe.FluidSpec out = candidate.fluidOutput();
        if (out != null) {
            if (!outputTank.isEmpty()
                && FluidIds.canonical(outputTank.getFluid()) != FluidIds.canonical(out.fluid())) {
                return false;
            }
            if (outputTank.getAmount() + out.amount() > outputTank.getCapacity()) return false;
        }
        return true;
    }

    private void consume(AssemblyRecipe candidate) {
        List<ItemStack> slots = new ArrayList<>(INPUT_COUNT);
        for (int i = 0; i < INPUT_COUNT; i++) slots.add(inventory.getStackInSlot(INPUT_START + i));
        int[] taken = candidate.takeCounts(slots);
        if (taken == null) return; // canProcess matched a moment ago; keep the items if it changed
        for (int i = 0; i < taken.length; i++) {
            if (taken[i] <= 0) continue;
            int slot = INPUT_START + i;
            ItemStack stack = inventory.getStackInSlot(slot);
            stack.shrink(taken[i]);
            inventory.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        AssemblyRecipe.FluidSpec in = candidate.fluidInput();
        if (in != null) inputTank.setAmount(inputTank.getAmount() - in.amount());
        dirty = true;
    }

    private void produce(AssemblyRecipe candidate) {
        ItemStack result = candidate.output();
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            inventory.setStackInSlot(OUTPUT, result);
        } else {
            output.grow(result.getCount());
            inventory.setStackInSlot(OUTPUT, output);
        }
        AssemblyRecipe.FluidSpec out = candidate.fluidOutput();
        if (out != null) {
            if (FluidIds.canonical(outputTank.getFluid()) != FluidIds.canonical(out.fluid())) {
                outputTank.setFluid(out.fluid());
            }
            outputTank.addInternal(out.amount());
        }
        dirty = true;
    }

    private double powerMultiplier() {
        return Math.max(0.25D,
            1.0D - Math.min(3, upgradeLevel("POWER")) * 0.25D
                + Math.min(3, upgradeLevel("SPEED"))
                + Math.min(3, upgradeLevel("OVERDRIVE")) * 10.0D / 3.0D);
    }

    private int upgradeLevel(String type) {
        UpgradeType upgradeType = UpgradeType.byName(type);
        if (upgradeType == null) return 0;
        return MachineUpgrades.level(inventory, new int[]{UPGRADE_A, UPGRADE_B}, upgradeType);
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 1_000_000) > 0) {
            inventory.setStackInSlot(BATTERY, stack);
        }
    }

    private static List<Fluid> collectFluids(List<AssemblyRecipe> recipes) {
        List<Fluid> fluids = new ArrayList<>();
        for (AssemblyRecipe recipe : recipes) {
            if (recipe.fluidInput() != null && !fluids.contains(recipe.fluidInput().fluid())) {
                fluids.add(recipe.fluidInput().fluid());
            }
            if (recipe.fluidOutput() != null && !fluids.contains(recipe.fluidOutput().fluid())) {
                fluids.add(recipe.fluidOutput().fluid());
            }
        }
        return List.copyOf(fluids);
    }

    /**
     * Fluids the old assembly recipe set uses. Seeded fluid recipes are still missing (their old
     * outputs are not ported), so without this list the eight ports would register no fluid graph
     * at all. Add an id here when a new assembly recipe introduces a fluid.
     */
    private static volatile List<Fluid> legacyFluidsCache;

    private static List<Fluid> legacyFluids() {
        List<Fluid> cached = legacyFluidsCache;
        if (cached != null) return cached;
        String[] ids = {
            "minecraft:water", "steam", "sulfuric_acid", "lubricant", "unsaturateds",
            "perfluoromethyl", "perfluoromethyl_cold", "solvent", "xenon", "deuterium",
            "chlorine", "phosgene", "mustardgas"
        };
        List<Fluid> result = new ArrayList<>(ids.length);
        for (String id : ids) {
            ResourceLocation key = id.contains(":")
                ? ResourceLocation.tryParse(id)
                : new ResourceLocation("hbm1201resource", id);
            Fluid fluid = key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
            if (fluid != null && !result.contains(fluid)) result.add(fluid);
        }
        cached = List.copyOf(result);
        legacyFluidsCache = cached;
        return cached;
    }

    // --- MachineBehavior ---

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override public IFluidHandler fluidHandler(Direction side) { return tanks; }
    @Override public Fluid fluidType() { return inputTank.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return possibleFluids; }

    private List<HbmFluidTank> fluidTanks() {
        return List.of(inputTank, outputTank);
    }

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return PortFluids.roleOf(fluidTanks());
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), possibleFluids);
    }

    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new AssemblyMachineMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        inputTank.writeTo(tag, "in");
        outputTank.writeTo(tag, "out");
        // Legacy root keys kept for old saves and external tools (display scale).
        tag.putDouble("progress", super.progress() / (double) PROGRESS_SCALE);
        tag.putInt("status", assemblyStatus());
        tag.putBoolean("autoRecipe", autoSelected);
        if (selectedRecipeId != null) tag.putString("recipe", selectedRecipeId);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        inputTank.readFrom(tag, "in");
        outputTank.readFrom(tag, "out");
        selectedRecipeId = tag.contains("recipe") ? tag.getString("recipe") : null;
        autoSelected = tag.getBoolean("autoRecipe");
        recipe = null;
        recipeManager = null;
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress((int) Math.round(tag.getDouble("progress") * PROGRESS_SCALE));
        }
    }

    // --- MachineRenderStateSource -------------------------------------------------------------

    @Override public boolean renderWorking() { return status() == MachineStatus.WORKING; }
    @Override public int renderProgress() { return progress(); }
    @Override public int renderDuration() { return duration(); }

    // --- GUI state (base uses the 3× internal scale) ------------------------------------------

    @Override public int guiProgress() { return progress(); }
    @Override public int guiDuration(MachineHost host) { return Math.max(1, duration()); }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(
            StatusLines.progress("Progress", progress(), Math.max(1, duration())),
            "§7Status: §f" + status().name());
    }

    /** Two-tank external view: fill goes to the input tank, drain comes from the output tank. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? inputTank.getFluidStack() : outputTank.getFluidStack();
        }

        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            if (tank != 0) return false;
            if (recipe != null) {
                return recipe.fluidInput() != null
                    && FluidIds.canonical(recipe.fluidInput().fluid())
                        == FluidIds.canonical(stack.getFluid());
            }
            return true;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            if (recipe != null && recipe.fluidInput() != null
                && FluidIds.canonical(recipe.fluidInput().fluid())
                    != FluidIds.canonical(resource.getFluid())) {
                return 0;
            }
            if (inputTank.isEmpty()) {
                if (action.execute()) inputTank.setFluid(resource.getFluid());
                int amount = Math.min(resource.getAmount(), inputTank.getCapacity());
                if (action.execute()) inputTank.addInternal(amount);
                return amount;
            }
            if (FluidIds.canonical(inputTank.getFluid()) != FluidIds.canonical(resource.getFluid())) {
                return 0;
            }
            return inputTank.fill(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return FluidStack.EMPTY;
            if (outputTank.isEmpty()
                || FluidIds.canonical(outputTank.getFluid()) != FluidIds.canonical(resource.getFluid())) {
                return FluidStack.EMPTY;
            }
            return outputTank.drain(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return outputTank.drain(maxDrain, action);
        }

        @Override public int getTier() { return TANK_TIER; }
    }
}
