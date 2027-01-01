package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.ffp.hbm1201machine.common.init.SliceMultiblock;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.ArcWelderMenu;
import org.ffp.hbm1201machine.common.recipe.ArcWelderRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Arc welder, ported from {@code TileEntityMachineArcWelder}:
 * <ul>
 *   <li>3×2×2 footprint; slots 0-2 order-insensitive item inputs, slot 3 output, slot 4 battery,
 *       slot 5 fluid identifier, slots 6-7 upgrades;</li>
 *   <li>24,000 mB input tank; recipes may require a fluid (type set by the identifier);</li>
 *   <li>per-tick cost = recipe consumption, progress +1 (+1 per OVERDRIVE level); SPEED/POWER
 *       scale duration and consumption exactly like the old upgrade manager;</li>
 *   <li>all six lower-layer port cells carry power + fluid (old {@code setupAllPorts}).</li>
 * </ul>
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (分析/247): the base class owns the
 * energy → progress → finish loop, redstone/energy policies and NBT. This subclass computes the
 * recipe context (duration/consumption/floating output) inside {@link #canProcess} and keeps the
 * legacy integer status codes exposed through {@link #welderStatus()}.
 *
 * <p>Deviation: the old buffer ratchets to {@code consumption * 20}; the new registry uses a
 * static 1G FE capacity (large enough for every default recipe), documented in 分析/225.
 */
public final class ArcWelderBehavior extends ProcessingMachineBehavior
    implements MachineRenderStateSource {

    public static final String MACHINE = "machine_arc_welder";
    public static final int INPUT_A = 0;
    public static final int INPUT_B = 1;
    public static final int INPUT_C = 2;
    public static final int OUTPUT = 3;
    public static final int BATTERY = 4;
    public static final int IDENTIFIER = 5;
    public static final int UPGRADE_A = 6;
    public static final int UPGRADE_B = 7;
    public static final int SLOT_COUNT = 8;

    public static final int TANK_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final long DEFAULT_CONSUMPTION = 100L;
    /** Static replacement for the old dynamic {@code max(consumption*20, power)} buffer. */
    public static final long CAPACITY = 1_000_000_000L;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT_A, INPUT_B, INPUT_C -> true;
                case OUTPUT -> false;
                case BATTERY -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case IDENTIFIER -> stack.getItem() instanceof FluidIdentifierItem;
                case UPGRADE_A, UPGRADE_B -> stack.getItem() instanceof UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY || slot == IDENTIFIER ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_A, INPUT_B, INPUT_C)
        .extractAllSides(OUTPUT)
        .build();

    private final HbmFluidTank tank = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.INPUT);
    private final Tanks tanks = new Tanks();

    /** GUI diagnostic: why the machine is or is not running (CMD-193). */
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_RECIPE = 2;
    public static final int STATUS_NO_FLUID = 3;
    public static final int STATUS_OUTPUT_BLOCKED = 4;
    public static final int STATUS_NO_ENERGY = 5;

    private long consumption = DEFAULT_CONSUMPTION;
    private int loadedRecipes;
    private ItemStack displayItem = ItemStack.EMPTY;
    private boolean dirty;

    /** Recipe matched by the current {@link #canProcess} pass (item + fluid). */
    @Nullable
    private ArcWelderRecipe activeRecipe;
    /** Why {@link #canProcess} last returned false; drives {@link #missingInputStatus}. */
    private MachineStatus missingStatus = MachineStatus.NO_INPUT;
    /** Whether any input slot was non-empty during the last {@link #canProcess} pass. */
    private boolean anyInputLast;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank tank() {
        return tank;
    }

    public int processTime() {
        return Math.max(1, duration());
    }

    public long consumption() {
        return consumption;
    }

    /**
     * Legacy integer status code used by {@link ArcWelderMenu} and the NBT save. The base class
     * owns {@code status()}, hence the distinct name (分析/247 §4.5).
     */
    public int welderStatus() {
        return switch (status()) {
            case WORKING -> STATUS_RUNNING;
            case NO_ENERGY -> STATUS_NO_ENERGY;
            case NO_OUTPUT_SPACE -> STATUS_OUTPUT_BLOCKED;
            case NO_FLUID -> STATUS_NO_FLUID;
            case NO_INPUT -> anyInputLast ? STATUS_NO_RECIPE : STATUS_IDLE;
            default -> STATUS_IDLE;
        };
    }

    /** Number of {@code hbm1201machine:arc_welder} recipes the server has loaded. */
    public int loadedRecipes() {
        return loadedRecipes;
    }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return 1;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        // The legacy formula already folds SPEED/POWER/OVERDRIVE in; upgrades() stays NONE.
        return consumption;
    }

    @Override
    protected int workPerTick(MachineHost host) {
        return 1 + upgradeLevel("OVERDRIVE");
    }

    /** Old behaviour: losing power resets the operation instead of pausing it. */
    @Override
    protected boolean resetProgressOnNoEnergy(MachineHost host) {
        return true;
    }

    /** Old tile entity never reacted to redstone, so the Kit pause must stay off. */
    @Override
    protected boolean redstonePaused(MachineHost host) {
        return false;
    }

    @Override
    protected MachineStatus missingInputStatus(MachineHost host) {
        return missingStatus;
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        Level level = host.getLevel();
        if (level == null) return false;
        List<ItemStack> inputs = inputSlots();
        anyInputLast = inputs.stream().anyMatch(stack -> !stack.isEmpty());

        ArcWelderRecipe itemMatch = firstItemMatch(level, inputs);
        if (itemMatch == null) {
            activeRecipe = null;
            // Empty slots are IDLE; non-empty but unmatched slots are NO_RECIPE.
            missingStatus = anyInputLast ? MachineStatus.NO_INPUT : MachineStatus.IDLE;
            // Old code reset the duration/cost when no recipe matched at all.
            setDuration(0);
            consumption = DEFAULT_CONSUMPTION;
            return false;
        }

        // Old RenderArcWelder floats the recipe output above the welding table; update it even
        // when the fluid requirement is still missing.
        ItemStack newDisplay = itemMatch.output();
        if (!ItemStack.matches(newDisplay, displayItem)) {
            displayItem = newDisplay;
            dirty = true;
        }

        ArcWelderRecipe recipe = findRecipe(level, inputs);
        if (recipe == null) {
            activeRecipe = null;
            missingStatus = MachineStatus.NO_FLUID;
            return false;
        }
        activeRecipe = recipe;

        int red = upgradeLevel("SPEED");
        int blue = upgradeLevel("POWER");
        int black = upgradeLevel("OVERDRIVE");
        int processTime = Math.max(1, recipe.duration() - (recipe.duration() * red / 6)
            + (recipe.duration() * blue / 3));
        long cost = recipe.consumption() + (recipe.consumption() * red)
            - (recipe.consumption() * blue / 6);
        consumption = Math.max(1L, (long) (cost * Math.pow(2, black)));
        setDuration(processTime);
        return true;
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        return activeRecipe != null && !outputBlocked(activeRecipe);
    }

    @Override
    protected void finishProcess(MachineHost host) {
        ArcWelderRecipe recipe = activeRecipe;
        if (recipe == null) return;
        activeRecipe = null;
        consumeItems(recipe);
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
        dischargeBattery(be);
        updateTankType();

        if (level.getGameTime() % 20L == 0L) {
            loadedRecipes = level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ARC_WELDER.get()).size();
        }

        super.serverTick(be);

        if (status() == MachineStatus.WORKING) {
            spawnWeldingParticles(be, level);
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private List<ItemStack> inputSlots() {
        List<ItemStack> slots = new ArrayList<>(3);
        slots.add(inventory.getStackInSlot(INPUT_A));
        slots.add(inventory.getStackInSlot(INPUT_B));
        slots.add(inventory.getStackInSlot(INPUT_C));
        return slots;
    }

    /** First recipe whose item inputs match, ignoring its fluid requirement (status display). */
    @Nullable
    private ArcWelderRecipe firstItemMatch(Level level, List<ItemStack> slots) {
        for (ArcWelderRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.ARC_WELDER.get())) {
            if (recipe.matchesInputs(slots)) return recipe;
        }
        return null;
    }

    /** First item-matching recipe whose fluid requirement (if any) is met. */
    @Nullable
    private ArcWelderRecipe findRecipe(Level level, List<ItemStack> slots) {
        for (ArcWelderRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.ARC_WELDER.get())) {
            if (!recipe.matchesInputs(slots)) continue;
            if (hasFluid(recipe)) return recipe;
        }
        return null;
    }

    private boolean hasFluid(ArcWelderRecipe recipe) {
        ArcWelderRecipe.FluidStackSpec spec = recipe.fluid();
        if (spec == null) return true;
        return tank.getFluid() == spec.fluid() && tank.getAmount() >= spec.amount();
    }

    /** Output slot cannot accept one more result. */
    private boolean outputBlocked(ArcWelderRecipe recipe) {
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        ItemStack result = recipe.output();
        if (output.isEmpty()) return false;
        if (!ItemStack.isSameItemSameTags(output, result)) return true;
        return output.getCount() + result.getCount() > output.getMaxStackSize();
    }

    private void consumeItems(ArcWelderRecipe recipe) {
        List<ItemStack> slots = new ArrayList<>(3);
        for (int slot = INPUT_A; slot <= INPUT_C; slot++) slots.add(inventory.getStackInSlot(slot));
        int[] taken = recipe.takeCounts(slots);
        if (taken == null) return; // inputs changed between canProcess and consume
        for (int i = 0; i < taken.length; i++) {
            if (taken[i] <= 0) continue;
            ItemStack stack = inventory.getStackInSlot(INPUT_A + i);
            stack.shrink(taken[i]);
            inventory.setStackInSlot(INPUT_A + i, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        if (recipe.fluid() != null) {
            tank.setAmount(Math.max(0, tank.getAmount() - recipe.fluid().amount()));
        }
        dirty = true;
    }

    private void produce(ArcWelderRecipe recipe) {
        ItemStack result = recipe.output();
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            inventory.setStackInSlot(OUTPUT, result);
        } else {
            output.grow(result.getCount());
            inventory.setStackInSlot(OUTPUT, output);
        }
        dirty = true;
    }

    private void updateTankType() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER);
        Fluid selected = identifier.isEmpty() ? null : FluidIdentifierItem.selectedFluid(identifier);
        if (selected == tank.getFluid()) return;
        // Old FluidTank#setType empties the tank when the type changes. Empty first: an emptied
        // generic tank releases its type, so setting the type has to come last.
        tank.setAmount(0);
        tank.setFluid(selected);
        dirty = true;
    }

    // --- welding visuals (old TE hadron/tau particles + floating recipe output) -----------------

    /**
     * Old {AuxParticlePacketNT} hadron (5 per tick) and tau (every 20 ticks) around the weld spot.
     * Vanilla electric sparks approximate them; the point is the centre of the 3x2x2 body, so it
     * follows the blockstate rotation.
     */
    private void spawnWeldingParticles(MachineHost be, Level level) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        if (level.getGameTime() % 2L != 0L) return;
        double[] center = bodyCenter(be, level);
        boolean burst = level.getGameTime() % 20L == 0L;
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
            center[0], center[1], center[2], burst ? 10 : 5, 0.35, 0.2, 0.35, 0.02);
        if (burst) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                center[0], center[1] - 0.15, center[2], 4, 0.25, 0.15, 0.25, 0.01);
        }
    }

    /** Centre of the machine body in world coordinates (average of the rotated slice cells). */
    private static double[] bodyCenter(MachineHost be, Level level) {
        net.minecraft.core.BlockPos pos = be.getBlockPos();
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
        Direction facing = state.hasProperty(MachineBlock.FACING)
            ? state.getValue(MachineBlock.FACING) : Direction.SOUTH;
        List<net.minecraft.core.BlockPos> cells = SliceManifests.CELLS.get(MACHINE);
        if (cells == null || cells.isEmpty()) {
            return new double[]{pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5};
        }
        double x = 0, y = 0, z = 0;
        for (net.minecraft.core.BlockPos cell : cells) {
            net.minecraft.core.BlockPos offset = SliceMultiblock.worldOffset(cell, facing);
            x += offset.getX();
            y += offset.getY();
            z += offset.getZ();
        }
        int count = cells.size();
        return new double[]{pos.getX() + 0.5 + x / count,
            pos.getY() + 0.8 + y / count,
            pos.getZ() + 0.5 + z / count};
    }

    // --- render state ---------------------------------------------------------------------------

    @Override
    public boolean renderWorking() {
        return status() == MachineStatus.WORKING;
    }

    @Override
    public int renderProgress() {
        return progress();
    }

    @Override
    public int renderDuration() {
        return processTime();
    }

    @Override
    public ItemStack renderDisplayItem() {
        return displayItem;
    }

    private int upgradeLevel(String type) {
        UpgradeType upgradeType = UpgradeType.byName(type);
        if (upgradeType == null) return 0;
        return MachineUpgrades.level(inventory, new int[]{UPGRADE_A, UPGRADE_B}, upgradeType);
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY, stack);
        }
    }

    // --- fluid interface --------------------------------------------------------------------

    @Override
    public IFluidHandler fluidHandler() {
        return tanks;
    }

    @Override
    public Fluid fluidType() {
        return tank.getFluid();
    }

    @Override
    public List<Fluid> fluidTypes() {
        Fluid fluid = tank.getFluid();
        return fluid == null ? List.of() : List.of(fluid);
    }

    /** Old {@code IFluidStandardReceiverMK2}: the tank only ever receives. */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, net.minecraft.core.BlockPos offset,
                                       @Nullable Direction side) {
        return FluidPortRole.INPUT;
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
        return new ArcWelderMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        // New format: base class writes the "processing" compound.
        super.save(tag, be);
        // Legacy root keys kept for external tools and the processing-batch smoke probe.
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "t");
        tag.putInt("progress", progress());
        tag.putInt("processTime", processTime());
        tag.putLong("consumption", consumption);
        tag.putInt("status", welderStatus());
        tag.putInt("loadedRecipes", loadedRecipes);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "t");
        long saved = tag.getLong("consumption");
        consumption = saved > 0 ? saved : DEFAULT_CONSUMPTION;
        loadedRecipes = tag.getInt("loadedRecipes");
        if (tag.contains("processing")) {
            // New format wins; the legacy keys carry the same values.
            super.load(tag, be);
        } else {
            // Old save: only root progress/processTime existed.
            setProgress(tag.getInt("progress"));
            setDuration(tag.getInt("processTime"));
        }
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 1; }
        @Override public @NotNull net.minecraftforge.fluids.FluidStack getFluidInTank(int index) { return tank.getFluidStack(); }
        @Override public int getTankCapacity(int index) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int index, @NotNull net.minecraftforge.fluids.FluidStack stack) { return true; }
        @Override public int fill(net.minecraftforge.fluids.FluidStack resource, FluidAction action) { return tank.fill(resource, action); }
        @Override public @NotNull net.minecraftforge.fluids.FluidStack drain(net.minecraftforge.fluids.FluidStack resource, FluidAction action) { return net.minecraftforge.fluids.FluidStack.EMPTY; }
        @Override public @NotNull net.minecraftforge.fluids.FluidStack drain(int maxDrain, FluidAction action) { return net.minecraftforge.fluids.FluidStack.EMPTY; }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public com.fireflytech.core.api.fluid.FluidPriority getPriority() { return com.fireflytech.core.api.fluid.FluidPriority.NORMAL; }
        @Override public String name() { return "arc_welder"; }
    }
}
