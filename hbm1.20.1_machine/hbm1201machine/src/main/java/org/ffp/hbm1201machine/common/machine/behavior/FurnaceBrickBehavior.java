package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import org.ffp.hbm1201machine.common.menu.FurnaceBrickMenu;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Brick furnace, ported from {@code TileEntityFurnaceBrick}:
 * <ul>
 *   <li>four slots: input 0, fuel 1, output 2, ash 3; no FE;</li>
 *   <li>vanilla smelting recipes; the old burn speed depends on the input item
 *       (clay/fireclay/netherrack 4x, cobblestone/sand/logs 2x, everything else 1x);</li>
 *   <li>200 progress points per item; ash accumulates from the consumed fuel and drops into
 *       slot 3 every 2,000 burn ticks (wood / coal / misc).</li>
 * </ul>
 */
public final class FurnaceBrickBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_furnace_brick";

    public static final int INPUT = 0;
    public static final int FUEL = 1;
    public static final int OUTPUT = 2;
    public static final int ASH = 3;
    public static final int SLOT_COUNT = 4;

    public static final int PROCESS_TIME = 200;
    public static final int ASH_THRESHOLD = 2_000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT -> true;
                case FUEL -> burnTime(stack) > 0;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /**
     * Old {@code getAccessibleSlotsFromSide}: top = input, bottom = fuel + output/ash, sides =
     * fuel. An inaccessible slot can neither be filled nor emptied from that side.
     */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insert(Direction.UP, INPUT)
        .insert(Direction.DOWN, FUEL)
        .extract(Direction.DOWN, OUTPUT, ASH)
        .insert(Direction.NORTH, FUEL)
        .insert(Direction.SOUTH, FUEL)
        .insert(Direction.WEST, FUEL)
        .insert(Direction.EAST, FUEL)
        .build();

    private final SimpleContainer recipeInput = new SimpleContainer(1);

    private int burnTime;
    private int maxBurnTime;
    private int progress;
    private int ashWood;
    private int ashCoal;
    private int ashMisc;
    private boolean smelting;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int burnTime() {
        return burnTime;
    }

    public int maxBurnTime() {
        return maxBurnTime;
    }

    public int progress() {
        return progress;
    }

    public int ashWood() {
        return ashWood;
    }

    public int ashCoal() {
        return ashCoal;
    }

    public int ashMisc() {
        return ashMisc;
    }

    public boolean isSmelting() {
        return smelting;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        boolean changed = false;
        if (burnTime > 0) {
            burnTime--;
            changed = true;
        }

        smelting = false;
        ItemStack input = inventory.getStackInSlot(INPUT);
        if (burnTime == 0 && !input.isEmpty() && canSmelt(level, input)) {
            changed |= tryConsumeFuel(be);
        }

        if (burnTime > 0 && canSmelt(level, input)) {
            progress += burnSpeed(input);
            smelting = true;
            changed = true;
            // Old brick furnace (FireboxBase): SOOT_PER_SECOND * 3 every second.
            if (level.getGameTime() % 20L == 0L) {
                PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.12F);
            }
            if (progress >= PROCESS_TIME) {
                progress = 0;
                smelt(level, input);
                changed = true;
            }
        } else if (progress != 0) {
            progress = 0;
            changed = true;
        }

        if (changed) be.setChanged();
        dirty = false;
    }

    private boolean tryConsumeFuel(MachineHost be) {
        ItemStack fuel = inventory.getStackInSlot(FUEL);
        int time = burnTime(fuel);
        if (time <= 0) return false;

        maxBurnTime = burnTime = time;
        addAsh(fuel, time);
        ItemStack remainder = fuel.getCount() <= 1
            ? fuel.getItem().getCraftingRemainingItem(fuel)
            : fuel.copyWithCount(fuel.getCount() - 1);
        inventory.setStackInSlot(FUEL, remainder == null ? ItemStack.EMPTY : remainder);
        return true;
    }

    /** Old {@code getBurnSpeed}: item-specific multiplier on the per-tick progress. */
    public static int burnSpeed(ItemStack stack) {
        if (stack.isEmpty()) return 1;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (path.equals("clay_ball") || path.equals("ball_fireclay") || path.equals("netherrack")) {
            return 4;
        }
        if (path.equals("cobblestone") || path.equals("sand") || path.startsWith("log")
            || path.equals("oak_log") || path.equals("spruce_log") || path.equals("birch_log")
            || path.equals("jungle_log") || path.equals("acacia_log") || path.equals("dark_oak_log")) {
            return 2;
        }
        return 1;
    }

    private void addAsh(ItemStack fuel, int time) {
        switch (ashType(fuel)) {
            case COAL -> ashCoal += time;
            case WOOD -> ashWood += time;
            default -> ashMisc += time;
        }
        if (tryAsh(ashWood, "powder_ash_wood")) ashWood -= ASH_THRESHOLD;
        if (tryAsh(ashCoal, "powder_ash_coal")) ashCoal -= ASH_THRESHOLD;
        if (tryAsh(ashMisc, "powder_ash_misc")) ashMisc -= ASH_THRESHOLD;
    }

    private enum AshType { WOOD, COAL, MISC }

    /** Old {@code getAshFromFuel} (coke/coal/lignite -> coal, log/wood/sapling -> wood). */
    private static AshType ashType(ItemStack stack) {
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (path.contains("coke") || path.contains("coal") || path.contains("lignite")) {
            return AshType.COAL;
        }
        if (path.startsWith("log") || path.contains("wood") || path.contains("sapling")) {
            return AshType.WOOD;
        }
        return AshType.MISC;
    }

    private boolean tryAsh(int level, String itemId) {
        if (level < ASH_THRESHOLD) return false;
        var item = ModItems.LEGACY_M2_ITEMS.get(itemId);
        if (item == null) return false;
        ItemStack ash = new ItemStack(item.get());
        ItemStack output = inventory.getStackInSlot(ASH);
        if (output.isEmpty()) {
            inventory.setStackInSlot(ASH, ash);
            return true;
        }
        if (ItemStack.isSameItemSameTags(output, ash)
            && output.getCount() < output.getMaxStackSize()) {
            output.grow(1);
            inventory.setStackInSlot(ASH, output);
            return true;
        }
        return false;
    }

    private boolean canSmelt(Level level, ItemStack input) {
        if (input.isEmpty()) return false;
        ItemStack result = findResult(level, input);
        if (result.isEmpty()) return false;
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private ItemStack findResult(Level level, ItemStack input) {
        recipeInput.setItem(0, input);
        Optional<SmeltingRecipe> recipe =
            level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, recipeInput, level);
        return recipe.map(r -> r.getResultItem(level.registryAccess()).copy()).orElse(ItemStack.EMPTY);
    }

    private void smelt(Level level, ItemStack input) {
        ItemStack result = findResult(level, input);
        if (result.isEmpty()) return;
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            inventory.setStackInSlot(OUTPUT, result);
        } else {
            output.grow(result.getCount());
            inventory.setStackInSlot(OUTPUT, output);
        }
        input.shrink(1);
        inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
    }

    public static boolean isFuel(ItemStack stack) {
        return burnTime(stack) > 0;
    }

    private static int burnTime(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
    }

    @Override
    public ItemStack insertItem(MachineHost be, ItemStack stack) {
        if (stack.isEmpty()) return stack;
        if (burnTime(stack) > 0) return insertInto(FUEL, stack);
        return insertInto(INPUT, stack);
    }

    private ItemStack insertInto(int slot, ItemStack stack) {
        ItemStack current = inventory.getStackInSlot(slot);
        if (!current.isEmpty() && !ItemStack.isSameItemSameTags(current, stack)) return stack;
        int space = inventory.getSlotLimit(slot) - current.getCount();
        if (space <= 0) return stack;
        int moved = Math.min(space, stack.getCount());
        inventory.setStackInSlot(slot, current.isEmpty()
            ? stack.copyWithCount(moved) : current.copyWithCount(current.getCount() + moved));
        ItemStack rest = stack.copy();
        rest.shrink(moved);
        return rest;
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
        return new FurnaceBrickMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§6Burn: §f" + burnTime + " / " + maxBurnTime + " t",
            "§7Progress: §f" + progress + " / " + PROCESS_TIME,
            "§7State: " + (smelting ? "§aSmelting" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(smelting ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("burnTime", burnTime);
        tag.putInt("maxBurnTime", maxBurnTime);
        tag.putInt("progress", progress);
        tag.putInt("ashWood", ashWood);
        tag.putInt("ashCoal", ashCoal);
        tag.putInt("ashMisc", ashMisc);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        burnTime = Math.max(0, tag.getInt("burnTime"));
        maxBurnTime = Math.max(0, tag.getInt("maxBurnTime"));
        progress = Math.max(0, tag.getInt("progress"));
        ashWood = Math.max(0, tag.getInt("ashWood"));
        ashCoal = Math.max(0, tag.getInt("ashCoal"));
        ashMisc = Math.max(0, tag.getInt("ashMisc"));
    }
}
