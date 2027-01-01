package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;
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
import org.ffp.hbm1201machine.common.menu.ChemicalPlantMenu;
import org.ffp.hbm1201machine.common.recipe.ChemicalPlantCatalogBuilder;
import org.ffp.hbm1201machine.common.recipe.ChemicalPlantRecipe;
import org.ffp.hbm1201machine.common.recipe.ChemplantInputMatcher;
import org.ffp.hbm1201resource.common.fluid.ResourceFluidType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Chemical plant (A4-4a), ported from {@code TileEntityMachineChemicalPlant}: 3 item inputs,
 * 3 fluid inputs, 3 item outputs and 3 fluid outputs sharing one processing module. Recipes are
 * data-driven ({@code hbm1201machine:chemical_plant}); the old blueprint pool gating is replaced
 * by a deterministic recipe list plus the GUI cycle button.
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-269). The old progress was a
 * {@code double} incremented by {@code 1 + SPEED/3 + OVERDRIVE}; the base progress runs at a 3×
 * fixed-point scale ({@code duration = recipe.duration*3},
 * {@code workPerTick = 3 + SPEED + 3*OVERDRIVE}) and display accessors divide by 3.
 * Unlike AssemblyMachine, the old code reset progress on a power dip, so
 * {@code resetProgressOnNoEnergy=true}.
 */
