package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.menu.CentrifugeMenu;
import org.ffp.hbm1201machine.common.recipe.CentrifugeRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Centrifuge, ported from {@code TileEntityMachineCentrifuge}: one input, four ordered outputs,
 * two upgrade slots, FE powered.
 *
 * <ul>
 *   <li>buffer 100,000 FE, base consumption 200 FE/t, 200 ticks per operation;</li>
 *   <li>SPEED/OVERDRIVE upgrades shorten the operation, POWER cuts consumption (shared
 *       {@link MachineUpgrades} formulas);</li>
 *   <li>recipes are data-driven {@code hbm1201machine:centrifuge} JSON files.</li>
 * </ul>
 */
public final class CentrifugeBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_centrifuge";
    public static final int INPUT = 0;
    public static final int BATTERY = 1;
    public static final int OUTPUT_0 = 2;
    public static final int OUTPUT_COUNT = 4;
    public static final int UPGRADE_A = 6;
    public static final int UPGRADE_B = 7;
    public static final int SLOT_COUNT = 8;
    public static final long BATTERY_CHARGE_RATE = 10_000L;

    public static final int PROCESS_TIME = 200;
    public static final int BASE_CONSUMPTION = 200;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT -> true;
                case BATTERY -> stack.getCapability(
                    net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).isPresent();
                case UPGRADE_A, UPGRADE_B -> stack.getItem()
                    instanceof com.fireflytech.core.api.machine.UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == UPGRADE_A || slot == UPGRADE_B ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT, BATTERY)
        .extractAllSides(OUTPUT_0, OUTPUT_0 + 1, OUTPUT_0 + 2, OUTPUT_0 + 3)
        .build();

    private int progress;
    private boolean running;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public int progress() { return progress; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        chargeFromBattery(be);
        MachineUpgrades.Levels levels = MachineUpgrades.scan(inventory, UPGRADE_A, UPGRADE_B);
        CentrifugeRecipe recipe = findRecipe(level, inventory.getStackInSlot(INPUT));
        long cost = Math.max(1L, Math.round(BASE_CONSUMPTION * levels.energyMultiplier()));
        running = false;
        if (recipe != null && canOutput(recipe)
            && be.getEnergyStoredLong() >= cost) {
            be.extractEnergyLong(cost);
            progress += levels.workPerTick();
            running = true;
            if (progress >= PROCESS_TIME) {
                progress = 0;
                produce(recipe);
            }
            be.setChanged();
        } else {
            progress = 0;
        }
    }

    /** Old {@code Library.chargeTEFromItems}: drain an energy item in the battery slot. */
    private void chargeFromBattery(MachineHost be) {
        ItemStack battery = inventory.getStackInSlot(BATTERY);
        if (battery.isEmpty()) return;
        long space = be.getMaxEnergyStoredLong() - be.getEnergyStoredLong();
        if (space <= 0) return;
        battery.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
            .ifPresent(storage -> {
                int request = (int) Math.min(Integer.MAX_VALUE,
                    Math.min(space, BATTERY_CHARGE_RATE));
                int moved = storage.extractEnergy(request, false);
                if (moved > 0) be.addEnergyLong(moved);
            });
    }

    @Nullable
    private static CentrifugeRecipe findRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (CentrifugeRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CENTRIFUGE.get())) {
            if (recipe.matchesStack(stack)) return recipe;
        }
        return null;
    }

    private boolean canOutput(CentrifugeRecipe recipe) {
        for (int i = 0; i < CentrifugeRecipe.MAX_OUTPUTS; i++) {
            ItemStack result = recipe.result(i);
            if (result.isEmpty()) continue;
            ItemStack existing = inventory.getStackInSlot(OUTPUT_0 + i);
            if (existing.isEmpty()) continue;
            if (!ItemStack.isSameItemSameTags(existing, result)) return false;
            if (existing.getCount() + result.getCount() > existing.getMaxStackSize()) return false;
        }
        return true;
    }

    private void produce(CentrifugeRecipe recipe) {
        ItemStack input = inventory.getStackInSlot(INPUT);
        if (input.isEmpty() || !recipe.matchesStack(input)) return;
        input.shrink(1);
        inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
        for (int i = 0; i < CentrifugeRecipe.MAX_OUTPUTS; i++) {
            ItemStack result = recipe.result(i);
            if (result.isEmpty()) continue;
            ItemSlotUtil.insert(inventory, OUTPUT_0 + i, result);
        }
        dirty = true;
    }

    @Override
    public ItemStackHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new CentrifugeMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Progress: §f" + progress + " / " + PROCESS_TIME,
            "§7State: " + (running ? "§aSpinning" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("progress", progress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        progress = Math.max(0, Math.min(PROCESS_TIME, tag.getInt("progress")));
    }
}
