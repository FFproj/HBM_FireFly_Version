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
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.menu.PurexMenu;
import org.ffp.hbm1201machine.common.recipe.PurexRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * PUREX reprocessing plant, ported from {@code TileEntityMachinePUREX} +
 * {@code ModuleMachinePUREX}.
 *
 * <ul>
 *   <li>old 5x5x5 dummyable folded into one block (port convention);</li>
 *   <li>13 slots: battery 0, reserved schematic 1, upgrades 2/3, inputs 4..6, outputs 7..12;</li>
 *   <li>three 24,000 mB input tanks and one 24,000 mB output tank;</li>
 *   <li>SPEED/POWER/OVERDRIVE upgrades follow the old speed/power multipliers;</li>
 *   <li>recipes are data-driven ({@code hbm1201machine:purex}); the old selector/blueprint
 *       pools are replaced by deterministic auto-selection.</li>
 * </ul>
 */
public final class PurexBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_purex";

    public static final int BATTERY_SLOT = 0;
    public static final int SCHEMATIC_SLOT = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int INPUT_START = 4;
    public static final int INPUT_END = 6;
    public static final int OUTPUT_START = 7;
    public static final int OUTPUT_END = 12;
    public static final int SLOT_COUNT = 13;

    public static final int TANK_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 1_000_000L;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == BATTERY_SLOT) {
                return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
            if (slot == SCHEMATIC_SLOT) return false; // reserved; blueprint pools are not ported
            if (slot == UPGRADE_A || slot == UPGRADE_B) return stack.getItem() instanceof UpgradeItem;
            return slot >= INPUT_START && slot <= INPUT_END;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot <= UPGRADE_B ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_START, INPUT_START + 1, INPUT_START + 2)
        .extractAllSides(OUTPUT_START, OUTPUT_START + 1, OUTPUT_START + 2,
            OUTPUT_START + 3, OUTPUT_START + 4, OUTPUT_START + 5)
        .build();

    private final HbmFluidTank[] inputTanks = new HbmFluidTank[3];
    private final HbmFluidTank outputTank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.BOTH);
    private final Tanks tanks = new Tanks();

    @Nullable private PurexRecipe recipe;
    private double progress;
    private boolean running;
    private boolean dirty;

    public PurexBehavior() {
        for (int i = 0; i < inputTanks.length; i++) {
            inputTanks[i] = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.BOTH);
        }
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank(int index) { return inputTanks[index]; }
    public HbmFluidTank outputTank() { return outputTank; }
    public int progress() { return (int) Math.round(progress); }
    public int duration() { return recipe == null ? 0 : recipe.duration(); }
    public boolean isRunning() { return running; }
    @Nullable public PurexRecipe selectedRecipe() { return recipe; }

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

        MachineUpgrades.Levels levels = MachineUpgrades.scan(inventory, UPGRADE_A, UPGRADE_B);
        int speedLevel = Math.min(3, levels.speed());
        int powerLevel = Math.min(3, levels.power());
        int overdrive = Math.min(3, levels.overdrive());
        double speed = 1.0D + speedLevel / 3.0D + overdrive;
        double powerMultiplier = 1.0D - powerLevel * 0.25D + speedLevel + overdrive * 10.0D / 3.0D;
        long cost = Math.max(1L, Math.round(recipe.power() * Math.max(0.0D, powerMultiplier)));

        if (be.getEnergyStoredLong() < cost) {
            progress = 0;
            return;
        }

        be.extractEnergyLong(cost);
        running = true;
        progress += speed;
        if (progress >= recipe.duration()) {
            if (produce(level, recipe)) {
                progress = 0;
            } else {
                progress = recipe.duration();
            }
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Nullable
    private PurexRecipe findRecipe(Level level) {
        for (PurexRecipe candidate
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PUREX.get())) {
            if (matchesItems(candidate) && matchesFluids(candidate)) return candidate;
        }
        return null;
    }

    private boolean matchesItems(PurexRecipe candidate) {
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

    private boolean matchesFluids(PurexRecipe candidate) {
        Set<Integer> used = new HashSet<>();
        for (FluidStack required : candidate.fluidInputs()) {
            boolean found = false;
            for (int i = 0; i < inputTanks.length; i++) {
                if (used.contains(i)) continue;
                HbmFluidTank tank = inputTanks[i];
                if (FluidIds.isSame(tank.getFluid(), required.getFluid())
                        && tank.getAmount() >= required.getAmount()) {
                    used.add(i);
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    private boolean canOutput(List<ItemStack> results) {
        List<ItemStack> planned = new ArrayList<>(6);
        for (int i = 0; i < 6; i++) {
            planned.add(inventory.getStackInSlot(OUTPUT_START + i).copy());
        }
        for (ItemStack result : results) {
            boolean placed = false;
            for (int slot = 0; slot < 6; slot++) {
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

    private boolean produce(Level level, PurexRecipe active) {
        List<ItemStack> results = active.itemOutputs();
        if (!canOutput(results)) return false;

        FluidStack fluidOutput = active.fluidOutput();
        if (!fluidOutput.isEmpty()) {
            FluidStack current = outputTank.getFluidStack();
            if (!current.isEmpty() && !current.isFluidEqual(fluidOutput)) return false;
            if (outputTank.getAmount() + fluidOutput.getAmount() > TANK_CAPACITY) return false;
        }

        consumeItems(active);
        consumeFluids(active);
        for (ItemStack result : results) {
            for (int slot = 0; slot < 6; slot++) {
                if (ItemSlotUtil.insert(inventory, OUTPUT_START + slot, result)) break;
            }
        }
        if (!fluidOutput.isEmpty()) {
            outputTank.fill(fluidOutput, IFluidHandler.FluidAction.EXECUTE);
        }
        dirty = true;
        return true;
    }

    private void consumeItems(PurexRecipe active) {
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
    }

    private void consumeFluids(PurexRecipe active) {
        for (FluidStack required : active.fluidInputs()) {
            int remaining = required.getAmount();
            for (HbmFluidTank tank : inputTanks) {
                if (remaining <= 0) break;
                if (!FluidIds.isSame(tank.getFluid(), required.getFluid())) continue;
                int take = Math.min(remaining, tank.getAmount());
                tank.setAmount(tank.getAmount() - take);
                remaining -= take;
            }
        }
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
        List<Fluid> types = new ArrayList<>(4);
        for (HbmFluidTank tank : inputTanks) {
            Fluid fluid = tank.getFluid();
            if (fluid != null && !types.contains(fluid)) types.add(fluid);
        }
        Fluid output = outputTank.getFluid();
        if (output != null && !types.contains(output)) types.add(output);
        return types;
    }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new PurexMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Progress: §f" + progress() + " / " + duration(),
            "§7Energy: §f" + be.getEnergyStoredLong() + " FE",
            "§7State: " + (running ? "§aProcessing" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        for (int i = 0; i < inputTanks.length; i++) {
            inputTanks[i].writeTo(tag, "in" + i);
        }
        outputTank.writeTo(tag, "out");
        tag.putDouble("progress", progress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        for (int i = 0; i < inputTanks.length; i++) {
            inputTanks[i].readFrom(tag, "in" + i);
        }
        outputTank.readFrom(tag, "out");
        progress = Math.max(0, tag.getDouble("progress"));
    }

    /** Tanks 0..2 fill-only, tank 3 drain-only. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 4; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            return index < 3 ? inputTanks[index].getFluidStack() : outputTank.getFluidStack();
        }
        @Override public int getTankCapacity(int index) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return index < 3;
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            for (HbmFluidTank tank : inputTanks) {
                int filled = tank.fill(resource, action);
                if (filled > 0) return filled;
            }
            return 0;
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return outputTank.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return outputTank.drain(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public String name() { return "purex"; }
    }
}
