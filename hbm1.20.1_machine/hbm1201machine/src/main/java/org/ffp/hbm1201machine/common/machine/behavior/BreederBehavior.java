package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.BreedingRod;
import org.ffp.hbm1201machine.common.menu.BreederMenu;
import org.ffp.hbm1201machine.common.recipe.BreederRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Breeding reactor, ported from {@code TileEntityMachineReactorBreeding}.
 *
 * <p>Two slots (rod input/output). Neutron flux is summed from the four horizontally adjacent
 * research reactors; a recipe needs at least its {@code flux} value and progresses at
 * {@code 0.0025 * flux / requiredFlux} per tick. No FE.
 */
public final class BreederBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_reactor_breeding";
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int SLOT_COUNT = 2;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == INPUT && stack.getItem() instanceof BreedingRod;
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

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT)
        .extractAllSides(OUTPUT)
        .build();

    private int flux;
    private float progress;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public int flux() { return flux; }
    public int progressPercent() { return (int) (progress * 100.0F); }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        flux = collectFlux(level, be.getBlockPos());
        ItemStack input = inventory.getStackInSlot(INPUT);
        BreederRecipe recipe = findRecipe(level, input);
        if (recipe == null || flux < recipe.flux() || !canOutput(recipe.output())) {
            progress = 0.0F;
            return;
        }

        progress += 0.0025F * ((float) flux / recipe.flux());
        if (progress >= 1.0F) {
            progress = 0.0F;
            produce(recipe);
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private static int collectFlux(Level level, BlockPos pos) {
        int total = 0;
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH,
                Direction.EAST, Direction.WEST}) {
            BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
            if (neighbor instanceof MachineBlockEntity machine
                    && machine.behavior() instanceof ResearchReactorBehavior reactor) {
                total += reactor.totalFlux();
            }
        }
        return total;
    }

    @Nullable
    private static BreederRecipe findRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (BreederRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.BREEDER.get())) {
            if (recipe.input().test(stack)) return recipe;
        }
        return null;
    }

    private boolean canOutput(ItemStack result) {
        return ItemSlotUtil.canInsert(inventory, OUTPUT, result);
    }

    private void produce(BreederRecipe recipe) {
        ItemStack input = inventory.getStackInSlot(INPUT);
        input.shrink(1);
        inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
        ItemSlotUtil.insert(inventory, OUTPUT, recipe.output());
    }

    @Override
    public IItemHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new BreederMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Flux: §f" + flux,
            "§7Progress: §f" + progressPercent() + "%");
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(progress > 0.0F ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putFloat("progress", progress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        progress = tag.getFloat("progress");
    }
}
