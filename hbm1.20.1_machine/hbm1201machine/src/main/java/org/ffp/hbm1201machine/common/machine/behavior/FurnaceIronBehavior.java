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
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.FurnaceIronMenu;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Iron furnace, ported from the old {@code TileEntityFurnaceIron}:
 * <ul>
 *   <li>input slot 0, fuel slots 1-2, output slot 3, upgrade slot 4;</li>
 *   <li>solid fuel burn time from {@link ForgeHooks#getBurnTime} with the old furnace modifiers
 *       (lignite/coal 1.25x, coke 1.5x, solid/rocket/balefire 2x);</li>
 *   <li>base process time 160 ticks, reduced by the old speed-upgrade formula
 *       {@code 160 - (80 * level / 3)};</li>
 *   <li>vanilla smelting recipes, so the HBM ore recipes can be added as datapack JSON.</li>
 * </ul>
 */
public final class FurnaceIronBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "furnace_iron";
    public static final int INPUT = 0;
    public static final int FUEL_A = 1;
    public static final int FUEL_B = 2;
    public static final int OUTPUT = 3;
    public static final int UPGRADE = 4;
    public static final int SLOT_COUNT = 5;
    public static final int BASE_TIME = 160;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT -> true;
                case FUEL_A, FUEL_B -> burnTime(stack) > 0;
                case UPGRADE -> stack.getItem() instanceof UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == UPGRADE ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = buildSided();

    /**
     * Old {@code TileEntityFurnaceIron#getAccessibleSlotsFromSide} returned {@code [0,1,2,3]} for
     * every side and ignored the side argument: input/fuel may be inserted and only the output may
     * be extracted, on any face. The upgrade slot 4 was not in the accessible list (GUI only).
     */
    private SidedItemHandler buildSided() {
        return SidedItemHandler.builder(inventory)
            .insertAllSides(INPUT, FUEL_A, FUEL_B)
            .extractAllSides(OUTPUT)
            .build();
    }

    private final SimpleContainer recipeInput = new SimpleContainer(1);
    @Nullable
    private ItemStack lastInput;

    private int burnTime;
    private int maxBurnTime;
    private int progress;
    private int processingTime = BASE_TIME;
    private ItemStack result = ItemStack.EMPTY;
    private int resultTime = BASE_TIME;
    private boolean dirty;
    private boolean smelting;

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

    public int processingTime() {
        return processingTime;
    }

    public boolean isSmelting() {
        return smelting;
    }

    @Override
    public boolean renderWorking() {
        return smelting || burnTime > 0;
    }

    @Override
    public int renderProgress() {
        return progress;
    }

    @Override
    public int renderDuration() {
        return processingTime;
    }

    @Override
    public int renderSpeed() {
        return 0;
    }

    public int speedLevel() {
        return MachineUpgrades.level(inventory, new int[]{UPGRADE}, UpgradeType.SPEED);
    }

    /** Old formula: baseTime - (baseTime / 2) * level / 3. */
    private int currentProcessingTime() {
        int level = Math.min(3, Math.max(0, speedLevel()));
        return BASE_TIME - (BASE_TIME / 2) * level / 3;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        processingTime = currentProcessingTime();
        ItemStack input = inventory.getStackInSlot(INPUT);
        if (lastInput == null || !ItemStack.isSameItemSameTags(input, lastInput)) {
            lastInput = input.copy();
            progress = 0;
            result = ItemStack.EMPTY;
        }

        if (burnTime <= 0) {
            tryConsumeFuel(be);
        }

        smelting = false;
        if (burnTime <= 0 || input.isEmpty()) {
            progress = 0;
            return;
        }

        if (progress == 0) {
            result = findResult(level, input);
            if (result.isEmpty()) return;
        } else if (result.isEmpty()) {
            return;
        }

        if (!canOutput(result)) return;

        burnTime--;
        progress++;
        smelting = true;
        // Old TileEntityFurnaceIron: SOOT_PER_SECOND every second while burning.
        if (level.getGameTime() % 20L == 0L) {
            PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.04F);
        }
        be.setChanged();

        if (progress >= processingTime) {
            ItemStack output = inventory.getStackInSlot(OUTPUT);
            if (output.isEmpty()) {
                inventory.setStackInSlot(OUTPUT, result.copy());
            } else {
                output.grow(result.getCount());
                inventory.setStackInSlot(OUTPUT, output);
            }
            input.shrink(1);
            inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
            progress = 0;
            result = ItemStack.EMPTY;
        }
    }

    private void tryConsumeFuel(MachineHost be) {
        for (int slot = FUEL_A; slot <= FUEL_B; slot++) {
            ItemStack fuel = inventory.getStackInSlot(slot);
            int time = burnTime(fuel);
            if (time <= 0) continue;

            maxBurnTime = burnTime = time;
            ItemStack remainder = fuel.getCount() <= 1
                ? fuel.getItem().getCraftingRemainingItem(fuel)
                : fuel.copyWithCount(fuel.getCount() - 1);
            inventory.setStackInSlot(slot, remainder == null ? ItemStack.EMPTY : remainder);
            be.setChanged();
            return;
        }
    }

    @Nullable
    private ItemStack findResult(Level level, ItemStack input) {
        recipeInput.setItem(0, input);
        Optional<SmeltingRecipe> recipe =
            level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, recipeInput, level);
        if (recipe.isEmpty()) return ItemStack.EMPTY;
        resultTime = recipe.get().getCookingTime();
        return recipe.get().getResultItem(level.registryAccess()).copy();
    }

    private boolean canOutput(ItemStack result) {
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    public static boolean isFuel(ItemStack stack) {
        return burnTime(stack) > 0;
    }

    /** Old burn module modifiers. */
    private static int burnTime(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        int base = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        if (base <= 0) return 0;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        double mod = 1.0D;
        if (path.contains("coke")) mod = 1.5D;
        else if (path.contains("lignite")) mod = 1.25D;
        else if (path.contains("coal")) mod = 1.25D;
        else if (path.contains("solid_fuel") || path.contains("rocket_fuel") || path.contains("balefire")) mod = 2.0D;
        return (int) (base * mod);
    }

    @Override
    public ItemStack insertItem(MachineHost be, ItemStack stack) {
        if (stack.isEmpty()) return stack;
        if (stack.getItem() instanceof UpgradeItem) {
            return insertInto(UPGRADE, stack, 1);
        }
        if (burnTime(stack) > 0) {
            ItemStack rest = insertInto(FUEL_A, stack, 64);
            if (rest.isEmpty()) return rest;
            return insertInto(FUEL_B, rest, 64);
        }
        return insertInto(INPUT, stack, 64);
    }

    private ItemStack insertInto(int slot, ItemStack stack, int limit) {
        ItemStack current = inventory.getStackInSlot(slot);
        if (!current.isEmpty() && !ItemStack.isSameItemSameTags(current, stack)) return stack;
        int space = Math.min(limit, inventory.getSlotLimit(slot)) - current.getCount();
        if (space <= 0) return stack;
        int moved = Math.min(space, stack.getCount());
        ItemStack next = current.isEmpty() ? stack.copyWithCount(moved) : current.copy();
        if (!current.isEmpty()) next.grow(moved);
        inventory.setStackInSlot(slot, next);
        ItemStack rest = stack.copy();
        rest.shrink(moved);
        return rest;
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
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new FurnaceIronMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("burnTime", burnTime);
        tag.putInt("maxBurnTime", maxBurnTime);
        tag.putInt("progress", progress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        burnTime = Math.max(0, tag.getInt("burnTime"));
        maxBurnTime = Math.max(0, tag.getInt("maxBurnTime"));
        progress = Math.max(0, tag.getInt("progress"));
    }
}
