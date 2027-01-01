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
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.recipe.ModuleSelection;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.ChemicalFactoryMenu;
import org.ffp.hbm1201machine.common.recipe.ChemicalPlantCatalogBuilder;
import org.ffp.hbm1201machine.common.recipe.ChemicalPlantRecipe;
import org.ffp.hbm1201machine.common.recipe.ChemplantInputMatcher;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Chemical factory (A4-4b), ported from {@code TileEntityMachineChemicalFactory}: four independent
 * chemplant modules sharing one FE buffer, twelve input + twelve output tanks, and a water/spent-
 * steam coolant loop. Recipes are the same data-driven {@code chemical_plant} entries as A4-4a;
 * the factory runs each module at the old 2x speed/power multiplier.
 */
public final class ChemicalFactoryBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "machine_chemical_factory";

    public static final int SLOT_COUNT = 32;
    public static final int BATTERY_SLOT = 0;
    public static final int UPGRADE_A = 1;
    public static final int UPGRADE_B = 3;

    public static final int MODULE_COUNT = 4;
    public static final int TANK_COUNT = 12; // per direction (input/output)
    public static final int TANK_CAPACITY = 24_000;
    public static final int COOLANT_CAPACITY = 4_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 4_000_000L;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == BATTERY_SLOT) {
                return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
            if (slot >= UPGRADE_A && slot <= UPGRADE_B) {
                return stack.getItem() instanceof UpgradeItem;
            }
            int module = moduleOfSlot(slot);
            if (module < 0) return false;
            int offset = slot - (4 + module * 7);
            if (offset == 0) return false; // template slot is reserved
            if (offset >= 1 && offset <= 3) {
                ChemicalPlantRecipe recipe = modules[module].recipe;
                if (recipe == null) return true;
                // Inputs are position-independent inside the module.
                return ChemplantInputMatcher.itemSlotValid(recipe, stack);
            }
            return false; // output slots
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final int[] inputSlots = new int[MODULE_COUNT * 3];
    private final int[] outputSlots = new int[MODULE_COUNT * 3];
    private final SidedItemHandler sided;

    private final HbmFluidTank[] inputTanks = new HbmFluidTank[TANK_COUNT];
    private final HbmFluidTank[] outputTanks = new HbmFluidTank[TANK_COUNT];
    private final HbmFluidTank water = new HbmFluidTank(Fluids.WATER, COOLANT_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank lps = new HbmFluidTank(fluid("spentsteam"), COOLANT_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);

    private final Tanks tanks = new Tanks();
    private final RecipeTanks recipeTanks = new RecipeTanks();
    private final CoolantTanks coolantTanks = new CoolantTanks();

    private final Module[] modules = new Module[MODULE_COUNT];
    private List<ChemicalPlantRecipe> recipes = List.of();
    @Nullable private RecipeManager recipeManager;
    private int catalogRevision;
    private boolean running;
    private boolean dirty;

    public ChemicalFactoryBehavior() {
        for (int i = 0; i < MODULE_COUNT; i++) {
            modules[i] = new Module(i);
            for (int j = 0; j < 3; j++) {
                inputSlots[i * 3 + j] = 5 + i * 7 + j;
                outputSlots[i * 3 + j] = 8 + i * 7 + j;
            }
        }
        for (int i = 0; i < TANK_COUNT; i++) {
            inputTanks[i] = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
                HbmFluidTank.Mode.INPUT);
            outputTanks[i] = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
                HbmFluidTank.Mode.OUTPUT);
        }
        int[] extract = new int[inputSlots.length + outputSlots.length];
        System.arraycopy(inputSlots, 0, extract, 0, inputSlots.length);
        System.arraycopy(outputSlots, 0, extract, inputSlots.length, outputSlots.length);
        this.sided = SidedItemHandler.builder(inventory)
            .insertAllSides(inputSlots)
            .extractAllSides(extract)
            .build();
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank(int module, int index) {
        return inputTanks[module * 3 + index];
    }
    public HbmFluidTank outputTank(int module, int index) {
        return outputTanks[module * 3 + index];
    }
    public HbmFluidTank waterTank() { return water; }
    public HbmFluidTank lpsTank() { return lps; }
    public int moduleProgress(int module) { return (int) Math.round(modules[module].progress); }
    public int moduleDuration(int module) {
        ChemicalPlantRecipe recipe = modules[module].recipe;
        return recipe == null ? 0 : recipe.duration();
    }
    public boolean moduleRunning(int module) { return modules[module].running; }
    public int moduleRecipeIndex(int module) { return modules[module].recipeIndex; }
    public int recipeCount() { return recipes.size(); }

    public boolean cycleRecipe(int module) {
        if (module < 0 || module >= MODULE_COUNT || recipes.isEmpty()) return false;
        return modules[module].cycle();
    }

    public RecipeCatalog catalog(Level level) {
        refreshRecipes(level);
        return ChemicalPlantCatalogBuilder.build(recipes, catalogRevision);
    }

    public ModuleSelection selection(int module) {
        if (module < 0 || module >= MODULE_COUNT) {
            return new ModuleSelection(0, RecipeSelectionMode.FIRST_MATCH, null);
        }
        Module entry = modules[module];
        RecipeSelectionMode mode = entry.autoSelected
            ? RecipeSelectionMode.FIRST_MATCH : RecipeSelectionMode.LOCKED;
        ResourceLocation id = mode == RecipeSelectionMode.LOCKED && entry.selectedRecipeId != null
            ? ResourceLocation.tryParse(entry.selectedRecipeId) : null;
        return new ModuleSelection(module, mode, id);
    }

    public boolean selectRecipe(int module, @Nullable ResourceLocation id) {
        if (module < 0 || module >= MODULE_COUNT) return false;
        if (id == null) return selectAuto(module);
        Module entry = modules[module];
        for (int i = 0; i < recipes.size(); i++) {
            ChemicalPlantRecipe candidate = recipes.get(i);
            if (!candidate.getId().equals(id)) continue;
            entry.recipe = candidate;
            entry.recipeIndex = i;
            entry.selectedRecipeId = id.toString();
            entry.autoSelected = false;
            entry.progress = 0;
            dirty = true;
            return true;
        }
        return false;
    }

    public boolean selectAuto(int module) {
        if (module < 0 || module >= MODULE_COUNT) return false;
        Module entry = modules[module];
        entry.recipe = null;
        entry.selectedRecipeId = null;
        entry.autoSelected = true;
        entry.progress = 0;
        dirty = true;
        return true;
    }

    public static int moduleOfSlot(int slot) {
        for (int i = 0; i < MODULE_COUNT; i++) {
            int base = 4 + i * 7;
            if (slot >= base && slot < base + 7) return i;
        }
        return -1;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        refreshRecipes(level);
        dischargeBattery(be);
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        boolean any = false;
        for (Module module : modules) any |= module.tick(be);
        running = any;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void refreshRecipes(Level level) {
        RecipeManager manager = level.getRecipeManager();
        if (recipeManager == manager) return;
        recipeManager = manager;
        recipes = ChemicalPlantRecipe.findAll(level);
        catalogRevision++;
        for (Module module : modules) module.resolveSavedRecipe();
    }

    private boolean canCool() {
        return water.getAmount() >= 100
            && lps.getCapacity() - lps.getAmount() >= 100;
    }

    private double speedMultiplier() {
        return 1.0D + Math.min(3, upgradeLevel("SPEED")) / 3.0D
            + Math.min(3, upgradeLevel("OVERDRIVE"));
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

    private final class Module {
        final int index;
        @Nullable ChemicalPlantRecipe recipe;
        @Nullable String selectedRecipeId;
        int recipeIndex;
        double progress;
        boolean running;
        boolean autoSelected;

        Module(int index) {
            this.index = index;
        }

        int templateSlot() { return 4 + index * 7; }
        int itemInputSlot(int i) { return 5 + index * 7 + i; }
        int itemOutputSlot(int i) { return 8 + index * 7 + i; }
        HbmFluidTank inputTank(int i) { return inputTanks[index * 3 + i]; }
        HbmFluidTank outputTank(int i) { return outputTanks[index * 3 + i]; }

        boolean tick(MachineHost be) {
            if (recipe != null && autoSelected && matchInputs(recipe) == null) {
                recipe = null;
                selectedRecipeId = null;
                progress = 0;
            }
            ensureRecipe();
            running = false;
            if (recipe == null) {
                progress = 0;
                return false;
            }
            ChemplantInputMatcher.Match match = matchInputs(recipe);
            if (match == null || !canFitOutputs(recipe) || !canCool()) {
                progress = 0;
                return false;
            }
            double power = powerMultiplier() * 2.0D;
            long usage = Math.max(1L, (long) (recipe.power() * power));
            if (be.getEnergyStoredLong() < usage) {
                progress = 0;
                return false;
            }
            be.extractEnergyLong(usage);
            progress += speedMultiplier() * 2.0D;
            running = true;
            dirty = true;
            // Old factory consumed 100 mB water and produced 100 mB spent steam for every module
            // tick that processed, not only when an operation completed.
            water.setAmount(water.getAmount() - 100);
            lps.addInternal(100);
            if (progress >= recipe.duration()) {
                consumeInputs(recipe, match);
                produceOutputs(recipe);
                progress = 0;
            }
            return true;
        }

        void resolveSavedRecipe() {
            recipe = null;
            if (selectedRecipeId == null) return;
            for (int i = 0; i < recipes.size(); i++) {
                if (recipes.get(i).getId().toString().equals(selectedRecipeId)) {
                    recipe = recipes.get(i);
                    recipeIndex = i;
                    return;
                }
            }
            selectedRecipeId = null;
        }

        void ensureRecipe() {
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

        boolean cycle() {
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

        void select(int index, ChemicalPlantRecipe next, boolean auto) {
            boolean changed = recipe == null || !recipe.getId().equals(next.getId());
            recipe = next;
            recipeIndex = index;
            selectedRecipeId = next.getId().toString();
            autoSelected = auto;
            if (changed) progress = 0;
            dirty = true;
        }

        boolean applyTankTypes(ChemicalPlantRecipe candidate) {
            if (!ChemplantInputMatcher.applyTankTypes(candidate, inputTanks, index * 3)) {
                return false;
            }
            for (int i = 0; i < candidate.fluidOutputs().size() && i < 3; i++) {
                Fluid required = FluidIds.canonical(candidate.fluidOutputs().get(i).getFluid());
                HbmFluidTank tank = outputTank(i);
                if (!tank.isEmpty() && tank.getFluid() != required) return false;
                if (tank.getFluid() != required) tank.setFluid(required);
            }
            return true;
        }

        @Nullable
        ChemplantInputMatcher.Match matchInputs(ChemicalPlantRecipe candidate) {
            return ChemplantInputMatcher.match(candidate, inventory, 5 + index * 7,
                inputTanks, index * 3);
        }

        boolean canFitOutputs(ChemicalPlantRecipe candidate) {
            for (int i = 0; i < candidate.itemOutputs().size() && i < 3; i++) {
                ItemStack output = candidate.itemOutputs().get(i);
                ItemStack slot = inventory.getStackInSlot(itemOutputSlot(i));
                if (slot.isEmpty()) continue;
                if (!ItemStack.isSameItemSameTags(slot, output)) return false;
                if (slot.getCount() + output.getCount() > slot.getMaxStackSize()) return false;
            }
            for (int i = 0; i < candidate.fluidOutputs().size() && i < 3; i++) {
                FluidStack output = candidate.fluidOutputs().get(i);
                HbmFluidTank tank = outputTank(i);
                if (!tank.isEmpty()
                    && tank.getFluid() != FluidIds.canonical(output.getFluid())) return false;
                if (tank.getAmount() + output.getAmount() > tank.getCapacity()) return false;
            }
            return true;
        }

        void consumeInputs(ChemicalPlantRecipe candidate, ChemplantInputMatcher.Match match) {
            for (int i = 0; i < candidate.itemInputs().size() && i < match.itemSlots().length; i++) {
                int slot = 5 + index * 7 + match.itemSlots()[i];
                ItemStack stack = inventory.getStackInSlot(slot);
                stack.shrink(candidate.itemInputCounts().get(i));
                inventory.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
            }
            for (int i = 0; i < candidate.fluidInputs().size() && i < match.fluidTanks().length; i++) {
                HbmFluidTank tank = inputTanks[index * 3 + match.fluidTanks()[i]];
                tank.setAmount(tank.getAmount() - candidate.fluidInputs().get(i).getAmount());
            }
        }

        void produceOutputs(ChemicalPlantRecipe candidate) {
            for (int i = 0; i < candidate.itemOutputs().size() && i < 3; i++) {
                ItemStack output = candidate.itemOutputs().get(i).copy();
                int slot = itemOutputSlot(i);
                ItemStack current = inventory.getStackInSlot(slot);
                if (current.isEmpty()) {
                    inventory.setStackInSlot(slot, output);
                } else {
                    current.grow(output.getCount());
                    inventory.setStackInSlot(slot, current);
                }
            }
            for (int i = 0; i < candidate.fluidOutputs().size() && i < 3; i++) {
                FluidStack output = candidate.fluidOutputs().get(i);
                HbmFluidTank tank = outputTank(i);
                if (tank.getFluid() != FluidIds.canonical(output.getFluid())) {
                    tank.setFluid(output.getFluid());
                }
                tank.addInternal(output.getAmount());
            }
            dirty = true;
        }
    }

    // --- MachineBehavior ---

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override public IFluidHandler fluidHandler(Direction side) { return tanks; }

    @Override
    public @Nullable IFluidHandler fluidHandlerForPort(MachineHost be, BlockPos offset,
                                                       @Nullable Direction side) {
        // Old factory: the four coolant cells expose water in / spent steam out; every other port
        // exposes the recipe tanks. These are canonical SOUTH-frame master-local offsets.
        return COOLANT_PORTS.contains(offset) ? coolantTanks : recipeTanks;
    }

    @Override public Fluid fluidType() { return water.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return ChemicalPlantBehavior.chemplantFluids(); }

    /** Tanks exposed by one port: the coolant cells show water/spent steam, the rest recipes. */
    private List<HbmFluidTank> fluidTanksForPort(BlockPos offset) {
        if (COOLANT_PORTS.contains(offset)) return List.of(water, lps);
        List<HbmFluidTank> all = new ArrayList<>(TANK_COUNT * 2);
        for (int i = 0; i < TANK_COUNT; i++) {
            all.add(inputTanks[i]);
            all.add(outputTanks[i]);
        }
        return all;
    }

    /**
     * Explicit port role (分析/215 S4): every port pair is a transceiver over its own tanks
     * (coolant cells: water in / spent steam out; recipe cells: inputs and outputs).
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return PortFluids.roleOf(fluidTanksForPort(offset));
    }

    /** Only the tanks this port exposes join its fluid graph (分析/215 S4). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanksForPort(offset),
            fluidTypes());
    }

    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new ChemicalFactoryMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        for (int i = 0; i < TANK_COUNT; i++) {
            inputTanks[i].writeTo(tag, "in" + i);
            outputTanks[i].writeTo(tag, "out" + i);
        }
        water.writeTo(tag, "water");
        lps.writeTo(tag, "lps");
        for (Module module : modules) {
            tag.putDouble("progress" + module.index, module.progress);
            tag.putBoolean("auto" + module.index, module.autoSelected);
            if (module.selectedRecipeId != null) {
                tag.putString("recipe" + module.index, module.selectedRecipeId);
            }
        }
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        for (int i = 0; i < TANK_COUNT; i++) {
            inputTanks[i].readFrom(tag, "in" + i);
            outputTanks[i].readFrom(tag, "out" + i);
        }
        water.readFrom(tag, "water");
        lps.readFrom(tag, "lps");
        for (Module module : modules) {
            module.progress = Math.max(0.0D, tag.getDouble("progress" + module.index));
            module.autoSelected = tag.getBoolean("auto" + module.index);
            module.selectedRecipeId = tag.contains("recipe" + module.index)
                ? tag.getString("recipe" + module.index) : null;
            module.recipe = null;
        }
        recipeManager = null;
    }

    // --- MachineRenderStateSource (fans follow any active module) ---

    @Override public boolean renderWorking() { return running; }
    @Override public int renderProgress() {
        for (Module module : modules) {
            if (module.running && module.recipe != null) {
                return (int) Math.round(module.progress);
            }
        }
        return 0;
    }
    @Override public int renderDuration() {
        for (Module module : modules) {
            if (module.running && module.recipe != null) return module.recipe.duration();
        }
        return 0;
    }

    // --- fluid handlers ---

    private static final Set<BlockPos> COOLANT_PORTS = Set.of(
        new BlockPos(-1, 0, 2), new BlockPos(1, 0, 2),
        new BlockPos(-1, 0, -2), new BlockPos(1, 0, -2));

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private boolean isSpentSteam(FluidStack resource) {
        return FluidIds.canonical(resource.getFluid()) == FluidIds.canonical(lps.getFluid());
    }

    private boolean inputTankAccepts(int tank, FluidStack stack) {
        if (isSpentSteam(stack)) return false;
        Module module = modules[tank / 3];
        ChemicalPlantRecipe recipe = module.recipe;
        return recipe == null || ChemplantInputMatcher.fluidTypeValid(recipe, stack);
    }

    private int fillInputTanks(FluidStack resource, FluidAction action) {
        // The coolant output is a provider on the coolant ports; it must never be recycled into a
        // recipe input tank by the fluid net (old machine kept the two sides separate).
        if (isSpentSteam(resource)) return 0;
        for (Module module : modules) {
            ChemicalPlantRecipe recipe = module.recipe;
            if (recipe != null && !ChemplantInputMatcher.fluidTypeValid(recipe, resource)) {
                continue;
            }
            int filled = fillModuleTanks(module, resource, action);
            if (filled > 0) return filled;
        }
        return 0;
    }

    /** Position-independent: any of the module's three input tanks may accept the fluid. */
    private int fillModuleTanks(Module module, FluidStack resource, FluidAction action) {
        for (int i = 0; i < 3; i++) {
            HbmFluidTank tank = module.inputTank(i);
            if (tank.getAmount() > 0
                && FluidIds.canonical(tank.getFluid())
                    == FluidIds.canonical(resource.getFluid())) {
                int filled = tank.fill(resource, action);
                if (filled > 0) return filled;
            }
        }
        for (int i = 0; i < 3; i++) {
            HbmFluidTank tank = module.inputTank(i);
            if (tank.isEmpty()) {
                int filled = tank.fill(resource, action);
                if (filled > 0) return filled;
            }
        }
        return 0;
    }

    private int fillCombined(FluidStack resource, FluidAction action) {
        if (isSpentSteam(resource)) return 0;
        // Recipe/coolant routing: module input tanks first, then the coolant water tank. This
        // keeps water-based recipes from being swallowed by the coolant tank.
        int filled = fillInputTanks(resource, action);
        if (filled > 0) return filled;
        if (FluidIds.canonical(resource.getFluid()) == Fluids.WATER) {
            return water.fill(resource, action);
        }
        return 0;
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return TANK_COUNT * 2 + 2; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            if (tank < TANK_COUNT) return inputTanks[tank].getFluidStack();
            if (tank < TANK_COUNT * 2) return outputTanks[tank - TANK_COUNT].getFluidStack();
            return tank == TANK_COUNT * 2 ? water.getFluidStack() : lps.getFluidStack();
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank < TANK_COUNT * 2 ? TANK_CAPACITY : COOLANT_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            if (tank < TANK_COUNT) return inputTankAccepts(tank, stack);
            return tank == TANK_COUNT * 2
                && FluidIds.canonical(stack.getFluid()) == Fluids.WATER;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return fillCombined(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            for (int i = 0; i < TANK_COUNT; i++) {
                FluidStack drained = outputTanks[i].drain(resource, action);
                if (!drained.isEmpty()) return drained;
            }
            return lps.drain(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            for (int i = 0; i < TANK_COUNT; i++) {
                FluidStack drained = outputTanks[i].drain(maxDrain, action);
                if (!drained.isEmpty()) return drained;
            }
            return lps.drain(maxDrain, action);
        }

        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "chemical_factory"; }
    }

    private final class RecipeTanks implements HbmFluidStorage {
        @Override public int getTanks() { return TANK_COUNT * 2; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tank < TANK_COUNT ? inputTanks[tank].getFluidStack()
                : outputTanks[tank - TANK_COUNT].getFluidStack();
        }

        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank < TANK_COUNT && inputTankAccepts(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return fillInputTanks(resource, action);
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
        @Override public String name() { return "chemical_factory_recipes"; }
    }

    private final class CoolantTanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? water.getFluidStack() : lps.getFluidStack();
        }

        @Override public int getTankCapacity(int tank) { return COOLANT_CAPACITY; }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return water.fill(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return lps.drain(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return lps.drain(maxDrain, action);
        }

        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "chemical_factory_coolant"; }
    }
}
