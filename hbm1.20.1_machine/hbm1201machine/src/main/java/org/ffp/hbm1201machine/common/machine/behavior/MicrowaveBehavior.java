package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.MicrowaveMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Microwave, ported from {@code TileEntityMicrowave}:
 * <ul>
 *   <li>slot 0 smelt input, slot 1 output, slot 2 battery;</li>
 *   <li>50,000 FE buffer, 50 FE/t while processing, 300 progress units per operation;</li>
 *   <li>the speed setting (0-5) adds {@code speed * 2} progress per tick, so 150/75/50/38
 *       ticks at speed 1-4; speed 5 detonates the machine (old behaviour, kept);</li>
 *   <li>only food (input or result edible) can be processed, using vanilla smelting recipes.</li>
 * </ul>
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-265): progress/work rate/energy are
 * base hooks; the speed dial maps to {@link #workPerTick}. The old timer survived a missing
 * input/output; the base resets progress in those states (documented deviation).
 */
public final class MicrowaveBehavior extends ProcessingMachineBehavior
    implements MachineRenderStateSource {

    public static final String MACHINE = "machine_microwave";
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int BATTERY = 2;
    public static final int SLOT_COUNT = 3;

    public static final long CAPACITY = 50_000L;
    public static final int CONSUMPTION = 50;
    public static final int MAX_TIME = 300;
    public static final int MAX_SPEED = 5;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT -> true;
                case OUTPUT -> false;
                case BATTERY -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                default -> false;
            };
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

    /** Old {@code getAccessibleSlotsFromSide}: DOWN -> output only, every other side -> input. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insert(Direction.UP, INPUT).insert(Direction.NORTH, INPUT).insert(Direction.SOUTH, INPUT)
        .insert(Direction.WEST, INPUT).insert(Direction.EAST, INPUT)
        .extract(Direction.DOWN, OUTPUT)
        .build();

    /** Reused recipe-input view so the smelting lookup does not allocate per tick. */
    private final SimpleContainer recipeInput = new SimpleContainer(1);

    private int speed = 1;
    /** Result matched by the current {@link #canProcess} pass; consumed by {@link #finishProcess}. */
    private ItemStack pendingResult = ItemStack.EMPTY;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    /** Old field name; now backed by the base progress. */
    public int time() {
        return progress();
    }

    public int speed() {
        return speed;
    }

    /** Old button packet 0/1; the value is clamped to 0..5 (the 5 setting is a time bomb). */
    public void changeSpeed(int delta) {
        speed = Math.max(0, Math.min(MAX_SPEED, speed + delta));
        dirty = true;
    }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return MAX_TIME;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        return CONSUMPTION;
    }

    @Override
    protected int workPerTick(MachineHost host) {
        return speed * 2;
    }

    /** Old tile entity never reacted to redstone. */
    @Override
    protected boolean redstonePaused(MachineHost host) {
        return false;
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        Level level = host.getLevel();
        if (level == null || speed <= 0) {
            pendingResult = ItemStack.EMPTY;
            return false;
        }
        ItemStack input = inventory.getStackInSlot(INPUT);
        SmeltingRecipe recipe = findRecipe(level, input);
        if (recipe == null) {
            pendingResult = ItemStack.EMPTY;
            return false;
        }
        ItemStack result = recipe.getResultItem(level.registryAccess());
        if (result.isEmpty()) {
            pendingResult = ItemStack.EMPTY;
            return false;
        }
        // Old restriction: either the input or the result has to be food.
        if (!input.isEdible() && !result.isEdible()) {
            pendingResult = ItemStack.EMPTY;
            return false;
        }
        pendingResult = result;
        setDuration(MAX_TIME);
        return true;
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        return !pendingResult.isEmpty() && canOutput(pendingResult);
    }

    @Override
    protected void finishProcess(MachineHost host) {
        if (pendingResult.isEmpty()) return;
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            inventory.setStackInSlot(OUTPUT, pendingResult.copy());
        } else {
            output.grow(pendingResult.getCount());
            inventory.setStackInSlot(OUTPUT, output);
        }
        ItemStack input = inventory.getStackInSlot(INPUT);
        input.shrink(1);
        inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
        pendingResult = ItemStack.EMPTY;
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

        if (speed >= MAX_SPEED && wouldRun(be, level)) {
            // Old mod: running the microwave at maximum speed destroys it with a size-5 blast.
            level.destroyBlock(be.getBlockPos(), true);
            level.explode(null, be.getBlockPos().getX() + 0.5D, be.getBlockPos().getY() + 0.5D,
                be.getBlockPos().getZ() + 0.5D, 5.0F, Level.ExplosionInteraction.BLOCK);
            return;
        }

        super.serverTick(be);
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Old explosion guard: a food recipe with room for the result and enough FE. */
    private boolean wouldRun(MachineHost be, Level level) {
        ItemStack input = inventory.getStackInSlot(INPUT);
        SmeltingRecipe recipe = findRecipe(level, input);
        if (recipe == null) return false;
        ItemStack result = recipe.getResultItem(level.registryAccess());
        if (result.isEmpty()) return false;
        if (!input.isEdible() && !result.isEdible()) return false;
        if (!canOutput(result)) return false;
        return be.getEnergyStoredLong() >= CONSUMPTION;
    }

    @Nullable
    private SmeltingRecipe findRecipe(Level level, ItemStack input) {
        if (input.isEmpty()) return null;
        recipeInput.setItem(0, input);
        return level.getRecipeManager()
            .getRecipeFor(RecipeType.SMELTING, recipeInput, level).orElse(null);
    }

    private boolean canOutput(ItemStack result) {
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY, stack);
        }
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
        return new MicrowaveMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        // Legacy root keys kept for old saves and external tools.
        tag.putInt("time", progress());
        tag.putInt("speed", speed);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        speed = Math.max(0, Math.min(MAX_SPEED, tag.getInt("speed")));
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress(Math.max(0, tag.getInt("time")));
        }
    }

    // --- render state (turntable) ----------------------------------------------------------------

    @Override
    public boolean renderWorking() {
        // Old RenderMicrowave rotates the plate only while the process timer is running.
        return status() == MachineStatus.WORKING;
    }

    @Override
    public int renderProgress() {
        return progress();
    }

    @Override
    public int renderDuration() {
        return MAX_TIME;
    }

    @Override
    public int renderSpeed() {
        return speed;
    }
}
