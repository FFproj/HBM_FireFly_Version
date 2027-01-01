package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.ElectricPressMenu;
import org.ffp.hbm1201machine.common.recipe.PressRecipe;
import org.ffp.hbm1201resource.common.item.LegacyStampItem;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.NotNull;

/**
 * FE press, ported from {@code TileEntityMachineEPress}:
 * <ul>
 *   <li>slot 0 battery, slot 1 stamp, slot 2 input, slot 3 output, slot 4 speed upgrade;</li>
 *   <li>50,000 FE buffer; 100 FE per moving tick (also while the press is delayed);</li>
 *   <li>extension 45 units/tick, retraction 20, both scaled by {@code 1 + speed/4};</li>
 *   <li>one operation is 200 units; speed upgrades shorten the post-operation delay.</li>
 * </ul>
 */
public final class ElectricPressBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "machine_epress";
    public static final int SLOT_COUNT = 5;
    public static final int BATTERY = 0;
    public static final int UPGRADE = 4;
    public static final int MAX_PRESS = 200;
    public static final int USAGE = 100;
    public static final long CAPACITY = 50_000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case PressSupport.STAMP_SLOT -> stack.getItem() instanceof LegacyStampItem;
                case PressSupport.INPUT_SLOT -> true;
                case UPGRADE -> stack.getItem() instanceof UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY || slot == UPGRADE || slot == PressSupport.STAMP_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    // Old TileEntityMachineEPress does not override getAccessibleSlotsFromSide (default empty):
    // no item automation on any face. Keep the capability for GUI/unsided use only.
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory).build();

    private int press;
    private int delay;
    private boolean retracting;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int press() {
        return press;
    }

    public int delay() {
        return delay;
    }

    public boolean isRetracting() {
        return retracting;
    }

    // --- MachineRenderStateSource (分析/145): head progress, no lid/aux ---

    @Override
    public boolean renderWorking() {
        return press > 0 || retracting;
    }

    @Override
    public int renderProgress() {
        return press;
    }

    @Override
    public int renderDuration() {
        return MAX_PRESS;
    }

    @Override
    public ItemStack renderDisplayItem() {
        return inventory.getStackInSlot(PressSupport.INPUT_SLOT);
    }

    public int speedLevel() {
        return MachineUpgrades.level(inventory, new int[]{UPGRADE}, UpgradeType.SPEED);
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

        boolean canProcess = canProcess(level);
        if (!(canProcess || retracting || delay > 0)) return;
        if (be.getEnergyStoredLong() < USAGE) return;

        be.extractEnergyLong(USAGE);

        if (delay > 0) {
            delay--;
            return;
        }

        int speed = 1 + speedLevel();
        double multiplier = 1.0 + speed / 4.0;
        double stampSpeed = (retracting ? 20.0 : 45.0) * multiplier;

        if (retracting) {
            press -= stampSpeed;
            if (press <= 0) {
                press = 0;
                retracting = false;
                delay = Math.max(0, 5 - speed + 1);
            }
        } else if (canProcess) {
            press += stampSpeed;
            if (press >= MAX_PRESS) {
                press = MAX_PRESS;
                complete(level);
                retracting = true;
                delay = 5;
            }
        }
        be.setChanged();
    }

    private boolean canProcess(Level level) {
        PressRecipe recipe = PressSupport.recipeFor(level, inventory);
        return recipe != null && PressSupport.canOutput(inventory, recipe.getResultItem(level.registryAccess()));
    }

    private void complete(Level level) {
        PressRecipe recipe = PressSupport.recipeFor(level, inventory);
        if (recipe == null) return;
        ItemStack result = recipe.getResultItem(level.registryAccess()).copy();
        if (!PressSupport.canOutput(inventory, result)) return;
        PressSupport.addOutput(inventory, result);
        ItemStack input = inventory.getStackInSlot(PressSupport.INPUT_SLOT);
        input.shrink(1);
        inventory.setStackInSlot(PressSupport.INPUT_SLOT, input.isEmpty() ? ItemStack.EMPTY : input);
        PressSupport.wearStamp(inventory);
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY, stack);
        }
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
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new ElectricPressMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("press", press);
        tag.putInt("delay", delay);
        tag.putBoolean("retracting", retracting);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        press = tag.getInt("press");
        delay = tag.getInt("delay");
        retracting = tag.getBoolean("retracting");
    }
}
