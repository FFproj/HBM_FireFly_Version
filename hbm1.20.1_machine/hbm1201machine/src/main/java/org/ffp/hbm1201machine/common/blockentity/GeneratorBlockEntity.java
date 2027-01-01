package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.energy.EnergyStorage64;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.common.blockentity.EnergyBlockEntity;
import com.fireflytech.core.common.capability.ItemHandlerProvider;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Combustion generator: burns any solid furnace fuel into a native FE buffer. It is a pure
 * energy <em>source</em> — it never receives from the grid; adjacent cables drain it (see
 * {@code CableBlockEntity}). GUI-less; hand-fed or automated through the fuel slot.
 *
 * <p>The fuel slot is insert-only from every side, so pipes/hand insertion can fill it but
 * automation can never pull fuel back out.
 */
public class GeneratorBlockEntity extends EnergyBlockEntity {

    public static final int ENERGY_CAPACITY = 20_000;
    public static final int ENERGY_PER_TICK = 20;
    public static final int MAX_EXTRACT = 1_000;
    public static final int FUEL_SLOT = 0;

    private final SourceBuffer buffer;

    private final ItemStackHandler fuel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return burnTime(stack) > 0;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(fuel)
        .insertAllSides(FUEL_SLOT).build();

    private final ItemHandlerProvider itemProvider = new ItemHandlerProvider(this::itemHandlerForSide);

    private int burnTicks;

    public GeneratorBlockEntity(BlockPos pos, BlockState state) {
        this(createBuffer(), pos, state);
    }

    private static SourceBuffer createBuffer() {
        return new SourceBuffer(ENERGY_CAPACITY, MAX_EXTRACT);
    }

    private GeneratorBlockEntity(SourceBuffer buffer, BlockPos pos, BlockState state) {
        super(ModBlockEntities.GENERATOR.get(), pos, state, buffer);
        this.buffer = buffer;
    }

    private static int burnTime(ItemStack stack) {
        return stack.isEmpty() ? 0 : ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
    }

    private IItemHandler itemHandlerForSide(@Nullable Direction side) {
        return sided.forSide(side);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity gen) {
        if (level.isClientSide) return;

        boolean changed = false;
        if (gen.burnTicks > 0) {
            gen.burnTicks--;
            gen.buffer.produce(ENERGY_PER_TICK);
            changed = true;
        }
        if (gen.burnTicks == 0 && gen.buffer.getEnergyStored() < gen.buffer.getMaxEnergyStored()) {
            ItemStack stack = gen.fuel.getStackInSlot(FUEL_SLOT);
            int burn = burnTime(stack);
            if (burn > 0) {
                gen.fuel.extractItem(FUEL_SLOT, 1, false);
                gen.burnTicks = burn;
                changed = true;
            }
        }
        if (changed) gen.setChanged();
    }

    /** Insert a fuel stack from the player's hand. Returns true if anything was accepted. */
    public boolean tryInsertFuel(ItemStack stack) {
        if (burnTime(stack) <= 0) return false;
        // Insert a copy: ItemStackHandler may keep the passed instance in its slot, so mutating
        // the player's stack afterwards must not touch the stored copy.
        ItemStack remainder = fuel.insertItem(FUEL_SLOT, stack.copy(), false);
        int accepted = stack.getCount() - remainder.getCount();
        if (accepted <= 0) return false;
        stack.setCount(remainder.getCount());
        return true;
    }

    public int getBurnTicks() {
        return burnTicks;
    }

    public ItemStackHandler inventory() {
        return fuel;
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
        tag.putInt("burnTicks", burnTicks);
        tag.put("fuelSlot", fuel.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        burnTicks = tag.getInt("burnTicks");
        if (tag.contains("fuelSlot")) {
            fuel.deserializeNBT(tag.getCompound("fuelSlot"));
        } else if (tag.contains("fuel")) {
            // Legacy pre-interface save: one bare stack, outside any inventory.
            fuel.setStackInSlot(FUEL_SLOT, ItemStack.of(tag.getCompound("fuel")));
        }
    }

    /**
     * A pure FE source buffer: extract-only to the grid (drained by cables), filled from within
     * by fuel burn. A {@code maxReceive} of 0 would make {@code receiveEnergy} refuse, so
     * production writes the protected {@code energy} field directly via {@link #produce}.
     */
    static final class SourceBuffer extends EnergyStorage64 {

        SourceBuffer(int capacity, int maxExtract) {
            super(capacity, 0, maxExtract);
        }

        void produce(int amount) {
            this.energy = Math.min(this.capacity, this.energy + amount);
        }
    }
}
