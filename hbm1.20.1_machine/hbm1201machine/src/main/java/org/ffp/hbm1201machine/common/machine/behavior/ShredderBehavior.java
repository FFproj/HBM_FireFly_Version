package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.menu.ShredderMenu;
import org.ffp.hbm1201machine.common.recipe.ShredderRecipe;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.ffp.hbm1201resource.common.item.LegacyBladesItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Shredder, ported from {@code TileEntityMachineShredder}:
 * <ul>
 *   <li>30 slots: 0-8 input, 9-26 output, 27/28 blades, 29 battery;</li>
 *   <li>10,000 FE buffer, 5 FE/t and 60 ticks per operation; losing power or blades resets
 *       progress to zero;</li>
 *   <li>both blades must be present and not broken ({@code getGear} 1 or 2); each completed
 *       operation damages both finite blades by one point;</li>
 *   <li>every non-empty input slot yields one result per operation; an item without a
 *       {@code hbm1201machine:shredder} recipe falls back to {@code scrap};</li>
 *   <li>battery slot 29 discharges into the buffer (old {@code chargeTEFromItems}).</li>
 * </ul>
 */
public final class ShredderBehavior extends ProcessingMachineBehavior {

    public static final String MACHINE = "machine_shredder";

    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 9;
    public static final int OUTPUT_START = 9;
    public static final int OUTPUT_COUNT = 18;
    public static final int OUTPUT_END = OUTPUT_START + OUTPUT_COUNT; // exclusive
    public static final int BLADE_LEFT = 27;
    public static final int BLADE_RIGHT = 28;
    public static final int BATTERY = 29;
    public static final int SLOT_COUNT = 30;

