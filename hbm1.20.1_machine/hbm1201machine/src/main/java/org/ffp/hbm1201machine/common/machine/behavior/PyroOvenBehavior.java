package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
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
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.PyroOvenMenu;
import org.ffp.hbm1201machine.common.recipe.PyroOvenRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Pyrolysis oven, ported from {@code TileEntityMachinePyroOven}:
 * <ul>
 *   <li>six slots: 0 battery, 1 input, 2 output, 3 fluid identifier, 4-5 upgrades;</li>
 *   <li>two 24,000 mB tanks (generic input typed by the identifier, generic output);</li>
 *   <li>10M FE buffer, base cost 10,000 FE/t; the old formulas
 *       {@code consumption = 10k*(SPEED+2*OVERDRIVE+1)^2/(POWER+1)} and
 *       {@code ticks = max((duration - duration*SPEED/4)/(2*OVERDRIVE+1), 1)};</li>
 *   <li>recipe matching: a fluid recipe requires the matching tank type, a recipe without an
 *       input item requires the item slot to be empty (old {@code doesRecipeMatch}).</li>
 * </ul>
 */
public final class PyroOvenBehavior extends ProcessingMachineBehavior {

    public static final String MACHINE = "machine_pyrooven";

    public static final int BATTERY = 0;
    public static final int INPUT = 1;
    public static final int OUTPUT = 2;
    public static final int IDENTIFIER = 3;
    public static final int UPGRADE_A = 4;
    public static final int UPGRADE_B = 5;
    public static final int SLOT_COUNT = 6;

    public static final int TANK_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 10_000_000L;
    public static final int BASE_CONSUMPTION = 10_000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case INPUT -> true;
                case OUTPUT -> false;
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

