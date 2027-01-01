package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.menu.DifurnaceMenu;
import org.ffp.hbm1201machine.common.recipe.BlastFurnaceRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Brick blast furnace, ported from {@code TileEntityDiFurnace}:
 * <ul>
 *   <li>four slots: upper input 0, lower input 1, fuel 2, output 3; no FE;</li>
 *   <li>12,800 TU fuel buffer, 400 progress per item; a
 *       {@code machine_difurnace_extension} directly above gives +3 progress/tick instead of +1;</li>
 *   <li>the old hand-written fuel table (coal 200, coal block 2,000, lava bucket 12,800,
 *       blaze rod/powder, lignite, coal dust, coke 400);</li>
 *   <li>two order-independent item inputs matched against
 *       {@code hbm1201machine:blast_furnace} recipes.</li>
 * </ul>
 */
public final class DifurnaceBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_difurnace";
    public static final String EXTENSION = "machine_difurnace_extension";

    public static final int INPUT_UPPER = 0;
    public static final int INPUT_LOWER = 1;
    public static final int FUEL = 2;
    public static final int OUTPUT = 3;
    public static final int SLOT_COUNT = 4;

    public static final int MAX_FUEL = 12_800;
    public static final int PROCESS_TIME = 400;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT_UPPER, INPUT_LOWER -> true;
                case FUEL -> fuelValue(stack) > 0;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Old accessible slots {0,1,2,3}; only slot 3 may be extracted. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_UPPER, INPUT_LOWER, FUEL)
        .extractAllSides(OUTPUT)
        .build();

    private int progress;
    private int fuel;
    private boolean processing;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int progress() {
        return progress;
    }

    public int fuel() {
        return fuel;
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

        intakeFuel();
        processing = false;
        if (canProcess(level)) {
            fuel--;
            progress += hasExtension(level, be) ? 3 : 1;
            processing = true;
            if (progress >= PROCESS_TIME) {
                progress -= PROCESS_TIME;
                produce(level);
            }
            if (fuel < 0) fuel = 0;
        } else {
            progress = 0;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Old fuel intake: only while the buffer can take the whole item's value. */
    private void intakeFuel() {
        ItemStack stack = inventory.getStackInSlot(FUEL);
        int value = fuelValue(stack);
        if (value <= 0 || fuel > MAX_FUEL - value) return;
        fuel += value;
        ItemStack remainder = stack.getCount() <= 1
            ? stack.getItem().getCraftingRemainingItem(stack)
            : stack.copyWithCount(stack.getCount() - 1);
        inventory.setStackInSlot(FUEL, remainder == null ? ItemStack.EMPTY : remainder);
        dirty = true;
    }

    private boolean hasExtension(Level level, MachineHost be) {
        var extension = ModBlocks.MACHINES.get(EXTENSION);
        return extension != null && level.getBlockState(be.getBlockPos().above())
            .is(extension.get());
    }

    private boolean canProcess(Level level) {
        if (fuel <= 0) return false;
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

    /** Old {@code getItemPower} table (lignite/coke ids mapped onto the ported items). */
    public static int fuelValue(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return switch (path) {
            case "coal" -> 200;
            case "coal_block" -> 2_000;
            case "lava_bucket" -> 12_800;
            case "blaze_rod" -> 1_000;
            case "blaze_powder" -> 300;
            case "lignite" -> 150;
            case "powder_lignite" -> 150;
            case "powder_coal" -> 200;
            case "coke", "coke_coal", "coke_lignite", "coke_petroleum" -> 400;
            case "solid_fuel" -> 400;
            default -> 0;
        };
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
        return new DifurnaceMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§6Fuel: §f" + fuel + " / " + MAX_FUEL + " TU",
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
        tag.putInt("fuel", fuel);
        tag.putInt("progress", progress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        fuel = Math.max(0, Math.min(MAX_FUEL, tag.getInt("fuel")));
        progress = Math.max(0, tag.getInt("progress"));
    }
}
