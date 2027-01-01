package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.energy.SimpleEnergyStorage;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.common.blockentity.EnergyBlockEntity;
import com.fireflytech.core.common.capability.ItemHandlerProvider;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Electric furnace: an FE-powered smelter that runs the vanilla smelting recipes (data-driven).
 * Receives FE from an adjacent cable; GUI-less; hand-fed or automated through the slots. The
 * smelt recipe for the current input is resolved once per operation (not every tick) into
 * {@link #result}.
 *
 * <p>Interface rules: input slot 0 accepts insert from top/horizontal faces, output slot 1
 * extracts from the bottom/horizontal faces. The result stays in the output slot instead of
 * dropping on the ground, so item pipes can pull it.
 */
public class ElectricFurnaceBlockEntity extends EnergyBlockEntity {

    public static final int ENERGY_CAPACITY = 10_000;
    public static final int ENERGY_PER_OP = 20;
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int SLOT_COUNT = 2;

    /** Reused recipe-input view so the recipe lookup never allocates a fresh container per tick. */
    private final SimpleContainer recipeInput = new SimpleContainer(1);

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == INPUT && isSmeltable(ElectricFurnaceBlockEntity.this.level, stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final SidedItemHandler sided = buildSided();
    private final ItemHandlerProvider itemProvider = new ItemHandlerProvider(this::itemHandlerForSide);

    private int progress;
    private ItemStack result = ItemStack.EMPTY;
    private int cookTime;

    public ElectricFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRIC_FURNACE.get(), pos, state, createStorage());
    }

    private static SimpleEnergyStorage createStorage() {
        return new SimpleEnergyStorage(ENERGY_CAPACITY, 1_000, 1_000);
    }

    private SidedItemHandler buildSided() {
        SidedItemHandler.Builder b = SidedItemHandler.builder(inventory)
            .insert(Direction.UP, INPUT)
            .extract(Direction.DOWN, OUTPUT);
        for (Direction side : Direction.values()) {
            if (!side.getAxis().isHorizontal()) continue;
            b.insert(side, INPUT).extract(side, OUTPUT);
        }
        return b.build();
    }

    private IItemHandler itemHandlerForSide(@Nullable Direction side) {
        return sided.forSide(side);
    }

    private boolean isSmeltable(@Nullable Level level, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (level == null) return true; // during construction/teardown there is nothing to resolve
        recipeInput.setItem(0, stack);
        return level.getRecipeManager()
            .getRecipeFor(RecipeType.SMELTING, recipeInput, level).isPresent();
    }

    private boolean canAccept(ItemStack out) {
        ItemStack slot = inventory.getStackInSlot(OUTPUT);
        if (slot.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(slot, out)) return false;
        int limit = Math.min(inventory.getSlotLimit(OUTPUT), out.getMaxStackSize());
        return slot.getCount() + out.getCount() <= limit;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ElectricFurnaceBlockEntity furnace) {
        if (level.isClientSide) return;

        ItemStack input = furnace.inventory.getStackInSlot(INPUT);
        if (input.isEmpty()) {
            furnace.progress = 0;
            furnace.result = ItemStack.EMPTY;
            return;
        }
        if (furnace.progress == 0) {
            furnace.recipeInput.setItem(0, input);
            Optional<SmeltingRecipe> recipe =
                level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, furnace.recipeInput, level);
            if (recipe.isPresent()) {
                furnace.result = recipe.get().getResultItem(level.registryAccess()).copy();
                furnace.cookTime = recipe.get().getCookingTime();
            } else {
                furnace.result = ItemStack.EMPTY;
                return;
            }
        }
        if (furnace.result.isEmpty() || furnace.energy.getEnergyStored() < ENERGY_PER_OP) return;
        // Wait for the output slot instead of dropping the result on the ground.
        if (!furnace.canAccept(furnace.result)) return;

        furnace.energy.extractEnergy(ENERGY_PER_OP, false);
        furnace.progress++;
        furnace.setChanged();
        if (furnace.progress >= furnace.cookTime) {
            furnace.inventory.extractItem(INPUT, 1, false);
            furnace.inventory.insertItem(OUTPUT, furnace.result.copy(), false);
            furnace.progress = 0;
            furnace.result = ItemStack.EMPTY;
        }
    }

    /** Insert a smeltable item from the player's hand. Returns true if anything was accepted. */
    public boolean tryInsert(Level level, ItemStack stack) {
        if (!isSmeltable(level, stack)) return false;
        // Insert a copy: ItemStackHandler may keep the passed instance in its slot, so mutating
        // the player's stack afterwards must not touch the stored copy.
        ItemStack remainder = inventory.insertItem(INPUT, stack.copy(), false);
        int accepted = stack.getCount() - remainder.getCount();
        if (accepted <= 0) return false;
        stack.setCount(remainder.getCount());
        return true;
    }

    public int getProgress() {
        return progress;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        LazyOptional<T> provided = itemProvider.getCapability(cap, side);
        return provided.isPresent() ? provided : super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemProvider.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("progress", progress);
        tag.putInt("cookTime", cookTime);
        if (!result.isEmpty()) tag.put("result", result.save(new CompoundTag()));
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        progress = tag.getInt("progress");
        cookTime = tag.getInt("cookTime");
        result = tag.contains("result") ? ItemStack.of(tag.getCompound("result")) : ItemStack.EMPTY;
        if (tag.contains("inventory")) {
            inventory.deserializeNBT(tag.getCompound("inventory"));
        } else if (tag.contains("input")) {
            // Legacy pre-interface save: one bare input stack, no output slot.
            inventory.setStackInSlot(INPUT, ItemStack.of(tag.getCompound("input")));
        }
    }
}
