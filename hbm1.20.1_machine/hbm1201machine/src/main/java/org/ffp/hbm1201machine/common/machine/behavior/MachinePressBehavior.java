package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.menu.MachinePressMenu;
import org.ffp.hbm1201machine.common.recipe.PressRecipe;
import org.ffp.hbm1201resource.common.item.LegacyStampItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Solid-fuel press, ported from {@code TileEntityMachinePress}:
 * <ul>
 *   <li>slot 0 fuel, slot 1 stamp, slot 2 input, slot 3 output; slots 4-12 are unused in the old
 *       mod and are kept empty for GUI compatibility;</li>
 *   <li>200 burn ticks per operation; a burnable item in slot 0 tops the buffer up;</li>
 *   <li>the press accelerates while it can work (or while retracting); neighbouring
 *       {@code press_preheater} blocks multiply acceleration by 4;</li>
 *   <li>one operation is 200 press units at speed 400 (25 units/tick); the stamp wears once.</li>
 * </ul>
 */
public final class MachinePressBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "machine_press";
    public static final int SLOT_COUNT = 13;
    public static final int FUEL = 0;
    public static final int MAX_PRESS = 200;
    public static final int MAX_SPEED = 400;
    public static final int PROGRESS_AT_MAX = 25;
    public static final int BURN_PER_OP = 200;

    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0;
    }

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case FUEL -> isFuel(stack);
                case PressSupport.STAMP_SLOT -> stack.getItem() instanceof LegacyStampItem;
                case PressSupport.INPUT_SLOT -> true;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == PressSupport.STAMP_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    // Old getAccessibleSlotsFromSide [0,1,2,3]: insert fuel/stamp/input, extract output, any face.
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(FUEL, PressSupport.STAMP_SLOT, PressSupport.INPUT_SLOT)
        .extractAllSides(PressSupport.OUTPUT_SLOT)
        .build();

    private int speed;
    private int press;
    private int burnTime;
    private int delay;
    private boolean retracting;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int speed() {
        return speed;
    }

    public int press() {
        return press;
    }

    public int burnTime() {
        return burnTime;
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

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        refuel();
        boolean preheated = isPreheated(level, be.getBlockPos());
        boolean canProcess = canProcess(level);

        if ((canProcess || retracting) && burnTime >= BURN_PER_OP) {
            speed = Math.min(MAX_SPEED, speed + (preheated ? 4 : 1));
        } else {
            speed = Math.max(0, speed - 1);
        }

        if (delay > 0) {
            delay--;
            return;
        }

        int stampSpeed = speed * PROGRESS_AT_MAX / MAX_SPEED;
        if (stampSpeed <= 0) return;

        if (retracting) {
            press -= stampSpeed;
            if (press <= 0) {
                press = 0;
                retracting = false;
                delay = 5;
            }
            be.setChanged();
        } else if (canProcess) {
            press += stampSpeed;
            if (press >= MAX_PRESS) {
                press = MAX_PRESS;
                complete(level);
                retracting = true;
                delay = 5;
                if (burnTime >= BURN_PER_OP) burnTime -= BURN_PER_OP;
            }
            be.setChanged();
        }
    }

    private void refuel() {
        if (burnTime >= BURN_PER_OP) return;
        ItemStack fuel = inventory.getStackInSlot(FUEL);
        if (fuel.isEmpty()) return;
        int burn = ForgeHooks.getBurnTime(fuel, RecipeType.SMELTING);
        if (burn <= 0) return;
        burnTime += burn;
        if (fuel.getCount() == 1) {
            inventory.setStackInSlot(FUEL, fuel.getCraftingRemainingItem());
        } else {
            fuel.shrink(1);
            inventory.setStackInSlot(FUEL, fuel);
        }
    }

    private boolean canProcess(Level level) {
        if (burnTime < BURN_PER_OP) return false;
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

    private static boolean isPreheated(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = pos.relative(direction);
            if (!level.isLoaded(neighbour)) continue;
            BlockState state = level.getBlockState(neighbour);
            if (state.is(ModBlocks.PRESS_PREHEATER.get())) return true;
        }
        return false;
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
        return new MachinePressMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("speed", speed);
        tag.putInt("press", press);
        tag.putInt("burnTime", burnTime);
        tag.putInt("delay", delay);
        tag.putBoolean("retracting", retracting);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        speed = tag.getInt("speed");
        press = tag.getInt("press");
        burnTime = tag.getInt("burnTime");
        delay = tag.getInt("delay");
        retracting = tag.getBoolean("retracting");
    }
}
