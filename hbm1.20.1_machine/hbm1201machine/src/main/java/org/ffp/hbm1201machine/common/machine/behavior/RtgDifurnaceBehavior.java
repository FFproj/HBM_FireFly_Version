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
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.menu.RtgDifurnaceMenu;
import org.ffp.hbm1201machine.common.recipe.BlastFurnaceRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * RTG blast furnace, ported from {@code TileEntityDiFurnaceRTG} (old block ids
 * {@code machine_difurnace_rtg_off}/{@code _on}, folded into one port block).
 *
 * <ul>
 *   <li>nine slots: two order-independent inputs 0/1, output 2, six RTG pellet slots 3..8;</li>
 *   <li>the pellet heat sum is the process speed; at least 15 heat is needed to run;</li>
 *   <li>one operation needs 1,200 speed-ticks, using the same
 *       {@code hbm1201machine:blast_furnace} recipes as the brick blast furnace;</li>
 *   <li>no FE is involved.</li>
 * </ul>
 *
 * <p>Old per-slot side modes ({@code sideUpper}/{@code sideLower}, cycled by right-clicking an
 * empty input slot) are not reproduced yet; both inputs accept items from every face.
 */
public final class RtgDifurnaceBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_difurnace_rtg";

    public static final int INPUT_UPPER = 0;
    public static final int INPUT_LOWER = 1;
    public static final int OUTPUT = 2;
    public static final int PELLET_START = 3;
    public static final int PELLET_END = 8; // inclusive
    public static final int SLOT_COUNT = 9;

    /** Old {@code timeRequired}. */
    public static final int PROCESS_TIME = 1_200;
    /** Old {@code hasPower()}: processSpeed must reach 15 heat. */
    public static final int MIN_HEAT = 15;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == OUTPUT) return false;
            if (slot >= PELLET_START && slot <= PELLET_END) return RtgHeat.isPellet(stack);
            return !RtgHeat.isPellet(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot >= PELLET_START && slot <= PELLET_END ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_UPPER, INPUT_LOWER,
            PELLET_START, PELLET_START + 1, PELLET_START + 2,
            PELLET_START + 3, PELLET_START + 4, PELLET_START + 5)
        .extractAllSides(OUTPUT)
        .build();

    private int progress;
    private int heat;
    private boolean processing;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int progress() {
        return progress;
    }

    public int heat() {
        return heat;
    }

    public boolean isProcessing() {
        return processing;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        int currentHeat = RtgHeat.sum(inventory, PELLET_START, PELLET_END + 1);
        boolean changed = currentHeat != heat;
        heat = currentHeat;
        processing = false;

        if (heat >= MIN_HEAT && canProcess(level)) {
            progress += heat;
            processing = true;
            if (progress >= PROCESS_TIME) {
                progress = 0;
                produce(level);
            }
        } else {
            progress = 0;
        }

        if (changed || dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private boolean canProcess(Level level) {
        ItemStack upper = inventory.getStackInSlot(INPUT_UPPER);
        ItemStack lower = inventory.getStackInSlot(INPUT_LOWER);
        if (upper.isEmpty() || lower.isEmpty()) return false;
        BlastFurnaceRecipe recipe = findRecipe(level, upper, lower);
        if (recipe == null) return false;
        ItemStack output = recipe.result();
        ItemStack existing = inventory.getStackInSlot(OUTPUT);
        if (existing.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(existing, output)) return false;
        return existing.getCount() + output.getCount() <= existing.getMaxStackSize();
    }

    private void produce(Level level) {
        ItemStack upper = inventory.getStackInSlot(INPUT_UPPER);
        ItemStack lower = inventory.getStackInSlot(INPUT_LOWER);
        BlastFurnaceRecipe recipe = findRecipe(level, upper, lower);
        if (recipe == null) return;
        int[] take = recipe.takeCounts(upper, lower);
        if (take == null) return;
        ItemStack output = recipe.result();
        ItemStack existing = inventory.getStackInSlot(OUTPUT);
        if (existing.isEmpty()) {
            inventory.setStackInSlot(OUTPUT, output);
        } else {
            existing.grow(output.getCount());
            inventory.setStackInSlot(OUTPUT, existing);
        }
        upper.shrink(take[0]);
        lower.shrink(take[1]);
        inventory.setStackInSlot(INPUT_UPPER, upper.isEmpty() ? ItemStack.EMPTY : upper);
        inventory.setStackInSlot(INPUT_LOWER, lower.isEmpty() ? ItemStack.EMPTY : lower);
        dirty = true;
    }

    @Nullable
    private BlastFurnaceRecipe findRecipe(Level level, ItemStack upper, ItemStack lower) {
        for (BlastFurnaceRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.BLAST_FURNACE.get())) {
            if (recipe.matchesStacks(upper, lower)) return recipe;
        }
        return null;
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
        return new RtgDifurnaceMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§6Heat: §f" + heat + " TU",
            "§7Progress: §f" + progress + " / " + PROCESS_TIME,
            "§7State: " + (processing ? "§aSmelting" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(processing ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("progress", progress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        progress = tag.getInt("progress");
    }
}
