package com.fireflytech.core.api.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Side-aware view of a machine inventory. Each direction gets an explicit insert/extract slot
 * mask; {@code null} side (unsided capability queries) keeps full delegate access for
 * compatibility. A direction with no declared mask returns {@code null} from
 * {@link #forSide(Direction)}, which the capability provider turns into an absent capability.
 */
public final class SidedItemHandler implements IItemHandler {

    private static final class Access {
        final java.util.BitSet insert = new java.util.BitSet();
        final java.util.BitSet extract = new java.util.BitSet();
    }

    private final IItemHandler delegate;
    private final Map<Direction, Access> bySide;

    private SidedItemHandler(IItemHandler delegate, Map<Direction, Access> bySide) {
        this.delegate = delegate;
        this.bySide = bySide;
    }

    public static Builder builder(IItemHandler delegate) {
        return new Builder(delegate);
    }

    private boolean insertAllowed(@Nullable Direction side, int slot) {
        if (side == null) return true;
        Access access = bySide.get(side);
        return access != null && access.insert.get(slot);
    }

    private boolean extractAllowed(@Nullable Direction side, int slot) {
        if (side == null) return true;
        Access access = bySide.get(side);
        return access != null && access.extract.get(slot);
    }

    @Override
    public int getSlots() {
        return delegate.getSlots();
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        return delegate.getStackInSlot(slot);
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        // The public IItemHandler surface has no side; the capability provider already hands out a
        // per-side wrapper, so unsided insertion uses the delegate's own validation.
        return delegate.insertItem(slot, stack, simulate);
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        return delegate.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return delegate.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return delegate.isItemValid(slot, stack);
    }

    /**
     * Per-side wrapper handed out by the capability provider, or {@code null} when this face has
     * no declared access. Returning null makes the capability absent, so pipes do not attach to a
     * disabled face (分析/243).
     */
    @Nullable
    public IItemHandler forSide(@Nullable Direction side) {
        if (side == null) return delegate;
        Access access = bySide.get(side);
        if (access == null) return null;
        return new IItemHandler() {
            @Override public int getSlots() { return delegate.getSlots(); }
            @Override public @NotNull ItemStack getStackInSlot(int slot) { return delegate.getStackInSlot(slot); }
            @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                return insertAllowed(side, slot) ? delegate.insertItem(slot, stack, simulate) : stack;
            }
            @Override public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                return extractAllowed(side, slot) ? delegate.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
            @Override public int getSlotLimit(int slot) { return delegate.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return insertAllowed(side, slot) && delegate.isItemValid(slot, stack);
            }
        };
    }

    public static final class Builder {
        private final IItemHandler delegate;
        private final Map<Direction, Access> bySide = new EnumMap<>(Direction.class);

        private Builder(IItemHandler delegate) {
            this.delegate = delegate;
        }

        private Access access(Direction side) {
            return bySide.computeIfAbsent(side, k -> new Access());
        }

        public Builder insert(Direction side, int... slots) {
            Access access = access(side);
            for (int slot : slots) access.insert.set(slot);
            return this;
        }

        public Builder extract(Direction side, int... slots) {
            Access access = access(side);
            for (int slot : slots) access.extract.set(slot);
            return this;
        }

        public Builder insertRange(Direction side, int from, int toExclusive) {
            for (int i = from; i < toExclusive; i++) insert(side, i);
            return this;
        }

        public Builder extractRange(Direction side, int from, int toExclusive) {
            for (int i = from; i < toExclusive; i++) extract(side, i);
            return this;
        }

        public Builder insertAllSides(int... slots) {
            for (Direction side : Direction.values()) insert(side, slots);
            return this;
        }

        public Builder extractAllSides(int... slots) {
            for (Direction side : Direction.values()) extract(side, slots);
            return this;
        }

        public SidedItemHandler build() {
            return new SidedItemHandler(delegate, bySide);
        }
    }

}