    public static final long CAPACITY = 10_000L;
    public static final int CONSUMPTION = 5;
    public static final int PROCESS_TIME = 60;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot >= INPUT_START && slot < INPUT_START + INPUT_COUNT) {
                // Old getShredderResult never returns null (scrap fallback), so any non-blade item
                // is a valid input; blades are excluded exactly like the old ItemBlades check.
                return !(stack.getItem() instanceof LegacyBladesItem);
            }
            if (slot >= OUTPUT_START && slot < OUTPUT_END) return false;
            if (slot == BLADE_LEFT || slot == BLADE_RIGHT) {
                return stack.getItem() instanceof LegacyBladesItem;
            }
            if (slot == BATTERY) {
                return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Old canInsertItem: inputs and blades can be inserted from every side; outputs only leave. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insert(Direction.DOWN, INPUT_START, INPUT_START + INPUT_COUNT - 1, BLADE_LEFT, BLADE_RIGHT, BATTERY)
        .insert(Direction.UP, INPUT_START, INPUT_START + INPUT_COUNT - 1, BLADE_LEFT, BLADE_RIGHT, BATTERY)
        .insert(Direction.NORTH, INPUT_START, INPUT_START + INPUT_COUNT - 1, BLADE_LEFT, BLADE_RIGHT, BATTERY)
        .insert(Direction.SOUTH, INPUT_START, INPUT_START + INPUT_COUNT - 1, BLADE_LEFT, BLADE_RIGHT, BATTERY)
        .insert(Direction.WEST, INPUT_START, INPUT_START + INPUT_COUNT - 1, BLADE_LEFT, BLADE_RIGHT, BATTERY)
        .insert(Direction.EAST, INPUT_START, INPUT_START + INPUT_COUNT - 1, BLADE_LEFT, BLADE_RIGHT, BATTERY)
        .extract(Direction.DOWN, OUTPUT_START, OUTPUT_END - 1, BLADE_LEFT, BLADE_RIGHT)
        .extract(Direction.UP, OUTPUT_START, OUTPUT_END - 1, BLADE_LEFT, BLADE_RIGHT)
        .extract(Direction.NORTH, OUTPUT_START, OUTPUT_END - 1, BLADE_LEFT, BLADE_RIGHT)
        .extract(Direction.SOUTH, OUTPUT_START, OUTPUT_END - 1, BLADE_LEFT, BLADE_RIGHT)
        .extract(Direction.WEST, OUTPUT_START, OUTPUT_END - 1, BLADE_LEFT, BLADE_RIGHT)
        .extract(Direction.EAST, OUTPUT_START, OUTPUT_END - 1, BLADE_LEFT, BLADE_RIGHT)
        .build();

    /** Per-side views that additionally hide working blades from automation (old canExtractItem). */
    private final Map<Direction, IItemHandler> sidedViews = new EnumMap<>(Direction.class);

    /** Reused one-slot container for the recipe lookup. */
    private final SimpleContainer recipeInput = new SimpleContainer(1);

    private int soundCycle;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    /** Old getGearLeft: 0 absent, 1 good, 2 worn, 3 broken; infinite blades are always 1. */
    public int gearLeft() {
        return gear(inventory.getStackInSlot(BLADE_LEFT));
    }

    public int gearRight() {
        return gear(inventory.getStackInSlot(BLADE_RIGHT));
    }

    public boolean bladesReady() {
        int left = gearLeft();
        int right = gearRight();
        return left > 0 && left < 3 && right > 0 && right < 3;
    }

    private static int gear(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof LegacyBladesItem)) return 0;
        int max = stack.getMaxDamage();
        if (max == 0) return 1;
        int damage = stack.getDamageValue();
        if (damage < max / 2) return 1;
        if (damage < max) return 2;
        return 3;
    }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return PROCESS_TIME;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        return CONSUMPTION;
    }

    /** Old behaviour: losing power resets the operation instead of pausing it. */
    @Override
    protected boolean resetProgressOnNoEnergy(MachineHost host) {
        return true;
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        if (!bladesReady()) return false;
        Level level = host.getLevel();
        if (level == null) return false;
        for (int slot = INPUT_START; slot < INPUT_START + INPUT_COUNT; slot++) {
            ItemStack input = inventory.getStackInSlot(slot);
            if (input.isEmpty()) continue;
            ItemStack result = resultFor(level, input);
            if (!result.isEmpty() && findOutputSlot(result) >= 0) return true;
        }
        return false;
    }

    @Override
    protected void finishProcess(MachineHost host) {
        Level level = host.getLevel();
        if (level == null) return;
        damageBlades();
        processInputs(level);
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
        // Old NTMSounds.VANILLA_MINECART (minecart.inside) every 50 ticks while running.
        if (progress() > 0) {
            if (soundCycle == 0) {
                level.playSound(null, be.getBlockPos(), SoundEvents.MINECART_INSIDE,
                    SoundSource.BLOCKS, 1.0F, 0.75F);
            }
            if (++soundCycle >= 50) soundCycle = 0;
        } else {
            soundCycle = 0;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Old getShredderResult: a matching recipe, otherwise one scrap. */
    private ItemStack resultFor(Level level, ItemStack input) {
        recipeInput.setItem(0, input);
        return level.getRecipeManager()
            .getRecipeFor(ModRecipeTypes.SHREDDER.get(), recipeInput, level)
            .map(ShredderRecipe::result)
            .orElseGet(() -> new ItemStack(ModItems.LEGACY_M2_ITEMS.get("scrap").get()));
    }

    private int findOutputSlot(ItemStack result) {
        for (int slot = OUTPUT_START; slot < OUTPUT_END; slot++) {
            ItemStack output = inventory.getStackInSlot(slot);
            if (output.isEmpty()) return slot;
            if (ItemStack.isSameItemSameTags(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize()) {
                return slot;
            }
        }
        return -1;
    }

    private void processInputs(Level level) {
        for (int slot = INPUT_START; slot < INPUT_START + INPUT_COUNT; slot++) {
            ItemStack input = inventory.getStackInSlot(slot);
            if (input.isEmpty()) continue;
            ItemStack result = resultFor(level, input);
            if (result.isEmpty()) continue;
            int outputSlot = findOutputSlot(result);
            if (outputSlot < 0) continue;

            ItemStack output = inventory.getStackInSlot(outputSlot);
            if (output.isEmpty()) {
                inventory.setStackInSlot(outputSlot, result.copy());
            } else {
                output.grow(result.getCount());
                inventory.setStackInSlot(outputSlot, output);
            }
            input.shrink(1);
            inventory.setStackInSlot(slot, input.isEmpty() ? ItemStack.EMPTY : input);
        }
    }

    private void damageBlades() {
        for (int slot : new int[] {BLADE_LEFT, BLADE_RIGHT}) {
            ItemStack blade = inventory.getStackInSlot(slot);
            if (blade.isEmpty()) continue;
            int max = blade.getMaxDamage();
            if (max <= 0) continue; // desh blades are infinite
            blade.setDamageValue(Math.min(max, blade.getDamageValue() + 1));
            inventory.setStackInSlot(slot, blade);
        }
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
    public IItemHandler itemHandler(@Nullable Direction side) {
        if (side == null) return inventory;
        return sidedViews.computeIfAbsent(side, s -> new BladeAwareHandler(sided.forSide(s)));
    }

    /** Old canExtractItem: outputs always, blades only once they are broken. */
    private final class BladeAwareHandler implements IItemHandler {
        private final IItemHandler delegate;

        private BladeAwareHandler(IItemHandler delegate) {
            this.delegate = delegate;
        }

        private boolean bladeBlocked(int slot) {
            if (slot != BLADE_LEFT && slot != BLADE_RIGHT) return false;
            ItemStack blade = inventory.getStackInSlot(slot);
            int max = blade.getMaxDamage();
            return !(max > 0 && blade.getDamageValue() >= max);
        }

        @Override public int getSlots() { return delegate.getSlots(); }
        @Override public @NotNull ItemStack getStackInSlot(int slot) { return delegate.getStackInSlot(slot); }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            return delegate.insertItem(slot, stack, simulate);
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (bladeBlocked(slot)) return ItemStack.EMPTY;
            return delegate.extractItem(slot, amount, simulate);
        }

        @Override public int getSlotLimit(int slot) { return delegate.getSlotLimit(slot); }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return delegate.isItemValid(slot, stack);
        }
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new ShredderMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        // Deliberately no super.save: old readFromNBT does not persist progress, so the
        // operation restarts after a reload (the base class would write a "processing" tag).
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        resetProgress();
        soundCycle = 0;
    }
}
