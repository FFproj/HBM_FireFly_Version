package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.FluidSideView;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.MixerMenu;
import org.ffp.hbm1201machine.common.recipe.MixerRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

/**
 * Industrial mixer, ported from {@code TileEntityMachineMixer}: 10,000 FE, 50 FE/t base,
 * two 16,000 mB input tanks and a 24,000 mB output tank. The output tank type is selected with
 * the fluid identifier; recipes are datapack JSON variants ({@code hbm1201machine:mixer}).
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-267): recipe-variant selection,
 * tank binding and the custom SPEED/POWER/OVERDRIVE formulas (cap 6, unlike
 * {@link com.fireflytech.core.common.machine.MachineUpgrades}' cap 3) stay in this class;
 * {@code canProcess} caches the bound recipe for {@code finishProcess}. Old behaviour reset
 * progress on every failed precondition, hence {@code resetProgressOnNoEnergy=true}.
 */
public final class MixerBehavior extends ProcessingMachineBehavior
    implements MachineRenderStateSource {

    public static final String MACHINE = "machine_mixer";
    public static final int SLOT_COUNT = 5;
    public static final int BATTERY_SLOT = 0;
    public static final int SOLID_SLOT = 1;
    public static final int FLUID_ID_SLOT = 2;
    public static final int UPGRADE_A = 3;
    public static final int UPGRADE_B = 4;
    public static final int INPUT_CAPACITY = 16_000;
    public static final int OUTPUT_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 10_000L;
    public static final int BASE_CONSUMPTION = 50;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case SOLID_SLOT -> !(stack.getItem() instanceof FluidIdentifierItem)
                    && !(stack.getItem() instanceof UpgradeItem);
                case FLUID_ID_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                case UPGRADE_A, UPGRADE_B -> stack.getItem() instanceof UpgradeItem;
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

    // Old getAccessibleSlotsFromSide [1]: only the solid input is item-automatable.
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(SOLID_SLOT)
        .extractAllSides(SOLID_SLOT)
        .build();

    private final HbmFluidTank input1 = new HbmFluidTank(null, INPUT_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank input2 = new HbmFluidTank(null, INPUT_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank output = new HbmFluidTank(null, OUTPUT_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();
    private final IFluidHandler both = new FluidSideView(tanks, true, true);
    private final IFluidHandler fillOnly = new FluidSideView(tanks, true, false);
    private final IFluidHandler drainOnly = new FluidSideView(tanks, false, true);
    private final IFluidHandler none = new FluidSideView(tanks, false, false);
    private final EnumMap<Direction, FluidSideMode> sides = new EnumMap<>(Direction.class);

    private int consumption = BASE_CONSUMPTION;
    private int recipeIndex;
    private int recipeCount;
    @Nullable private String selectedRecipeId;
    private List<MixerRecipe> currentRecipes = List.of();
    @Nullable private MixerRecipe activeRecipe;
    @Nullable private Bound activeBound;
    private boolean dirty;

    public MixerBehavior() {
        for (Direction side : Direction.values()) sides.put(side, FluidSideMode.BOTH);
        setDuration(1);
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank input1Tank() { return input1; }
    public HbmFluidTank input2Tank() { return input2; }
    public HbmFluidTank outputTank() { return output; }
    public int usage() { return consumption; }
    public int recipeIndex() { return recipeIndex; }
    public int recipeCount() { return recipeCount; }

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
        return consumption;
    }

    /** Old code zeroed progress whenever a precondition failed (including power loss). */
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

        int speed = upgradeLevel("SPEED", 3);
        int power = upgradeLevel("POWER", 3);
        int over = upgradeLevel("OVERDRIVE", 6);
        consumption = BASE_CONSUMPTION;
        consumption += speed * 150;
        consumption -= (int) (consumption * power * 0.25D);
        consumption *= (over * 3 + 1);
        consumption = Math.max(1, consumption);

        List<MixerRecipe> recipes = MixerRecipe.findAll(level, output.getFluid());
        currentRecipes = recipes;
        recipeCount = recipes.size();
        if (recipes.isEmpty()) {
            clearActive();
            return false;
        }
        // Recipe identity is the id, not the list index: /reload and output-fluid changes can
        // reorder or remove variants. Legacy saves only have the old index, so clamp that.
        if (selectedRecipeId != null) {
            int found = -1;
            for (int i = 0; i < recipes.size(); i++) {
                if (recipes.get(i).getId().toString().equals(selectedRecipeId)) {
                    found = i;
                    break;
                }
            }
            if (found >= 0) {
                recipeIndex = found;
            } else {
                selectedRecipeId = null;
                recipeIndex = 0;
                dirty = true;
            }
        } else {
            recipeIndex = Math.floorMod(recipeIndex, recipes.size());
        }
        // Prefer a variant whose input fluids match the tanks we actually have, allowing the two
        // fluids to sit in either input tank. The player's recipe toggle selects the start point.
        MixerRecipe recipe = null;
        Bound bound = null;
        for (int i = 0; i < recipes.size(); i++) {
            int candidateIndex = (recipeIndex + i) % recipes.size();
            MixerRecipe candidate = recipes.get(candidateIndex);
            Bound candidateBound = bind(candidate);
            if (candidateBound != null) {
                recipe = candidate;
                bound = candidateBound;
                recipeIndex = candidateIndex;
                break;
            }
        }
        if (recipe == null) {
            recipe = recipes.get(recipeIndex);
            bound = bind(recipe);
        }
        selectedRecipeId = recipe.getId().toString();
        int reduced = Math.max(1, recipe.duration() - recipe.duration() * speed / 4);
        setDuration(Math.max(1, reduced / (over + 1)));

        if (bound == null || !hasInputs(host, recipe, bound)) {
            clearActive();
            return false;
        }
        applyBound(bound);
        activeRecipe = recipe;
        activeBound = bound;
        return true;
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        return activeRecipe != null
            && output.getAmount() + activeRecipe.outputAmount() <= output.getCapacity();
    }

    @Override
    protected void finishProcess(MachineHost host) {
        if (activeRecipe == null || activeBound == null) return;
        complete(activeRecipe, activeBound);
        clearActive();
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
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void clearActive() {
        activeRecipe = null;
        activeBound = null;
    }

    /** Tank assignment for one recipe; fluid1/fluid2 belong to recipe input1/input2. */
    private record Bound(@Nullable HbmFluidTank tank1, @Nullable HbmFluidTank tank2,
                         @Nullable Fluid fluid1, @Nullable Fluid fluid2) {}

    @Nullable
    private Bound bind(MixerRecipe recipe) {
        Fluid f1 = recipe.input1() == null ? null
            : FluidIds.canonical(recipe.input1().getFluid());
        Fluid f2 = recipe.input2() == null ? null
            : FluidIds.canonical(recipe.input2().getFluid());
        HbmFluidTank t1 = f1 == null ? null : pick(f1, null);
        if (f1 != null && t1 == null) return null;
        HbmFluidTank t2 = f2 == null ? null : pick(f2, t1);
        if (f2 != null && t2 == null) return null;
        return new Bound(t1, t2, f1, f2);
    }

    /**
     * Prefer a tank already holding the fluid, then an empty tank (which will be retyped).
     * {@code occupied} prevents assigning both recipe inputs to the same tank.
     */
    @Nullable
    private HbmFluidTank pick(Fluid fluid, @Nullable HbmFluidTank occupied) {
        for (HbmFluidTank tank : new HbmFluidTank[]{input1, input2}) {
            if (tank == occupied) continue;
            Fluid current = tank.getFluid();
            if (current != null && FluidIds.canonical(current) == fluid) return tank;
        }
        for (HbmFluidTank tank : new HbmFluidTank[]{input1, input2}) {
            if (tank == occupied) continue;
            if (tank.isEmpty()) return tank;
        }
        return null;
    }

    private void applyBound(Bound bound) {
        if (bound.tank1() != null && bound.fluid1() != null && bound.tank1().isEmpty()
            && bound.tank1().getFluid() != bound.fluid1()) {
            bound.tank1().setFluid(bound.fluid1());
        }
        if (bound.tank2() != null && bound.fluid2() != null && bound.tank2().isEmpty()
            && bound.tank2().getFluid() != bound.fluid2()) {
            bound.tank2().setFluid(bound.fluid2());
        }
    }

    /** Old canProcess preconditions (energy is checked here too, matching the old side effects). */
    private boolean hasInputs(MachineHost host, MixerRecipe recipe, Bound bound) {
        if (host.getEnergyStoredLong() < consumption) return false;
        FluidStack in1 = recipe.input1();
        if (in1 != null && (bound.tank1() == null
            || bound.tank1().getAmount() < in1.getAmount())) return false;
        FluidStack in2 = recipe.input2();
        if (in2 != null && (bound.tank2() == null
            || bound.tank2().getAmount() < in2.getAmount())) return false;
        if (output.getAmount() + recipe.outputAmount() > output.getCapacity()) return false;
        if (recipe.solidInput() != null) {
            ItemStack solid = inventory.getStackInSlot(SOLID_SLOT);
            if (!recipe.solidInput().test(solid) || solid.getCount() < recipe.solidCount()) {
                return false;
            }
        }
        return true;
    }

    private void complete(MixerRecipe recipe, Bound bound) {
        FluidStack in1 = recipe.input1();
        if (in1 != null && bound.tank1() != null) {
            bound.tank1().setAmount(bound.tank1().getAmount() - in1.getAmount());
        }
        FluidStack in2 = recipe.input2();
        if (in2 != null && bound.tank2() != null) {
            bound.tank2().setAmount(bound.tank2().getAmount() - in2.getAmount());
        }
        if (recipe.solidInput() != null) {
            ItemStack solid = inventory.getStackInSlot(SOLID_SLOT);
            solid.shrink(recipe.solidCount());
            inventory.setStackInSlot(SOLID_SLOT, solid.isEmpty() ? ItemStack.EMPTY : solid);
        }
        output.setFluid(FluidIds.canonical(recipe.outputFluid()));
        output.addInternal(recipe.outputAmount());
        dirty = true;
    }

    private void applyIdentifier() {
        if (!output.isEmpty()) return;
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (identifier.getItem() instanceof FluidIdentifierItem item
            && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null && output.getFluid() != selected) {
                output.setFluid(selected);
                dirty = true;
            }
        }
    }

    public void cycleRecipe() {
        if (recipeCount > 1) {
            recipeIndex = (recipeIndex + 1) % recipeCount;
            if (recipeIndex < currentRecipes.size()) {
                selectedRecipeId = currentRecipes.get(recipeIndex).getId().toString();
            }
            resetProgress();
            dirty = true;
        }
    }

    private int upgradeLevel(String type, int max) {
        int level = 0;
        for (int slot = UPGRADE_A; slot <= UPGRADE_B; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.getItem() instanceof UpgradeItem upgrade
                && type.equals(upgrade.upgradeType())) {
                level += upgrade.tier();
            }
        }
        return Math.min(max, level);
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    // --- MachineRenderStateSource ---

    @Override public boolean renderWorking() { return status() == MachineStatus.WORKING; }
    @Override public int renderProgress() { return progress(); }
    @Override public int renderDuration() { return Math.max(1, duration()); }

    @Override
    public float renderFill() {
        // Old RenderMixer used the combined fill of all three tanks.
        int total = input1.getAmount() + input2.getAmount() + output.getAmount();
        int capacity = INPUT_CAPACITY * 2 + OUTPUT_CAPACITY;
        return capacity <= 0 ? 0.0F : Math.min(1.0F, (float) total / capacity);
    }

    @Override
    public net.minecraft.resources.ResourceLocation renderFluidType() {
        Fluid fluid = output.getFluid();
        return fluid == null ? null
            : net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(fluid);
    }

    @Override
    public int renderFluidColor() {
        // Output type drives the colour; before the identifier is set fall back to an input so the
        // visible fluid is not a featureless white block.
        Fluid fluid = output.getFluid();
        if (fluid == null) fluid = input1.getFluid();
        if (fluid == null) fluid = input2.getFluid();
        return LiquefactorBehavior.fluidColor(fluid);
    }

    // --- MachineBehavior ---

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public IFluidHandler fluidHandler() { return both; }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return switch (sides.getOrDefault(side, FluidSideMode.BOTH)) {
            case NONE -> none;
            case INPUT -> fillOnly;
            case OUTPUT -> drainOnly;
            case BOTH -> both;
        };
    }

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
    public boolean onFluidIdentifier(MachineHost be, ItemStack identifier, Player player) {
        if (!output.isEmpty()) return false;
        if (identifier.getItem() instanceof FluidIdentifierItem item
            && item.hasExplicitFluid(identifier)) {
            output.setFluid(FluidIds.canonical(item.selected(identifier)));
            dirty = true;
            return true;
        }
        return false;
    }

    @Override @Nullable public Fluid fluidType() { return output.getFluid(); }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> result = new ArrayList<>();
        if (input1.getFluid() != null) result.add(input1.getFluid());
        if (input2.getFluid() != null) result.add(input2.getFluid());
        if (output.getFluid() != null) result.add(output.getFluid());
        return result;
    }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input1, input2, output);
    }

    /**
     * Explicit port role (分析/215 S4): the tank set says transceiver, narrowed by the port's world
     * faces' INPUT/OUTPUT/NONE modes.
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
        return new MixerMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        input1.writeTo(tag, "in0");
        input2.writeTo(tag, "in1");
        output.writeTo(tag, "out");
        // Legacy root keys kept for old saves and external tools.
        tag.putInt("progress", progress());
        tag.putInt("recipe", recipeIndex);
        if (selectedRecipeId != null) tag.putString("recipe_id", selectedRecipeId);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        input1.readFrom(tag, "in0");
        input2.readFrom(tag, "in1");
        output.readFrom(tag, "out");
        recipeIndex = Math.max(0, tag.getInt("recipe"));
        selectedRecipeId = tag.contains("recipe_id") ? tag.getString("recipe_id") : null;
        if (selectedRecipeId != null && selectedRecipeId.isEmpty()) selectedRecipeId = null;
        clearActive();
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress(Math.max(0, tag.getInt("progress")));
        }
    }

    /** Three-tank handler: fill input1/input2, drain output. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 3; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return switch (tank) {
                case 0 -> input1.getFluidStack();
                case 1 -> input2.getFluidStack();
                default -> output.getFluidStack();
            };
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 2 ? OUTPUT_CAPACITY : INPUT_CAPACITY;
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 || tank == 1;
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            int filled = input1.fill(resource, action);
            if (filled > 0) return filled;
            return input2.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return output.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return output.drain(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
    }
}
