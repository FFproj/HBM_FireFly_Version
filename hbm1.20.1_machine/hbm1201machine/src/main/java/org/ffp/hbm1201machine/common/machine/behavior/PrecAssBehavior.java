package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.PrecAssMenu;
import org.ffp.hbm1201machine.common.recipe.PrecAssRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Precision assembly machine, ported from {@code TileEntityMachinePrecAss}:
 * <ul>
 *   <li>22 slots: 0 battery, 1 schematic (reserved), 2-3 upgrades, 4-12 inputs, 13-21 outputs;</li>
 *   <li>one 12,000 mB input tank and one 12,000 mB output tank;</li>
 *   <li>position-specific item inputs (old {@code ModuleMachinePrecAss} slot binding);</li>
 *   <li>old upgrade formulas: {@code speed = 1 + min(SPEED,3)/3 + min(OVERDRIVE,3)},
 *       {@code power = 1 - min(POWER,3)*0.25 + min(SPEED,3) + min(OVERDRIVE,3)*10/3};</li>
 *   <li>per-tick energy {@code recipe.power * power} and ticks {@code ceil(duration/speed)}.</li>
 * </ul>
 *
 * <p>Deviations: blueprint pools/recipe selection are replaced by deterministic auto-selection
 * (the same decision as the assembly machine); the tanks are a fixed 12,000 mB instead of the old
 * dynamic {@code max(fill, recipe.fill*2, 4000)}. The old model/animation has no ported OBJ, so the
 * block uses the assembly machine OBJ with the precass texture.
 */
public final class PrecAssBehavior extends ProcessingMachineBehavior implements MachineRenderStateSource {

    public static final String MACHINE = "machine_precass";

    public static final int BATTERY = 0;
    public static final int SCHEMATIC = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int INPUT_START = 4;
    public static final int INPUT_COUNT = 9;
    public static final int OUTPUT_START = 13;
    public static final int OUTPUT_COUNT = 9;
    public static final int SLOT_COUNT = 22;

