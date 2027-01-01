package org.ffp.hbm1201machine.common.machine.behavior;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortConfig;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.menu.BlastFurnaceMenu;
import org.ffp.hbm1201machine.common.recipe.BlastFurnaceRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code TileEntityMachineBlastFurnace}: the tall NT blast furnace.
 *
 * <ul>
 *   <li>slots: fuel 0, upper input 1, lower input 2, output 3 (the second output slot of the old
 *       GUI is unused because the ported recipe type has one result);</li>
 *   <li>coal burns for 1,600 TU, each operation costs 800 TU;</li>
 *   <li>airblast is pumped in, boosts speed up to 5x and decays by 5% per tick;</li>
 *   <li>every operation vents 8 mB/t of flue gas over its duration;</li>
 *   <li>two order-independent item inputs matched against {@code hbm1201machine:blast_furnace}.</li>
 * </ul>
 */
public final class BlastFurnaceBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_blast_furnace";

    public static final int FUEL = 0;
    public static final int INPUT_UPPER = 1;
    public static final int INPUT_LOWER = 2;
    public static final int OUTPUT = 3;
    public static final int SLOT_COUNT = 4;

    /** Old FUEL_COAL = 200 * 8; each operation burns FUEL_RATE = 800. */
    public static final int MAX_FUEL = 19_200;
    public static final int FUEL_PER_OPERATION = 800;
    public static final int PROCESS_TIME = 400;
    public static final int TANK_CAPACITY = 4_000;
    public static final int FLUE_GAS_PER_TICK = 8;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT_UPPER, INPUT_LOWER -> true;
                case FUEL -> fuelValue(stack) > 0;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_UPPER, INPUT_LOWER, FUEL)
        .extractAllSides(OUTPUT)
        .build();

    private final HbmFluidTank airblast =
        new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank flue =
        new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private int progress;
    private int fuel;
    private boolean processing;
    private boolean dirty;

    public BlastFurnaceBehavior() {
        airblast.setFluid(fluid("airblast"));
        flue.setFluid(fluid("flue"));
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int progress() {
        return progress;
    }

    public int fuel() {
        return fuel;
    }

    public boolean isProcessing() {
        return processing;
    }

    public HbmFluidTank airblastTank() {
        return airblast;
    }

    public HbmFluidTank flueTank() {
        return flue;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        intakeFuel();

        // Old airblast dissipation: 5% per tick, truncating.
        if (airblast.getAmount() > 0) {
            airblast.setAmount((int) (airblast.getAmount() * 0.95D));
        }

        processing = false;
        if (canProcess(level)) {
            int speed = speed();
            progress += speed;
            processing = true;
            if (progress >= PROCESS_TIME) {
                progress -= PROCESS_TIME;
                fuel = Math.max(0, fuel - FUEL_PER_OPERATION);
                produce(level);
                int flueAmount = FLUE_GAS_PER_TICK * (PROCESS_TIME / speed);
                if (flue.getAmount() < flue.getCapacity()) {
                    flue.setAmount(Math.min(flue.getCapacity(),
                        flue.getAmount() + flueAmount));
                }
                dirty = true;
            }
        } else {
            progress = 0;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Old speed: 1 + airblast fill * 8 / capacity, clamped to 1..5. */
    private int speed() {
        int boost = airblast.getAmount() * 8 / airblast.getCapacity();
        return Math.max(1, Math.min(5, 1 + boost));
    }

    private void intakeFuel() {
        ItemStack stack = inventory.getStackInSlot(FUEL);
        int value = fuelValue(stack) * 8;
        if (value <= 0 || fuel > MAX_FUEL - value) return;
        fuel += value;
        ItemStack remainder = stack.getCount() <= 1
            ? stack.getItem().getCraftingRemainingItem(stack)
            : stack.copyWithCount(stack.getCount() - 1);
        inventory.setStackInSlot(FUEL, remainder == null ? ItemStack.EMPTY : remainder);
        dirty = true;
    }

    private boolean canProcess(Level level) {
        if (fuel < FUEL_PER_OPERATION) return false;
        ItemStack upper = inventory.getStackInSlot(INPUT_UPPER);
        ItemStack lower = inventory.getStackInSlot(INPUT_LOWER);
        if (upper.isEmpty() || lower.isEmpty()) return false;
        BlastFurnaceRecipe recipe = findRecipe(level, upper, lower);
        if (recipe == null) return false;
        ItemStack output = recipe.result();
        ItemStack existing = inventory.getStackInSlot(OUTPUT);
        if (existing.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(existing, output)) return false;
        return existing.getCount() + output.getCount() <= existing.getMaxStackSize();
    }

    private void produce(Level level) {
        ItemStack upper = inventory.getStackInSlot(INPUT_UPPER);
        ItemStack lower = inventory.getStackInSlot(INPUT_LOWER);
        BlastFurnaceRecipe recipe = findRecipe(level, upper, lower);
        if (recipe == null) return;
        int[] take = recipe.takeCounts(upper, lower);
        if (take == null) return;
        ItemStack output = recipe.result();
        ItemStack existing = inventory.getStackInSlot(OUTPUT);
        if (existing.isEmpty()) {
            inventory.setStackInSlot(OUTPUT, output);
        } else {
            existing.grow(output.getCount());
            inventory.setStackInSlot(OUTPUT, existing);
        }
        upper.shrink(take[0]);
        lower.shrink(take[1]);
        inventory.setStackInSlot(INPUT_UPPER, upper.isEmpty() ? ItemStack.EMPTY : upper);
        inventory.setStackInSlot(INPUT_LOWER, lower.isEmpty() ? ItemStack.EMPTY : lower);
        dirty = true;
    }

    @Nullable
    private BlastFurnaceRecipe findRecipe(Level level, ItemStack upper, ItemStack lower) {
        for (BlastFurnaceRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.BLAST_FURNACE.get())) {
            if (recipe.matchesStacks(upper, lower)) return recipe;
        }
        return null;
    }

    /** Same old {@code getItemPower} table as the DiFurnace; coal = 200 (x8 = 1,600 TU). */
    public static int fuelValue(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return switch (path) {
            case "coal" -> 200;
            case "coal_block" -> 2_000;
            case "lava_bucket" -> 12_800;
            case "blaze_rod" -> 1_000;
            case "blaze_powder" -> 300;
            case "lignite" -> 150;
            case "powder_lignite" -> 150;
            case "powder_coal" -> 200;
            case "coke", "coke_coal", "coke_lignite", "coke_petroleum" -> 400;
            case "solid_fuel" -> 400;
            default -> 0;
        };
    }

    @Override
    public ItemStackHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tanks;
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return portConfig.view(side, airblast, flue, tanks);
    }

    @Override @Nullable public Fluid fluidType() { return airblast.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return FluidIds.sourceFluids(); }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return portConfig.roleForPorts(List.of(), side, airblast, flue, tanks);
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return org.ffp.hbm1201machine.common.machine.PortFluids.forPort(
            fluidPortRole(be, offset, null), List.of(airblast, flue), fluidTypes());
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new BlastFurnaceMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§6Fuel: §f" + fuel + " / " + MAX_FUEL + " TU",
            "§7Progress: §f" + progress + " / " + PROCESS_TIME,
            "§bAir: §f" + airblast.getAmount() + " mB",
            "§8Flue: §f" + flue.getAmount() + " mB");
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(processing ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("fuel", fuel);
        tag.putInt("progress", progress);
        airblast.writeTo(tag, "airblast");
        flue.writeTo(tag, "flue");
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        fuel = Math.max(0, Math.min(MAX_FUEL, tag.getInt("fuel")));
        progress = Math.max(0, tag.getInt("progress"));
        airblast.readFrom(tag, "airblast");
        flue.readFrom(tag, "flue");
        if (airblast.getFluid() == null || airblast.getFluid() == Fluids.EMPTY) {
            airblast.setFluid(fluid("airblast"));
        }
        if (flue.getFluid() == null || flue.getFluid() == Fluids.EMPTY) {
            flue.setFluid(fluid("flue"));
        }
        portConfig.load(tag);
    }

    private static Fluid fluid(String path) {
        return FluidIds.byNameOrWaterWithNamespace(path, "hbm1201resource");
    }

    /** Two-tank external view (airblast fill, flue drain). */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? airblast.getFluidStack() : flue.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 0 ? airblast.getCapacity() : flue.getCapacity();
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 && airblast.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return airblast.fillInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return flue.drainInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return flue.drainInternal(maxDrain, action);
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "blast_furnace"; }
    }
}
