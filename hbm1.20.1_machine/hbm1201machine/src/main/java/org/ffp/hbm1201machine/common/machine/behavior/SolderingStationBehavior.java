package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.SolderingStationMenu;
import org.ffp.hbm1201machine.common.recipe.SolderingRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Soldering station, ported from {@code TileEntityMachineSolderingStation}:
 * <ul>
 *   <li>11 slots: 0-2 toppings, 3-4 PCB, 5 solder, 6 output, 7 battery, 8 fluid identifier,
 *       9-10 upgrades;</li>
 *   <li>8,000 mB input tank, typed by the identifier slot; recipes may require a fluid;</li>
 *   <li>old upgrade formulas: {@code duration - duration*SPEED/6 + duration*POWER/3},
 *       {@code consumption * 2^OVERDRIVE} with {@code +SPEED} and {@code -POWER/6};
 *       OVERDRIVE also adds one progress point per level per tick;</li>
 *   <li>collision-prevention toggle: refuses no-fluid recipes while the tank is non-empty.</li>
 * </ul>
 *
 * <p>Deviation: the old buffer ratchets to {@code max(consumption * 20, power)}; the registry
 * uses a static 5,000,000 FE capacity, enough for the largest soldering recipe (250k FE/t).
 */
public final class SolderingStationBehavior extends ProcessingMachineBehavior {

    public static final String MACHINE = "machine_soldering_station";

    public static final int TOPPING_START = 0;
    public static final int PCB_START = 3;
    public static final int SOLDER = 5;
    public static final int OUTPUT = 6;
    public static final int BATTERY = 7;
    public static final int IDENTIFIER = 8;
    public static final int UPGRADE_A = 9;
    public static final int UPGRADE_B = 10;
    public static final int SLOT_COUNT = 11;

    public static final int TANK_CAPACITY = 8_000;
    public static final int TANK_TIER = 2;
    public static final long CAPACITY = 5_000_000L;
    public static final long IDLE_CONSUMPTION = 100L;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case TOPPING_START, 1, 2, PCB_START, 4, SOLDER -> true;
                case OUTPUT -> false;
                case BATTERY -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case IDENTIFIER -> stack.getItem() instanceof FluidIdentifierItem;
                case UPGRADE_A, UPGRADE_B -> stack.getItem() instanceof UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == OUTPUT || slot == BATTERY || slot == IDENTIFIER ? 64 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Old accessible slots 0-6, extraction only from the output slot. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(TOPPING_START, 1, 2, PCB_START, 4, SOLDER)
        .extractAllSides(OUTPUT)
        .build();

    private final HbmFluidTank tank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final Tanks tanks = new Tanks();

    private long consumption = IDLE_CONSUMPTION;
    private boolean collisionPrevention;
    private boolean dirty;

    @Nullable
    private SolderingRecipe activeRecipe;
    private MachineStatus missingStatus = MachineStatus.IDLE;
    private boolean anyInputLast;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank tank() {
        return tank;
    }

    public long consumption() {
        return consumption;
    }

    public boolean collisionPrevention() {
        return collisionPrevention;
    }

    public void setCollisionPrevention(boolean value) {
        collisionPrevention = value;
        dirty = true;
    }