public final class ChemicalPlantBehavior extends ProcessingMachineBehavior
    implements MachineRenderStateSource {

    public static final String MACHINE = "machine_chemical_plant";

    public static final int SLOT_COUNT = 22;
    public static final int BATTERY_SLOT = 0;
    public static final int BLUEPRINT_SLOT = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int ITEM_IN = 4;
    public static final int ITEM_OUT = 7;

    public static final int TANK_COUNT = 3;
    public static final int TANK_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 1_000_000L;

    /** Fixed-point scale for the old double progress (thirds from SPEED). */
    private static final int PROGRESS_SCALE = 3;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == BATTERY_SLOT) {
                return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
            if (slot == BLUEPRINT_SLOT) return false; // reserved; pooled blueprints are not ported
            if (slot == UPGRADE_A || slot == UPGRADE_B) {
                return stack.getItem() instanceof UpgradeItem;
            }
            if (slot >= ITEM_IN && slot < ITEM_IN + 3) {
                ChemicalPlantRecipe selected = ChemicalPlantBehavior.this.recipe;
                if (selected == null) return true;
                // Inputs are position-independent: any input slot may accept any ingredient.
                return ChemplantInputMatcher.itemSlotValid(selected, stack);
            }
            return false; // output slots and the disabled fluid-container slots
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT || slot == BLUEPRINT_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(ITEM_IN, ITEM_IN + 1, ITEM_IN + 2)
        .extractAllSides(ITEM_IN, ITEM_IN + 1, ITEM_IN + 2, ITEM_OUT, ITEM_OUT + 1, ITEM_OUT + 2)
        .build();

    private final HbmFluidTank[] inputTanks = new HbmFluidTank[TANK_COUNT];
    private final HbmFluidTank[] outputTanks = new HbmFluidTank[TANK_COUNT];
    private final Tanks tanks = new Tanks();

    @Nullable private ChemicalPlantRecipe recipe;
    @Nullable private String selectedRecipeId;
    @Nullable private RecipeManager recipeManager;
    private List<ChemicalPlantRecipe> recipes = List.of();
    private int recipeIndex;
    private int catalogRevision;
    private boolean autoSelected;
    @Nullable private ChemplantInputMatcher.Match activeMatch;
    private long activeUsage;
    private boolean dirty;

    public ChemicalPlantBehavior() {
        for (int i = 0; i < TANK_COUNT; i++) {
            inputTanks[i] = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
                HbmFluidTank.Mode.INPUT);
            outputTanks[i] = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
                HbmFluidTank.Mode.OUTPUT);
        }
        setDuration(PROGRESS_SCALE);
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank(int index) { return inputTanks[index]; }
    public HbmFluidTank outputTank(int index) { return outputTanks[index]; }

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

    public long usage() {
        if (recipe == null) return 0;
        return Math.max(1L, (long) (recipe.power() * powerMultiplier()));
    }

    public boolean isRunning() { return status() == MachineStatus.WORKING; }
    public int recipeIndex() { return recipeIndex; }
    public int recipeCount() { return recipes.size(); }
    @Nullable public ChemicalPlantRecipe selectedRecipe() { return recipe; }
    @Nullable public String selectedRecipeId() { return recipe == null ? null : recipe.getId().toString(); }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return PROGRESS_SCALE;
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

    /** Old code reset progress when the buffer ran dry. */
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

        // An auto-bound recipe yields as soon as its inputs change, so inserting a different item
        // can pick up another recipe without a manual cycle. Manual selections stay put.
        if (recipe != null && autoSelected && matchInputs(recipe) == null) {
            recipe = null;
            selectedRecipeId = null;
            resetProgress();
        }
        ensureRecipe();

        if (recipe == null) return false;
        ChemplantInputMatcher.Match match = matchInputs(recipe);
        if (match == null) return false;

        setDuration(recipe.duration() * PROGRESS_SCALE);
        activeUsage = usage();
        activeMatch = match;
        return true;
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        return recipe != null && canFitOutputs(recipe);
    }

    @Override
    protected void finishProcess(MachineHost host) {
        if (recipe == null || activeMatch == null) return;
        consumeInputs(recipe, activeMatch);
        produceOutputs(recipe);
        activeMatch = null;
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
        // /reload replaces the RecipeManager on the same Level object; comparing the Level alone
        // would keep the old recipe list forever.
        RecipeManager manager = level.getRecipeManager();
        if (recipeManager == manager) return;
        recipeManager = manager;
        recipes = ChemicalPlantRecipe.findAll(level);
        catalogRevision++;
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
        }
        // Keep an auto-selected recipe only while it still exists.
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
            ChemicalPlantRecipe candidate = recipes.get(i);
            if (matchInputs(candidate) != null && canFitOutputs(candidate)
                && applyTankTypes(candidate)) {
                select(i, candidate, true);
                return;
            }
        }
    }

    private void select(int index, ChemicalPlantRecipe next, boolean auto) {
        boolean changed = recipe == null || !recipe.getId().equals(next.getId());
        recipe = next;
        recipeIndex = index;
        selectedRecipeId = next.getId().toString();
        autoSelected = auto;
        if (changed) resetProgress();
        dirty = true;
    }

    /** GUI recipe button: walk the deterministic recipe list; skip entries whose tanks don't fit. */
    public boolean cycleRecipe() {
        if (recipes.isEmpty()) return false;
        int next = (recipeIndex + 1) % recipes.size();
        for (int attempt = 0; attempt < recipes.size(); attempt++) {
            ChemicalPlantRecipe candidate = recipes.get(next);
            if (applyTankTypes(candidate)) {
                select(next, candidate, false);
                return true;
            }
            next = (next + 1) % recipes.size();
        }
        select(next, recipes.get(next), false);
        return true;
    }

    /** Set empty tank types from the recipe; refuse when a non-empty tank holds another fluid. */
    private boolean applyTankTypes(ChemicalPlantRecipe candidate) {
        if (!ChemplantInputMatcher.applyTankTypes(candidate, inputTanks, 0)) return false;
        for (int i = 0; i < candidate.fluidOutputs().size() && i < TANK_COUNT; i++) {
            Fluid required = FluidIds.canonical(candidate.fluidOutputs().get(i).getFluid());
            HbmFluidTank tank = outputTanks[i];
            if (!tank.isEmpty() && tank.getFluid() != required) return false;
            if (tank.getFluid() != required) tank.setFluid(required);
        }
        return true;
    }

    @Nullable
    private ChemplantInputMatcher.Match matchInputs(ChemicalPlantRecipe candidate) {
        return ChemplantInputMatcher.match(candidate, inventory, ITEM_IN, inputTanks, 0);
    }

    private boolean canFitOutputs(ChemicalPlantRecipe candidate) {
        for (int i = 0; i < candidate.itemOutputs().size() && i < 3; i++) {
            ItemStack output = candidate.itemOutputs().get(i);
            ItemStack slot = inventory.getStackInSlot(ITEM_OUT + i);
            if (slot.isEmpty()) continue;
            if (!ItemStack.isSameItemSameTags(slot, output)) return false;
            if (slot.getCount() + output.getCount() > slot.getMaxStackSize()) return false;
        }
        for (int i = 0; i < candidate.fluidOutputs().size() && i < TANK_COUNT; i++) {
            FluidStack output = candidate.fluidOutputs().get(i);
            HbmFluidTank tank = outputTanks[i];
            if (!tank.isEmpty() && tank.getFluid() != FluidIds.canonical(output.getFluid())) {
                return false;
            }
            if (tank.getAmount() + output.getAmount() > tank.getCapacity()) return false;
        }
        return true;
    }

    private void consumeInputs(ChemicalPlantRecipe candidate, ChemplantInputMatcher.Match match) {
        for (int i = 0; i < candidate.itemInputs().size() && i < match.itemSlots().length; i++) {
            int slot = ITEM_IN + match.itemSlots()[i];
            ItemStack stack = inventory.getStackInSlot(slot);
            stack.shrink(candidate.itemInputCounts().get(i));
            inventory.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        for (int i = 0; i < candidate.fluidInputs().size() && i < match.fluidTanks().length; i++) {
            HbmFluidTank tank = inputTanks[match.fluidTanks()[i]];
            tank.setAmount(tank.getAmount() - candidate.fluidInputs().get(i).getAmount());
        }
    }

    private void produceOutputs(ChemicalPlantRecipe candidate) {
        for (int i = 0; i < candidate.itemOutputs().size() && i < 3; i++) {
            ItemStack output = candidate.itemOutputs().get(i).copy();
            int slot = ITEM_OUT + i;
            ItemStack current = inventory.getStackInSlot(slot);
            if (current.isEmpty()) {
                inventory.setStackInSlot(slot, output);
            } else {
                current.grow(output.getCount());
                inventory.setStackInSlot(slot, current);
            }
        }
        for (int i = 0; i < candidate.fluidOutputs().size() && i < TANK_COUNT; i++) {
            FluidStack output = candidate.fluidOutputs().get(i);
            HbmFluidTank tank = outputTanks[i];
            if (tank.getFluid() != FluidIds.canonical(output.getFluid())) {
                tank.setFluid(output.getFluid());
            }
            tank.addInternal(output.getAmount());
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
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    // --- MachineBehavior ---

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override public IFluidHandler fluidHandler(Direction side) { return tanks; }
    @Override public Fluid fluidType() { return inputTanks[0].getFluid(); }
    @Override public List<Fluid> fluidTypes() { return chemplantFluids(); }

    /** Input and output tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        List<HbmFluidTank> all = new ArrayList<>(TANK_COUNT * 2);
        for (int i = 0; i < TANK_COUNT; i++) {
            all.add(inputTanks[i]);
            all.add(outputTanks[i]);
        }
        return all;
    }

    /**
     * Explicit port role (分析/215 S4): the plant exposes input and output tanks on every port, so
     * the role is a transceiver; the handler still refuses the wrong direction per tank.
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return PortFluids.roleOf(fluidTanks());
    }

    /** Only the plant's own fluids join a port's graph (分析/215 S4). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override public boolean hasMenu() { return true; }

    /**
     * Fluids the port's chemical-plant recipe set can use. Registering the whole source-fluid
     * registry on the machine's eight ports would create hundreds of empty network nodes per
     * plant, so the set is curated here; add a fluid id when a new recipe introduces one.
     */
    private static volatile List<Fluid> chemplantFluids;

    static List<Fluid> chemplantFluids() {
        List<Fluid> cached = chemplantFluids;
        if (cached != null) return cached;
        String[] ids = {
            "minecraft:water", "minecraft:lava",
            "air", "gas", "steam", "sourgas", "syngas", "reformgas",
            "hydrogen", "oxygen", "xenon", "carbondioxide", "helium3", "deuterium", "dhc",
            "petroleum", "heavyoil", "heatingoil", "naphtha", "gasoline", "kerosene",
            "coalcreosote", "lubricant", "smear", "reclaimed", "concrete",
            "ethanol", "biogas", "biofuel", "aromatics", "xylene", "phosgene", "chlorine",
            "unsaturateds", "peroxide", "nitric_acid", "sulfuric_acid", "pain",
            "xpjuice", "enderjuice", "uf6", "puf6", "sas3", "schrabidic", "spentsteam"
        };
        List<Fluid> result = new ArrayList<>(ids.length);
        for (String id : ids) {
            ResourceLocation key = id.contains(":")
                ? ResourceLocation.tryParse(id)
                : new ResourceLocation("hbm1201resource", id);
            Fluid fluid = key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
            if (fluid != null) result.add(fluid);
        }
        cached = List.copyOf(result);
        chemplantFluids = cached;
        return cached;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new ChemicalPlantMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        for (int i = 0; i < TANK_COUNT; i++) {
            inputTanks[i].writeTo(tag, "in" + i);
            outputTanks[i].writeTo(tag, "out" + i);
        }
        // Legacy root keys kept for old saves and external tools (display scale).
        tag.putDouble("progress", super.progress() / (double) PROGRESS_SCALE);
        tag.putBoolean("autoRecipe", autoSelected);
        if (selectedRecipeId != null) tag.putString("recipe", selectedRecipeId);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        for (int i = 0; i < TANK_COUNT; i++) {
            inputTanks[i].readFrom(tag, "in" + i);
            outputTanks[i].readFrom(tag, "out" + i);
        }
        selectedRecipeId = tag.contains("recipe") ? tag.getString("recipe") : null;
        autoSelected = tag.getBoolean("autoRecipe");
        recipe = null;
        recipeManager = null; // force a recipe-list refresh on the first tick
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress((int) Math.round(tag.getDouble("progress") * PROGRESS_SCALE));
        }
    }

    // --- MachineRenderStateSource ---

    @Override public boolean renderWorking() { return status() == MachineStatus.WORKING; }
    @Override public int renderProgress() { return progress(); }
    @Override public int renderDuration() { return duration(); }

    @Override
    public float renderFill() {
        // The Fluid group is hidden for item-only recipes (aggregate etc.), matching the old
        // renderer's colors > 0 check. Fill 1 keeps the authored fluid box at full size.
        return status() == MachineStatus.WORKING && recipe != null
            && (!recipe.fluidInputs().isEmpty() || !recipe.fluidOutputs().isEmpty()) ? 1.0F : 0.0F;
    }

    @Override
    public @Nullable ResourceLocation renderFluidType() {
        if (recipe == null || recipe.fluidOutputs().isEmpty()) return null;
        return ForgeRegistries.FLUIDS.getKey(recipe.fluidOutputs().get(0).getFluid());
    }

    @Override
    public int renderFluidColor() {
        if (recipe == null) return 0xFFFFFF;
        List<FluidStack> outputs = recipe.fluidOutputs();
        List<FluidStack> inputs = recipe.fluidInputs();
        List<FluidStack> source = !outputs.isEmpty() ? outputs : inputs;
        if (source.isEmpty()) return 0xFFFFFF;
        int r = 0, g = 0, b = 0;
        for (FluidStack stack : source) {
            int color = fluidColor(stack.getFluid());
            r += (color >> 16) & 0xFF;
            g += (color >> 8) & 0xFF;
            b += color & 0xFF;
        }
        int count = source.size();
        return ((r / count) << 16) | ((g / count) << 8) | (b / count);
    }

    private static int fluidColor(@Nullable Fluid fluid) {
        if (fluid == null) return 0xFFFFFF;
        if (fluid == Fluids.WATER) return 0x3F76E4;
        if (fluid == Fluids.LAVA) return 0xFF6A00;
        if (fluid.getFluidType() instanceof ResourceFluidType resource) {
            return resource.color() & 0xFFFFFF;
        }
        return 0xFFFFFF;
    }

    // --- GUI state (base uses the 3× internal scale) ------------------------------------------

    @Override public int guiProgress() { return progress(); }
    @Override public int guiDuration(MachineHost host) { return Math.max(1, duration()); }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(
            StatusLines.progress("Progress", progress(), Math.max(1, duration())),
            "§7Status: §f" + status().name());
    }

    /** Six-tank external view: fill routes to an input tank, drain comes from an output tank. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return TANK_COUNT * 2; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tank < TANK_COUNT ? inputTanks[tank].getFluidStack()
                : outputTanks[tank - TANK_COUNT].getFluidStack();
        }

        @Override
        public int getTankCapacity(int tank) { return TANK_CAPACITY; }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            if (tank >= TANK_COUNT) return false;
            if (recipe != null) {
                // Any input tank may accept any fluid the recipe needs.
                return ChemplantInputMatcher.fluidTypeValid(recipe, stack);
            }
            return inputTanks[tank].isFluidValid(0, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (recipe != null) {
                if (!ChemplantInputMatcher.fluidTypeValid(recipe, resource)) return 0;
                for (int i = 0; i < TANK_COUNT; i++) {
                    if (inputTanks[i].getAmount() > 0
                        && FluidIds.canonical(inputTanks[i].getFluid())
                            == FluidIds.canonical(resource.getFluid())) {
                        int filled = inputTanks[i].fill(resource, action);
                        if (filled > 0) return filled;
                    }
                }
                for (int i = 0; i < TANK_COUNT; i++) {
                    if (inputTanks[i].isEmpty()) {
                        int filled = inputTanks[i].fill(resource, action);
                        if (filled > 0) return filled;
                    }
                }
                return 0;
            }
            for (int i = 0; i < TANK_COUNT; i++) {
                if (inputTanks[i].isFluidValid(0, resource)) {
                    int filled = inputTanks[i].fill(resource, action);
                    if (filled > 0) return filled;
                }
            }
            return 0;
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            for (int i = 0; i < TANK_COUNT; i++) {
                FluidStack drained = outputTanks[i].drain(resource, action);
                if (!drained.isEmpty()) return drained;
            }
            return FluidStack.EMPTY;
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            for (int i = 0; i < TANK_COUNT; i++) {
                FluidStack drained = outputTanks[i].drain(maxDrain, action);
                if (!drained.isEmpty()) return drained;
            }
            return FluidStack.EMPTY;
        }

        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "chemical_plant"; }
    }

    // --- selection catalog (W1.2) ---

    public RecipeCatalog catalog(Level level) {
        refreshRecipes(level);
        return ChemicalPlantCatalogBuilder.build(recipes, catalogRevision);
    }

    public ModuleSelection selection() {
        RecipeSelectionMode mode = autoSelected
            ? RecipeSelectionMode.FIRST_MATCH : RecipeSelectionMode.LOCKED;
        ResourceLocation id = mode == RecipeSelectionMode.LOCKED && selectedRecipeId != null
            ? ResourceLocation.tryParse(selectedRecipeId) : null;
        return new ModuleSelection(0, mode, id);
    }

    /** Player picked a row; null/idle means Auto. Returns false for an unknown recipe id. */
    public boolean selectRecipe(@Nullable ResourceLocation id) {
        if (id == null) return selectAuto();
        for (int i = 0; i < recipes.size(); i++) {
            ChemicalPlantRecipe candidate = recipes.get(i);
            if (!candidate.getId().equals(id)) continue;
            recipe = candidate;
            recipeIndex = i;
            selectedRecipeId = id.toString();
            autoSelected = false;
            resetProgress();
            dirty = true;
            return true;
        }
        return false;
    }

    public boolean selectAuto() {
        recipe = null;
        selectedRecipeId = null;
        autoSelected = true;
        resetProgress();
        dirty = true;
        return true;
    }

    /** Visible recipe names for the GUI/tooltips; cheap enough to rebuild on demand. */
    public List<String> recipeNames() {
        List<String> names = new ArrayList<>(recipes.size());
        for (ChemicalPlantRecipe entry : recipes) names.add(entry.getId().getPath());
        return names;
    }
}
