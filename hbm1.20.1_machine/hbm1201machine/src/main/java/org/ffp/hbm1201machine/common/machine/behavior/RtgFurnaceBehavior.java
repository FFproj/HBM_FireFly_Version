package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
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
import org.ffp.hbm1201machine.common.menu.RtgFurnaceMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * RTG furnace, ported from {@code TileEntityRtgFurnace} (old block ids
 * {@code machine_rtg_furnace_off}/{@code _on}, folded into one port block).
 *
 * <ul>
 *   <li>five slots: input 0, RTG pellets 1..3, output 4;</li>
 *   <li>three pellets supply heat through {@link RtgHeat}; no FE is involved;</li>
 *   <li>one smelt needs 1,000 heat units; progress advances by the current heat every tick,
 *       i.e. a 50-heat pellet smelts an item every 20 ticks;</li>
 *   <li>vanilla smelting recipes are used, exactly like old {@code FurnaceRecipes};</li>
 *   <li>old pellets decay into depleted pellets; like the existing RTG generator, this port
 *       keeps them at full heat for now (see {@link RtgHeat}).</li>
 * </ul>
 */
public final class RtgFurnaceBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_rtg_furnace";

    public static final int INPUT = 0;
    public static final int PELLET_START = 1;
    public static final int PELLET_END = 3; // inclusive
    public static final int OUTPUT = 4;
    public static final int SLOT_COUNT = 5;

    /** Old {@code processingSpeed}: 1,000 heat units per smelt. */
    public static final int PROCESS_TIME = 1_000;
    /** Old {@code hasPower}: the machine runs while at least one pellet is loaded. */
    public static final int MIN_HEAT = 1;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == INPUT) return !RtgHeat.isPellet(stack);
            if (slot >= PELLET_START && slot <= PELLET_END) return RtgHeat.isPellet(stack);
            return false;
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

    /** Old slot access: any face may insert input/pellets, only the output may be extracted. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT, PELLET_START, PELLET_START + 1, PELLET_START + 2)
        .extractAllSides(OUTPUT)
        .build();

    private final SimpleContainer recipeInput = new SimpleContainer(1);

    private int progress;
    private int heat;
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
        return progress > 0;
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

        if (heat >= MIN_HEAT && canProcess(level)) {
            progress += heat;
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
        ItemStack input = inventory.getStackInSlot(INPUT);
        if (input.isEmpty()) return false;
        ItemStack result = findResult(level, input);
        if (result.isEmpty()) return false;
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void produce(Level level) {
        ItemStack input = inventory.getStackInSlot(INPUT);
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
        dirty = true;
    }

    @Nullable
    private ItemStack findResult(Level level, ItemStack input) {
        recipeInput.setItem(0, input);
        Optional<SmeltingRecipe> recipe =
            level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, recipeInput, level);
        return recipe.map(value -> value.getResultItem(level.registryAccess()).copy())
            .orElse(ItemStack.EMPTY);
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
        return new RtgFurnaceMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§6Heat: §f" + heat + " TU",
            "§7Progress: §f" + progress + " / " + PROCESS_TIME,
            "§7State: " + (isProcessing() ? "§aSmelting" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(isProcessing() ? MachineStatus.WORKING : MachineStatus.IDLE);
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