    public void toggleCollisionPrevention() {
        setCollisionPrevention(!collisionPrevention);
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
        return 1 + upgradeLevel(UpgradeType.OVERDRIVE);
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

        updateTankType();
        List<ItemStack> inputs = inputSlots();
        anyInputLast = inputs.stream().anyMatch(stack -> !stack.isEmpty());

        SolderingRecipe recipe = findRecipe(level, inputs);
        if (recipe == null) {
            activeRecipe = null;
            missingStatus = anyInputLast ? MachineStatus.NO_INPUT : MachineStatus.IDLE;
            setDuration(0);
            consumption = IDLE_CONSUMPTION;
            return false;
        }
        activeRecipe = recipe;

        int red = upgradeLevel(UpgradeType.SPEED);
        int blue = upgradeLevel(UpgradeType.POWER);
        int black = upgradeLevel(UpgradeType.OVERDRIVE);
        setDuration(Math.max(1, recipe.duration() - (recipe.duration() * red / 6)
            + (recipe.duration() * blue / 3)));
        long cost = recipe.consumption() + (recipe.consumption() * red)
            - (recipe.consumption() * blue / 6);
        consumption = Math.max(1L, (long) (cost * Math.pow(2, black)));

        if (recipe.fluid() != null) {
            if (tank.getFluid() != recipe.fluid().fluid()
                || tank.getAmount() < recipe.fluid().amount()) {
                missingStatus = MachineStatus.NO_FLUID;
                return false;
            }
        } else if (collisionPrevention && tank.getAmount() > 0) {
            missingStatus = MachineStatus.IDLE;
            return false;
        }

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
        SolderingRecipe recipe = activeRecipe;
        if (recipe == null) return;
        List<ItemStack> inputs = inputSlots();
        int[] taken = recipe.takeCounts(inputs);
        if (taken == null) return;
        for (int slot = 0; slot < SolderingRecipe.INPUT_SLOTS; slot++) {
            if (taken[slot] <= 0) continue;
            ItemStack stack = inventory.getStackInSlot(slot);
            stack.shrink(taken[slot]);
            inventory.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        if (recipe.fluid() != null) {
            tank.setAmount(Math.max(0, tank.getAmount() - recipe.fluid().amount()));
        }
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
        if (status() == MachineStatus.WORKING && level instanceof ServerLevel server
            && level.getGameTime() % 20L == 0L) {
            BlockPos pos = be.getBlockPos();
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, 3, 0.2D, 0.05D, 0.2D, 0.01D);
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private List<ItemStack> inputSlots() {
        List<ItemStack> slots = new ArrayList<>(SolderingRecipe.INPUT_SLOTS);
        for (int slot = 0; slot < SolderingRecipe.INPUT_SLOTS; slot++) {
            slots.add(inventory.getStackInSlot(slot));
        }
        return slots;
    }

    @Nullable
    private static SolderingRecipe findRecipe(Level level, List<ItemStack> inputs) {
        for (SolderingRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SOLDERING.get())) {
            if (recipe.matchesInputs(inputs)) return recipe;
        }
        return null;
    }

    private boolean outputFits(SolderingRecipe recipe) {
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        ItemStack result = recipe.output();
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void updateTankType() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER);
        Fluid selected = identifier.isEmpty() ? null : FluidIdentifierItem.selectedFluid(identifier);
        if (selected == null || selected == tank.getFluid()) return;
        tank.setAmount(0);
        tank.setFluid(selected);
        dirty = true;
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
        return tank.getFluid();
    }

    @Override
    public List<Fluid> fluidTypes() {
        // Old FluidTank#setType left the tank untyped until an identifier was inserted; the
        // legacy list keeps the input port fillable (PortFluids falls back to it while untyped).
        return com.fireflytech.core.api.fluid.FluidIds.sourceFluids();
    }

    /** Old {@code IFluidStandardReceiverMK2}: the tank only receives. */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.INPUT;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return org.ffp.hbm1201machine.common.machine.PortFluids.forPort(
            FluidPortRole.INPUT, List.of(tank), fluidTypes());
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
        return new SolderingStationMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "t");
        tag.putInt("progress", progress());
        tag.putInt("processTime", Math.max(1, duration()));
        tag.putLong("consumption", consumption);
        tag.putBoolean("collisionPrevention", collisionPrevention);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "t");
        long saved = tag.getLong("consumption");
        consumption = saved > 0 ? saved : IDLE_CONSUMPTION;
        collisionPrevention = tag.getBoolean("collisionPrevention");
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress(tag.getInt("progress"));
            setDuration(tag.getInt("processTime"));
        }
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 1; }
        @Override public @NotNull FluidStack getFluidInTank(int index) { return tank.getFluidStack(); }
        @Override public int getTankCapacity(int index) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) { return true; }
        @Override public int fill(FluidStack resource, FluidAction action) { return tank.fill(resource, action); }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public com.fireflytech.core.api.fluid.FluidPriority getPriority() {
            return com.fireflytech.core.api.fluid.FluidPriority.NORMAL;
        }
        @Override public String name() { return "soldering_station"; }
    }
}
