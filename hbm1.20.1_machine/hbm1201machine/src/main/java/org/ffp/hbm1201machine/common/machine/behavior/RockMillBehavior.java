package org.ffp.hbm1201machine.common.machine.behavior;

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
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.menu.RockMillMenu;
import org.ffp.hbm1201machine.common.recipe.RockMillRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Rock mill, ported from {@code TileEntityMachineRockMill} + {@code ModuleMachineRockMill}.
 *
 * <ul>
 *   <li>old 5x3x5 dummyable folded into one block (port convention); the whole OBJ is rendered;</li>
 *   <li>eight slots: battery 0, reserved schematic 1, inputs 2..4, outputs 5..7;</li>
 *   <li>one 4,000 mB input tank and one 4,000 mB output tank;</li>
 *   <li>recipes are data-driven ({@code hbm1201machine:rock_mill}); the old blueprint pools and
 *       manual selector are replaced by deterministic auto-selection, like the port's other
 *       processing machines;</li>
 *   <li>25 FE/t, 100/200-tick recipes; the weighted chance pool awards exactly one item.</li>
 * </ul>
 */
public final class RockMillBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_rockmill";

    public static final int BATTERY_SLOT = 0;
    public static final int SCHEMATIC_SLOT = 1;
    public static final int INPUT_START = 2;
    public static final int INPUT_END = 4; // inclusive
    public static final int OUTPUT_START = 5;
    public static final int OUTPUT_END = 7; // inclusive
    public static final int SLOT_COUNT = 8;

    public static final int TANK_CAPACITY = 4_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 2_500L;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == BATTERY_SLOT) {
                return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
            if (slot == SCHEMATIC_SLOT) return false; // reserved; blueprint pools are not ported
            return slot >= INPUT_START && slot <= INPUT_END;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT || slot == SCHEMATIC_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_START, INPUT_START + 1, INPUT_START + 2)
        .extractAllSides(OUTPUT_START, OUTPUT_START + 1, OUTPUT_START + 2)
        .build();

    // Both tanks are BOTH internally so the behaviour can fill the output and drain the input;
    // the external Tanks view narrows tank 0 to fill-only and tank 1 to drain-only.
    private final HbmFluidTank inputTank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.BOTH);
    private final HbmFluidTank outputTank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.BOTH);
    private final Tanks tanks = new Tanks();

    @Nullable private RockMillRecipe recipe;
    private int progress;
    private boolean running;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank() { return inputTank; }
    public HbmFluidTank outputTank() { return outputTank; }
    public int progress() { return progress; }
    public int duration() { return recipe == null ? 0 : recipe.duration(); }
    public boolean isRunning() { return running; }
    @Nullable public RockMillRecipe selectedRecipe() { return recipe; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        recipe = findRecipe(level);
        running = false;
        if (recipe == null) {
            progress = 0;
            return;
        }

        long cost = recipe.power();
        if (be.getEnergyStoredLong() < cost) {
            progress = 0;
            return;
        }

        be.extractEnergyLong(cost);
        running = true;
        progress++;
        if (progress >= recipe.duration()) {
            if (produce(level, recipe)) {
                progress = 0;
            } else {
                // Keep the finished recipe pending until the output slots/tank have room.
                progress = recipe.duration();
            }
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Nullable
    private RockMillRecipe findRecipe(Level level) {
        boolean hasItems = false;
        for (int slot = INPUT_START; slot <= INPUT_END; slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                hasItems = true;
                break;
            }
        }
        // Auto-selection must not fall through to a fluid-only recipe while items wait in the
        // input slots (otherwise sand + colloid would run rock.colloid and ignore rock.clay).
        RockMillRecipe best = null;
        int bestScore = -1;
        for (RockMillRecipe candidate
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ROCK_MILL.get())) {
            if (hasItems && candidate.itemInputs().isEmpty()) continue;
            if (!matchesItems(candidate) || !matchesFluid(candidate)) continue;
            int score = candidate.itemInputs().size() * 10;
            for (int count : candidate.itemInputCounts()) score += count;
            if (score > bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }

    private boolean matchesItems(RockMillRecipe candidate) {
        int[] remaining = new int[3];
        for (int i = 0; i < 3; i++) {
            remaining[i] = inventory.getStackInSlot(INPUT_START + i).getCount();
        }
        for (int input = 0; input < candidate.itemInputs().size(); input++) {
            int need = candidate.itemInputCounts().get(input);
            var ingredient = candidate.itemInputs().get(input);
            for (int slot = 0; slot < 3 && need > 0; slot++) {
                ItemStack stack = inventory.getStackInSlot(INPUT_START + slot);
                if (remaining[slot] <= 0 || !ingredient.test(stack)) continue;
                int take = Math.min(need, remaining[slot]);
                remaining[slot] -= take;
                need -= take;
            }
            if (need > 0) return false;
        }
        return true;
    }

    private boolean matchesFluid(RockMillRecipe candidate) {
        FluidStack fluidInput = candidate.fluidInput();
        if (fluidInput.isEmpty()) return true;
        return com.fireflytech.core.api.fluid.FluidIds.isSame(
                inputTank.getFluid(), fluidInput.getFluid())
            && inputTank.getAmount() >= fluidInput.getAmount();
    }

    /** Consumes inputs, rolls the chance pool and inserts everything into slots 5..7 / the output tank. */
    private boolean produce(Level level, RockMillRecipe active) {
        ItemStack chance = rollChance(level, active);
        List<ItemStack> results = new ArrayList<>(active.itemOutputs());
        if (!chance.isEmpty()) results.add(chance);
        if (!canOutput(results)) return false;

        FluidStack fluidOutput = active.fluidOutput();
        if (!fluidOutput.isEmpty()) {
            FluidStack current = outputTank.getFluidStack();
            if (!current.isEmpty() && !current.isFluidEqual(fluidOutput)) return false;
            if (outputTank.getAmount() + fluidOutput.getAmount() > TANK_CAPACITY) return false;
        }

        consumeItems(active);
        if (!active.fluidInput().isEmpty()) {
            inputTank.setAmount(Math.max(0,
                inputTank.getAmount() - active.fluidInput().getAmount()));
        }
        for (ItemStack result : results) insertOutput(result);
        if (!fluidOutput.isEmpty()) {
            outputTank.fill(fluidOutput, IFluidHandler.FluidAction.EXECUTE);
        }
        dirty = true;
        return true;
    }

    private ItemStack rollChance(Level level, RockMillRecipe active) {
        if (active.chanceOutputs().isEmpty()) return ItemStack.EMPTY;
        int total = 0;
        for (RockMillRecipe.ChanceOutput output : active.chanceOutputs()) {
            total += output.weight();
        }
        int roll = level.random.nextInt(Math.max(1, total));
        int cursor = 0;
        for (RockMillRecipe.ChanceOutput output : active.chanceOutputs()) {
            cursor += output.weight();
            if (roll < cursor) return output.stack().copy();
        }
        return active.chanceOutputs().get(active.chanceOutputs().size() - 1).stack().copy();
    }

    private boolean canOutput(List<ItemStack> results) {
        List<ItemStack> planned = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            planned.add(inventory.getStackInSlot(OUTPUT_START + i).copy());
        }
        for (ItemStack result : results) {
            boolean placed = false;
            for (int slot = 0; slot < 3; slot++) {
                ItemStack existing = planned.get(slot);
                int limit = Math.min(inventory.getSlotLimit(OUTPUT_START + slot),
                    result.getMaxStackSize());
                if (existing.isEmpty()) {
                    if (result.getCount() <= limit) {
                        planned.set(slot, result.copy());
                        placed = true;
                        break;
                    }
                } else if (ItemStack.isSameItemSameTags(existing, result)
                        && existing.getCount() + result.getCount() <= limit) {
                    existing.grow(result.getCount());
                    placed = true;
                    break;
                }
            }
            if (!placed) return false;
        }
        return true;
    }

    private void insertOutput(ItemStack stack) {
        for (int slot = 0; slot < 3; slot++) {
            if (ItemSlotUtil.insert(inventory, OUTPUT_START + slot, stack)) return;
        }
    }

    private void consumeItems(RockMillRecipe active) {
        int[] remaining = new int[3];
        for (int i = 0; i < 3; i++) {
            remaining[i] = inventory.getStackInSlot(INPUT_START + i).getCount();
        }
        for (int input = 0; input < active.itemInputs().size(); input++) {
            int need = active.itemInputCounts().get(input);
            var ingredient = active.itemInputs().get(input);
            for (int slot = 0; slot < 3 && need > 0; slot++) {
                ItemStack stack = inventory.getStackInSlot(INPUT_START + slot);
                if (remaining[slot] <= 0 || !ingredient.test(stack)) continue;
                int take = Math.min(need, remaining[slot]);
                remaining[slot] -= take;
                need -= take;
            }
        }
        for (int slot = 0; slot < 3; slot++) {
            ItemStack stack = inventory.getStackInSlot(INPUT_START + slot);
            int left = remaining[slot];
            inventory.setStackInSlot(INPUT_START + slot,
                left <= 0 ? ItemStack.EMPTY : stack.copyWithCount(left));
        }
        dirty = true;
    }

    @Override
    public IItemHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public IFluidHandler fluidHandler() { return tanks; }

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, net.minecraft.core.BlockPos offset,
                                       @Nullable Direction side) {
        return FluidPortRole.BOTH;
    }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> types = new ArrayList<>(2);
        Fluid input = inputTank.getFluid();
        if (input != null) types.add(input);
        Fluid output = outputTank.getFluid();
        if (output != null && output != input) types.add(output);
        return types;
    }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new RockMillMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Progress: §f" + progress + " / " + duration(),
            "§7Input: §f" + inputTank.getAmount() + " / " + TANK_CAPACITY + " mB",
            "§7Output: §f" + outputTank.getAmount() + " / " + TANK_CAPACITY + " mB",
            "§7State: " + (running ? "§aGrinding" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        inputTank.writeTo(tag, "input_tank");
        outputTank.writeTo(tag, "output_tank");
        tag.putInt("progress", progress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        inputTank.readFrom(tag, "input_tank");
        outputTank.readFrom(tag, "output_tank");
        progress = Math.max(0, tag.getInt("progress"));
    }

    /** External view: tank 0 is the input (fill only), tank 1 the output (drain only). */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? inputTank.getFluidStack() : outputTank.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 && inputTank.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return inputTank.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return outputTank.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return outputTank.drain(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public String name() { return "rock_mill"; }
    }
}