    /** Old accessible slots {1, 2}: input in, output out. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT)
        .extractAllSides(OUTPUT)
        .build();

    private final HbmFluidTank inputTank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank outputTank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private int consumption = BASE_CONSUMPTION;
    private boolean dirty;

    @Nullable
    private PyroOvenRecipe activeRecipe;
    @Nullable
    private PyroOvenRecipe lastValidRecipe;
    private MachineStatus missingStatus = MachineStatus.IDLE;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank inputTank() {
        return inputTank;
    }

    public HbmFluidTank outputTank() {
        return outputTank;
    }

    public int consumption() {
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
        applyIdentifier();

        PyroOvenRecipe recipe = matchingRecipe(level);
        if (recipe == null) {
            activeRecipe = null;
            missingStatus = MachineStatus.NO_INPUT;
            setDuration(0);
            consumption = BASE_CONSUMPTION;
            return false;
        }
        activeRecipe = recipe;

        int speed = upgradeLevel(UpgradeType.SPEED);
        int powerSaving = upgradeLevel(UpgradeType.POWER);
        int overdrive = upgradeLevel(UpgradeType.OVERDRIVE);
        int ticks = Math.max((recipe.duration() - speed * (recipe.duration() / 4))
            / (overdrive * 2 + 1), 1);
        setDuration(ticks);
        consumption = getConsumption(speed + overdrive * 2, powerSaving);

        if (recipe.inputFluid() != null) {
            if (inputTank.getFluid() != recipe.inputFluid().fluid()
                || inputTank.getAmount() < recipe.inputFluid().amount()) {
                missingStatus = MachineStatus.NO_FLUID;
                return false;
            }
        }
        if (recipe.inputItem() != null) {
            ItemStack input = inventory.getStackInSlot(INPUT);
            if (input.isEmpty() || !recipe.inputItem().ingredient().test(input)
                || input.getCount() < recipe.inputItem().count()) {
                missingStatus = MachineStatus.NO_INPUT;
                return false;
            }
        } else if (!inventory.getStackInSlot(INPUT).isEmpty()) {
            missingStatus = MachineStatus.NO_INPUT;
            return false;
        }

        if (!outputFits(recipe)) {
            missingStatus = MachineStatus.NO_OUTPUT_SPACE;
            return false;
        }
        return true;
    }

    @Override
    protected void finishProcess(MachineHost host) {
        PyroOvenRecipe recipe = activeRecipe;
        if (recipe == null) return;

        ItemStack outputItem = recipe.outputItem();
        if (outputItem != null && !outputItem.isEmpty()) {
            ItemStack output = inventory.getStackInSlot(OUTPUT);
            if (output.isEmpty()) {
                inventory.setStackInSlot(OUTPUT, outputItem);
            } else {
                output.grow(outputItem.getCount());
                inventory.setStackInSlot(OUTPUT, output);
            }
        }
        if (recipe.outputFluid() != null) {
            if (outputTank.getFluid() != recipe.outputFluid().fluid()) {
                outputTank.setAmount(0);
                outputTank.setFluid(recipe.outputFluid().fluid());
            }
            outputTank.setAmount(outputTank.getAmount() + recipe.outputFluid().amount());
        }
        if (recipe.inputItem() != null) {
            ItemStack input = inventory.getStackInSlot(INPUT);
            input.shrink(recipe.inputItem().count());
            inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
        }
        if (recipe.inputFluid() != null) {
            inputTank.setAmount(Math.max(0, inputTank.getAmount() - recipe.inputFluid().amount()));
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
        // Old TileEntityMachinePyroOven: pollute(SOOT, SOOT_PER_SECOND) every processing tick
        // (steady-state smoke-tank overflow equals a direct emission).
        if (status() == MachineStatus.WORKING) {
            PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.04F);
        }
        if (status() == MachineStatus.WORKING && level instanceof ServerLevel server
            && level.getGameTime() % 10L == 0L) {
            BlockPos pos = be.getBlockPos();
            server.sendParticles(ParticleTypes.CLOUD,
                pos.getX() + 0.5D, pos.getY() + 3.0D, pos.getZ() + 0.5D,
                1, 0.4D, 0.05D, 0.4D, 0.01D);
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Old static {@code getConsumption(speed, powerSaving)}. */
    public static int getConsumption(int speed, int powerSaving) {
        return (int) (BASE_CONSUMPTION * Math.pow(speed + 1, 2)) / (powerSaving + 1);
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER);
        if (identifier.isEmpty()) return;
        Fluid selected = FluidIdentifierItem.selectedFluid(identifier);
        if (selected == null || selected == inputTank.getFluid()) return;
        // Old FluidTank#setType: changing the type empties the tank.
        inputTank.setAmount(0);
        inputTank.setFluid(selected);
        dirty = true;
    }

    @Nullable
    private PyroOvenRecipe matchingRecipe(Level level) {
        if (lastValidRecipe != null && matches(lastValidRecipe)) return lastValidRecipe;
        for (PyroOvenRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PYROOVEN.get())) {
            if (matches(recipe)) {
                lastValidRecipe = recipe;
                return recipe;
            }
        }
        return null;
    }

    /** Old {@code doesRecipeMatch} (input type + item presence only). */
    private boolean matches(PyroOvenRecipe recipe) {
        PyroOvenRecipe.FluidSpec fluid = recipe.inputFluid();
        if (fluid != null && inputTank.getFluid() != fluid.fluid()) return false;
        ItemStack slot = inventory.getStackInSlot(INPUT);
        if (recipe.inputItem() != null) {
            return !slot.isEmpty() && recipe.inputItem().ingredient().test(slot);
        }
        return slot.isEmpty();
    }

    private boolean outputFits(PyroOvenRecipe recipe) {
        PyroOvenRecipe.FluidSpec fluid = recipe.outputFluid();
        if (fluid != null) {
            if (outputTank.getFluid() != fluid.fluid() && outputTank.getAmount() > 0) return false;
            if (outputTank.getFluid() == fluid.fluid()
                && outputTank.getAmount() + fluid.amount() > outputTank.getCapacity()) {
                return false;
            }
        }
        ItemStack out = recipe.outputItem();
        if (out != null && !out.isEmpty()) {
            ItemStack existing = inventory.getStackInSlot(OUTPUT);
            if (!existing.isEmpty()) {
                if (!ItemStack.isSameItemSameTags(existing, out)) return false;
                if (existing.getCount() + out.getCount() > existing.getMaxStackSize()) return false;
            }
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

    /** Old {@code IFluidStandardTransceiverMK2}: every port can fill and drain. */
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
        return new PyroOvenMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        inputTank.writeTo(tag, "t0");
        outputTank.writeTo(tag, "t1");
        tag.putInt("prog", progress());
        tag.putInt("processTime", Math.max(1, duration()));
        tag.putInt("consumption", consumption);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        inputTank.readFrom(tag, "t0");
        outputTank.readFrom(tag, "t1");
        int saved = tag.getInt("consumption");
        consumption = saved > 0 ? saved : BASE_CONSUMPTION;
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress(tag.getInt("prog"));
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
        @Override public String name() { return "pyrooven"; }
    }
}
