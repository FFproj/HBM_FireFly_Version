package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.FurnaceSteelMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Steel furnace, ported from {@code TileEntityFurnaceSteel}: three parallel vanilla smelting slots,
 * heat pulled from an {@link IHeatSource} directly below, {@code maxHeat=100,000 TU},
 * {@code processTime=40,000 TU}, bonus output at 100% (ore +25%, logs/tar +50%).
 */
public final class FurnaceSteelBehavior implements MachineBehavior {

    public static final String MACHINE = "furnace_steel";
    public static final int INPUTS = 3;
    public static final int OUTPUTS = 3;
    public static final int SLOT_COUNT = 6;
    public static final int MAX_HEAT = 100_000;
    public static final int PROCESS_TIME = 40_000;
    public static final double DIFFUSION = 0.05D;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot < INPUTS;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = buildSided();

    /**
     * Old {@code TileEntityFurnaceSteel#getAccessibleSlotsFromSide} exposed all six slots on every
     * side: insert 0-2 (inputs), extract 3-5 (outputs).
     */
    private SidedItemHandler buildSided() {
        return SidedItemHandler.builder(inventory)
            .insertAllSides(0, 1, 2)
            .extractAllSides(3, 4, 5)
            .build();
    }

    private final SimpleContainer[] recipeInputs = {
        new SimpleContainer(1), new SimpleContainer(1), new SimpleContainer(1)
    };
    private final ItemStack[] lastInputs = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    private final ItemStack[] results = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    private final int[] progress = new int[INPUTS];
    private final int[] bonus = new int[INPUTS];
    private int heat;
    private boolean dirty;
    private boolean smelting;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int heat() {
        return heat;
    }

    public int progress(int index) {
        return index >= 0 && index < INPUTS ? progress[index] : 0;
    }

    public int bonus(int index) {
        return index >= 0 && index < INPUTS ? bonus[index] : 0;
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

        pullHeat(level, be.getBlockPos());
        smelting = false;
        int burn = (heat - MAX_HEAT / 3) / 10;
        if (burn <= 0) return;
        boolean changed = false;

        for (int i = 0; i < INPUTS; i++) {
            ItemStack input = inventory.getStackInSlot(i);
            if (lastInputs[i] == null || !ItemStack.isSameItemSameTags(input, lastInputs[i])) {
                lastInputs[i] = input.copy();
                progress[i] = 0;
                bonus[i] = 0;
                results[i] = findResult(level, i, input);
            }
            if (results[i].isEmpty() || !canOutput(i, results[i])) continue;

            progress[i] += burn;
            heat -= burn;
            smelting = true;
            changed = true;
            if (progress[i] >= PROCESS_TIME) {
                addOutput(i, results[i]);
                addBonus(i, input);
                while (bonus[i] >= 100) {
                    addOutput(i, results[i]);
                    bonus[i] -= 100;
                }
                input.shrink(1);
                inventory.setStackInSlot(i, input.isEmpty() ? ItemStack.EMPTY : input);
                progress[i] = 0;
                results[i] = findResult(level, i, input);
            }
        }
        if (heat < 0) heat = 0;
        // Old TileEntityFurnaceSteel: SOOT_PER_SECOND * 2 every second while smelting.
        if (smelting && level.getGameTime() % 20L == 0L) {
            PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.08F);
        }
        if (changed) be.setChanged();
    }

    private void pullHeat(Level level, BlockPos pos) {
        if (heat >= MAX_HEAT) return;
        BlockEntity below = level.getBlockEntity(pos.below());
        if (below instanceof IHeatSource source) {
            int diff = source.getHeatStored() - heat;
            if (diff > 0) {
                int moved = (int) Math.ceil(diff * DIFFUSION);
                source.useUpHeat(moved);
                heat = Math.min(MAX_HEAT, heat + moved);
                return;
            }
        }
        heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
    }

    private ItemStack findResult(Level level, int index, ItemStack input) {
        if (input.isEmpty()) return ItemStack.EMPTY;
        recipeInputs[index].setItem(0, input);
        Optional<SmeltingRecipe> recipe =
            level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, recipeInputs[index], level);
        return recipe.map(r -> r.getResultItem(level.registryAccess()).copy()).orElse(ItemStack.EMPTY);
    }

    private boolean canOutput(int index, ItemStack result) {
        ItemStack output = inventory.getStackInSlot(INPUTS + index);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void addOutput(int index, ItemStack result) {
        ItemStack output = inventory.getStackInSlot(INPUTS + index);
        if (output.isEmpty()) {
            inventory.setStackInSlot(INPUTS + index, result.copy());
        } else {
            output.grow(result.getCount());
            inventory.setStackInSlot(INPUTS + index, output);
        }
    }

    /** Old addBonus: ore +25%, logs +50%, anyTar +50%. */
    private void addBonus(int index, ItemStack stack) {
        String path = stack.getItem().builtInRegistryHolder().key().location().getPath();
        if (path.startsWith("ore_")) {
            bonus[index] += 25;
        } else if (path.startsWith("log") || path.contains("wood")) {
            bonus[index] += 50;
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
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new FurnaceSteelMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("heat", heat);
        tag.putIntArray("progress", progress);
        tag.putIntArray("bonus", bonus);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        heat = Math.max(0, Math.min(MAX_HEAT, tag.getInt("heat")));
        int[] p = tag.getIntArray("progress");
        int[] b = tag.getIntArray("bonus");
        for (int i = 0; i < INPUTS; i++) {
            progress[i] = i < p.length ? Math.max(0, p[i]) : 0;
            bonus[i] = i < b.length ? Math.max(0, b[i]) : 0;
        }
    }
}
