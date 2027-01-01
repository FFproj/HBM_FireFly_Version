package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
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
import org.ffp.hbm1201machine.common.menu.AutocrafterMenu;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Auto-crafter, ported from {@code TileEntityMachineAutocrafter}:
 * <ul>
 *   <li>slots 0-8 template/ghost grid, slot 9 recipe preview, slots 10-18 crafting grid,
 *       slot 19 output, slot 20 battery;</li>
 *   <li>the template grid selects the recipe list (vanilla crafting recipes); the selected
 *       recipe is re-checked against the real grid every tick;</li>
 *   <li>one craft per tick, 100 FE per craft, 10,000 FE buffer;</li>
 *   <li>the grid accepts at most 4 items per slot and only items that match the template.</li>
 * </ul>
 *
 * <p>First port simplification (documented in 分析/225): the old
 * {@code ModulePatternMatcher} ghost modes (ore-dictionary / wildcard / bedrock) are not ported
 * yet — template matching is exact item + NBT. Right-clicking the preview slot cycles recipes.
 */
public final class AutocrafterBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_autocrafter";
    public static final int TEMPLATE_START = 0;
    public static final int TEMPLATE_SLOTS = 9;
    public static final int PREVIEW = 9;
    public static final int GRID_START = 10;
    public static final int GRID_SLOTS = 9;
    public static final int OUTPUT = 19;
    public static final int BATTERY = 20;
    public static final int SLOT_COUNT = 21;

    public static final long CAPACITY = 10_000L;
    public static final long CONSUMPTION = 100L;
    public static final int GRID_SLOT_LIMIT = 4;

    private static final AbstractContainerMenu DUMMY_MENU = new AbstractContainerMenu(null, 0) {
        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return false;
        }
    };

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot >= TEMPLATE_START && slot < TEMPLATE_START + TEMPLATE_SLOTS) return true;
            if (slot == PREVIEW || slot == OUTPUT) return false;
            if (slot >= GRID_START && slot < GRID_START + GRID_SLOTS) {
                ItemStack template = inventory.getStackInSlot(slot - GRID_START);
                return !template.isEmpty() && ItemStack.isSameItemSameTags(template, stack);
            }
            if (slot == BATTERY) return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            return false;
        }

        @Override
        public int getSlotLimit(int slot) {
            if (slot >= GRID_START && slot < GRID_START + GRID_SLOTS) return GRID_SLOT_LIMIT;
            return slot == BATTERY ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot < TEMPLATE_START + TEMPLATE_SLOTS) templateDirty = true;
            dirty = true;
        }
    };

    /** Old {@code getAccessibleSlotsFromSide} = {10..19} on every side. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(GRID_START, GRID_START + GRID_SLOTS)
        .extractAllSides(OUTPUT)
        .build();

    private final TransientCraftingContainer templateGrid =
        new TransientCraftingContainer(DUMMY_MENU, 3, 3);
    private final TransientCraftingContainer craftGrid =
        new TransientCraftingContainer(DUMMY_MENU, 3, 3);

    private final List<CraftingRecipe> recipes = new ArrayList<>();
    private net.minecraft.core.RegistryAccess registry = net.minecraft.core.RegistryAccess.EMPTY;
    private int recipeIndex;
    private boolean templateDirty = true;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int recipeCount() {
        return recipes.size();
    }

    public int recipeIndex() {
        return recipes.isEmpty() ? 0 : recipeIndex;
    }

    /** Right-click on the preview slot: cycle through every recipe the template matches. */
    public void nextRecipe() {
        if (recipes.isEmpty()) return;
        recipeIndex = (recipeIndex + 1) % recipes.size();
        updatePreview();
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

        if (templateDirty) {
            refreshRecipes(level);
            templateDirty = false;
        }
        if (recipes.isEmpty() || be.getEnergyStoredLong() < CONSUMPTION) return;

        if (recipeIndex >= recipes.size()) recipeIndex = 0;
        CraftingRecipe recipe = recipes.get(recipeIndex);

        fillGrid(craftGrid, GRID_START);
        if (!recipe.matches(craftGrid, level)) return;

        ItemStack result = recipe.assemble(craftGrid, level.registryAccess());
        if (result.isEmpty() || !canOutput(result)) return;

        // Old TE consumes one item from every non-empty grid slot per craft.
        for (int i = 0; i < GRID_SLOTS; i++) {
            ItemStack stack = inventory.getStackInSlot(GRID_START + i);
            if (stack.isEmpty()) continue;
            ItemStack remainder = stack.getCraftingRemainingItem();
            stack.shrink(1);
            if (stack.isEmpty()) {
                inventory.setStackInSlot(GRID_START + i, remainder.isEmpty() ? ItemStack.EMPTY : remainder);
            } else {
                inventory.setStackInSlot(GRID_START + i, stack);
            }
        }

        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            inventory.setStackInSlot(OUTPUT, result.copy());
        } else {
            output.grow(result.getCount());
            inventory.setStackInSlot(OUTPUT, output);
        }
        be.extractEnergyLong(CONSUMPTION);
        dirty = true;
    }

    private boolean canOutput(ItemStack result) {
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void refreshRecipes(Level level) {
        recipes.clear();
        registry = level.registryAccess();
        fillGrid(templateGrid, TEMPLATE_START);
        for (CraftingRecipe recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (recipe.matches(templateGrid, level)) recipes.add(recipe);
        }
        if (recipeIndex >= recipes.size()) recipeIndex = 0;
        updatePreview();
        dirty = true;
    }

    private void updatePreview() {
        if (recipes.isEmpty()) {
            inventory.setStackInSlot(PREVIEW, ItemStack.EMPTY);
            return;
        }
        // The preview is a ghost slot; it only mirrors the selected recipe result.
        inventory.setStackInSlot(PREVIEW,
            recipes.get(recipeIndex).getResultItem(registry).copy());
    }

    private void fillGrid(TransientCraftingContainer grid, int start) {
        for (int i = 0; i < GRID_SLOTS; i++) {
            grid.setItem(i, inventory.getStackInSlot(start + i).copy());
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
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new AutocrafterMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("recipeIndex", recipeIndex);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        recipeIndex = tag.getInt("recipeIndex");
        templateDirty = true;
    }
}
