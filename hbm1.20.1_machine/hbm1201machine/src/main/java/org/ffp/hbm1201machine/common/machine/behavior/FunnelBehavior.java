package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.FunnelMenu;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Combinator funnel, ported from {@code TileEntityMachineFunnel}:
 * <ul>
 *   <li>slots 0-8 input, 9-17 output;</li>
 *   <li>compresses one item type using vanilla crafting recipes: nine identical items (3x3) or
 *       four identical items (2x2); the compacted result is merged into the matching output slot
 *       and the inputs are consumed;</li>
 *   <li>mode 0 = try 3x3 then 2x2, mode 1 = 3x3 only, mode 2 = 2x2 only (GUI button).</li>
 * </ul>
 *
 * <p>The old TE cached both lookups per item; recipe reloads are rare and the cache is cleared on
 * NBT load/world change. No FE or fluid ports (the old machine is passive).
 */
public final class FunnelBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_funnel";
    public static final int INPUT_START = 0;
    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_START = 9;
    public static final int SLOT_COUNT = 18;

    public static final int MODE_ALL = 0;
    public static final int MODE_3X3 = 1;
    public static final int MODE_2X2 = 2;
    public static final int MODE_COUNT = 3;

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
            return slot >= INPUT_START && slot < INPUT_START + INPUT_SLOTS;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = buildSided(inventory);
    private final TransientCraftingContainer grid9 =
        new TransientCraftingContainer(DUMMY_MENU, 3, 3);

    // ItemStack uses identity equality, so the cache key is item + tag content.
    private record StackKey(Item item, CompoundTag tag) {
        static StackKey of(ItemStack stack) {
            CompoundTag tag = stack.getTag();
            return new StackKey(stack.getItem(), tag == null ? null : tag.copy());
        }
    }

    private final Map<StackKey, ItemStack> cache9 = new HashMap<>();
    private final Map<StackKey, ItemStack> cache4 = new HashMap<>();

    private int mode = MODE_ALL;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int mode() {
        return mode;
    }

    /** GUI button 0: cycle 3x3-then-2x2 -> 3x3 only -> 2x2 only. */
    public void cycleMode() {
        mode = (mode + 1) % MODE_COUNT;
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
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack input = inventory.getStackInSlot(INPUT_START + i);
            if (input.isEmpty()) continue;

            CompressResult result = findCompress(level, input);
            if (result == null) continue;
            ItemStack output = inventory.getStackInSlot(OUTPUT_START + i);
            if (!canMerge(output, result.output)) continue;

            input.shrink(result.cost);
            inventory.setStackInSlot(INPUT_START + i, input.isEmpty() ? ItemStack.EMPTY : input);
            if (output.isEmpty()) {
                inventory.setStackInSlot(OUTPUT_START + i, result.output.copy());
            } else {
                ItemStack merged = output.copy();
                merged.grow(result.output.getCount());
                inventory.setStackInSlot(OUTPUT_START + i, merged);
            }
        }
    }

    private record CompressResult(ItemStack output, int cost) {}

    private CompressResult findCompress(Level level, ItemStack input) {
        boolean allow9 = mode != MODE_2X2;
        boolean allow4 = mode != MODE_3X3;
        if (allow9 && input.getCount() >= 9) {
            ItemStack out = cached(level, input, cache9, 3);
            if (!out.isEmpty()) return new CompressResult(out, 9);
        }
        if (allow4 && input.getCount() >= 4) {
            ItemStack out = cached(level, input, cache4, 2);
            if (!out.isEmpty()) return new CompressResult(out, 4);
        }
        return null;
    }

    private ItemStack cached(Level level, ItemStack input,
                             Map<StackKey, ItemStack> cache, int size) {
        StackKey key = StackKey.of(input);
        ItemStack cached = cache.get(key);
        if (cached != null) return cached;
        ItemStack result = craft(level, input.copyWithCount(1), size);
        cache.put(key, result);
        return result;
    }

    /** Fill a size x size corner of the 3x3 grid with single items and query the vanilla recipe. */
    private ItemStack craft(Level level, ItemStack single, int size) {
        for (int i = 0; i < 9; i++) grid9.setItem(i, ItemStack.EMPTY);
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                grid9.setItem(row * 3 + col, single.copy());
            }
        }
        Optional<CraftingRecipe> recipe =
            level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid9, level)
                .filter(r -> r instanceof CraftingRecipe)
                .map(r -> (CraftingRecipe) r);
        if (recipe.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = recipe.get().assemble(grid9, level.registryAccess());
        return result.isEmpty() ? ItemStack.EMPTY : result.copy();
    }

    private static boolean canMerge(ItemStack output, ItemStack result) {
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private static SidedItemHandler buildSided(ItemStackHandler inventory) {
        SidedItemHandler.Builder builder = SidedItemHandler.builder(inventory);
        for (Direction side : Direction.values()) {
            builder.insertRange(side, INPUT_START, INPUT_START + INPUT_SLOTS);
            builder.extractRange(side, OUTPUT_START, SLOT_COUNT);
        }
        return builder.build();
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
        return new FunnelMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("mode", mode);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        mode = Math.floorMod(tag.getInt("mode"), MODE_COUNT);
        cache9.clear();
        cache4.clear();
    }
}