    public static final int TANK_CAPACITY = 12_000;
    public static final int TANK_TIER = 2;
    public static final long CAPACITY = 5_000_000L;
    public static final long MIN_POWER = 100_000L;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == BATTERY) return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            if (slot == SCHEMATIC) return false; // reserved; blueprint pools are not ported
            if (slot == UPGRADE_A || slot == UPGRADE_B) return stack.getItem() instanceof UpgradeItem;
            return slot >= INPUT_START && slot < INPUT_START + INPUT_COUNT;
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

    /** Old accessible slots 4-21; only 13-21 may be extracted from automation. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_START, INPUT_START + 1, INPUT_START + 2, INPUT_START + 3,
            INPUT_START + 4, INPUT_START + 5, INPUT_START + 6, INPUT_START + 7, INPUT_START + 8)
        .extractAllSides(OUTPUT_START, OUTPUT_START + 1, OUTPUT_START + 2, OUTPUT_START + 3,
            OUTPUT_START + 4, OUTPUT_START + 5, OUTPUT_START + 6, OUTPUT_START + 7, OUTPUT_START + 8)
        .build();

    private final HbmFluidTank inputTank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank outputTank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private long consumption = 100L;
    private boolean dirty;

    @Nullable
    private PrecAssRecipe activeRecipe;
    private MachineStatus missingStatus = MachineStatus.IDLE;
    private boolean anyInputLast;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank inputTank() {
        return inputTank;
    }

    public HbmFluidTank outputTank() {
        return outputTank;
    }

    public long consumption() {
        return consumption;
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

    @Override
    protected boolean resetProgressOnNoEnergy(MachineHost host) {
        return true;
    }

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

        PrecAssRecipe recipe = firstInputMatch(level, inputs);
        if (recipe == null) {
            activeRecipe = null;
            missingStatus = anyInputLast ? MachineStatus.NO_INPUT : MachineStatus.IDLE;
            setDuration(0);
            consumption = 100L;
            return false;
        }
        activeRecipe = recipe;

        if (recipe.fluidInput() != null) {
            if (!acceptInputFluid(recipe.fluidInput())) {
                missingStatus = MachineStatus.NO_FLUID;
                return false;
            }
        }

        int speed = upgradeLevel(UpgradeType.SPEED);
        int powerSaving = upgradeLevel(UpgradeType.POWER);
        int overdrive = upgradeLevel(UpgradeType.OVERDRIVE);
        double speedFactor = 1.0D + Math.min(speed, 3) / 3.0D + Math.min(overdrive, 3);
        double powerFactor = 1.0D - Math.min(powerSaving, 3) * 0.25D
            + Math.min(speed, 3) + Math.min(overdrive, 3) * 10.0D / 3.0D;
        setDuration(Math.max(1, (int) Math.ceil(recipe.duration() / speedFactor)));
        consumption = Math.max(1L, Math.round(recipe.power() * powerFactor));

        if (!outputFits(recipe)) {
            missingStatus = MachineStatus.NO_OUTPUT_SPACE;
            return false;
        }
        missingStatus = MachineStatus.NO_INPUT;
        return true;
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        return activeRecipe != null && outputFits(activeRecipe);
    }

    @Override
    protected void finishProcess(MachineHost host) {
        PrecAssRecipe recipe = activeRecipe;
        if (recipe == null) return;

        List<PrecAssRecipe.IngredientSpec> specs = recipe.inputs();
        for (int i = 0; i < specs.size(); i++) {
            ItemStack stack = inventory.getStackInSlot(INPUT_START + i);
            stack.shrink(specs.get(i).count());
            inventory.setStackInSlot(INPUT_START + i,
                stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        if (recipe.fluidInput() != null) {
            inputTank.setAmount(Math.max(0, inputTank.getAmount() - recipe.fluidInput().amount()));
        }

        List<ItemStack> outputs = recipe.outputs();
        for (int i = 0; i < outputs.size(); i++) {
            ItemStack result = outputs.get(i);
            if (result.isEmpty()) continue;
            ItemStack existing = inventory.getStackInSlot(OUTPUT_START + i);
            if (existing.isEmpty()) {
                inventory.setStackInSlot(OUTPUT_START + i, result);
            } else {
                existing.grow(result.getCount());
                inventory.setStackInSlot(OUTPUT_START + i, existing);
            }
        }
        if (recipe.fluidOutput() != null) {
            PrecAssRecipe.FluidSpec fluid = recipe.fluidOutput();
            if (outputTank.getFluid() != fluid.fluid()) {
                outputTank.setAmount(0);
                outputTank.setFluid(fluid.fluid());
            }
            outputTank.setAmount(outputTank.getAmount() + fluid.amount());
        }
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
        super.serverTick(be);
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private List<ItemStack> inputSlots() {
        List<ItemStack> slots = new ArrayList<>(INPUT_COUNT);
        for (int i = 0; i < INPUT_COUNT; i++) slots.add(inventory.getStackInSlot(INPUT_START + i));
        return slots;
    }

    /** First recipe whose item/fluid inputs match, ignoring output fit. */
    @Nullable
    private static PrecAssRecipe firstInputMatch(Level level, List<ItemStack> inputs) {
        for (PrecAssRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PRECASS.get())) {
            if (!itemInputsMatch(recipe, inputs)) continue;
            return recipe;
        }
        return null;
    }

    private static boolean itemInputsMatch(PrecAssRecipe recipe, List<ItemStack> inputs) {
        List<PrecAssRecipe.IngredientSpec> specs = recipe.inputs();
        if (specs.size() > inputs.size()) return false;
        for (int i = 0; i < specs.size(); i++) {
            ItemStack stack = inputs.get(i);
            PrecAssRecipe.IngredientSpec spec = specs.get(i);
            if (stack.isEmpty() || !spec.ingredient().test(stack)
                || stack.getCount() < spec.count()) {
                return false;
            }
        }
        return true;
    }

    /** Old {@code setupTanks}: a fluid recipe conforms the input tank (and rejects other fluids). */
    private boolean acceptInputFluid(PrecAssRecipe.FluidSpec spec) {
        if (inputTank.getFluid() == spec.fluid()) {
            return inputTank.getAmount() >= spec.amount();
        }
        if (inputTank.getAmount() > 0) return false;
        inputTank.setFluid(spec.fluid());
        return inputTank.getAmount() >= spec.amount();
    }

    private boolean outputFits(PrecAssRecipe recipe) {
        if (recipe.fluidInput() != null && inputTank.getFluid() != recipe.fluidInput().fluid()
            && inputTank.getAmount() > 0) {
            return false;
        }
        PrecAssRecipe.FluidSpec fluid = recipe.fluidOutput();
        if (fluid != null) {
            if (outputTank.getFluid() != fluid.fluid() && outputTank.getAmount() > 0) return false;
            if (outputTank.getFluid() == fluid.fluid()
                && outputTank.getAmount() + fluid.amount() > outputTank.getCapacity()) {
                return false;
            }
        }
        List<ItemStack> outputs = recipe.outputs();
        for (int i = 0; i < outputs.size(); i++) {
            ItemStack result = outputs.get(i);
            if (result.isEmpty()) continue;
            ItemStack existing = inventory.getStackInSlot(OUTPUT_START + i);
            if (existing.isEmpty()) continue;
            if (!ItemStack.isSameItemSameTags(existing, result)) return false;
            if (existing.getCount() + result.getCount() > existing.getMaxStackSize()) return false;
        }
        return true;
    }

    private int upgradeLevel(UpgradeType type) {
        return MachineUpgrades.level(inventory, new int[]{UPGRADE_A, UPGRADE_B}, type);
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
    @Nullable
    public Fluid fluidType() {
        return inputTank.getFluid();
    }

    @Override
    public List<Fluid> fluidTypes() {
        return FluidIds.sourceFluids();
    }

    /** Old {@code IFluidStandardTransceiverMK2}. */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.BOTH;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(FluidPortRole.BOTH, List.of(inputTank, outputTank), fluidTypes());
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
        return new PrecAssMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        inputTank.writeTo(tag, "t0");
        outputTank.writeTo(tag, "t1");
        tag.putInt("progress", progress());
        tag.putInt("processTime", Math.max(1, duration()));
        tag.putLong("consumption", consumption);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        inputTank.readFrom(tag, "t0");
        outputTank.readFrom(tag, "t1");
        long saved = tag.getLong("consumption");
        consumption = saved > 0 ? saved : 100L;
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress(tag.getInt("progress"));
            setDuration(tag.getInt("processTime"));
        }
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            return index == 0 ? inputTank.getFluidStack() : outputTank.getFluidStack();
        }
        @Override public int getTankCapacity(int index) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return index == 0;
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return inputTank.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return outputTank.drainInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return outputTank.drainInternal(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public com.fireflytech.core.api.fluid.FluidPriority getPriority() {
            return com.fireflytech.core.api.fluid.FluidPriority.NORMAL;
        }
        @Override public String name() { return "precass"; }
    }    // --- MachineRenderStateSource ---
    @Override public boolean renderWorking() { return status() == MachineStatus.WORKING; }
    @Override public int renderProgress() { return progress(); }
    @Override public int renderDuration() { return duration(); }


}
