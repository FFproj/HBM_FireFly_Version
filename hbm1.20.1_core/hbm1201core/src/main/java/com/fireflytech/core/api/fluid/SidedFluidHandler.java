package com.fireflytech.core.api.fluid;

import net.minecraft.core.Direction;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Side-aware view of a machine fluid storage. Each direction gets an explicit fill/drain flag;
 * {@code null} side (unsided capability queries) keeps full delegate access for compatibility.
 *
 * <p>Mirrors {@code api.machine.SidedItemHandler}: behaviours declare which faces may fill and/or
 * drain, and the capability provider hands out {@link #forSide(Direction)}. A side with no
 * declared access returns {@code null}, making the capability absent so pipes do not attach
 * (分析/243).
 */
public final class SidedFluidHandler implements IFluidHandler {

    private static final class Access {
        boolean fill;
        boolean drain;
    }

    private final IFluidHandler delegate;
    private final Map<Direction, Access> bySide;

    private SidedFluidHandler(IFluidHandler delegate, Map<Direction, Access> bySide) {
        this.delegate = delegate;
        this.bySide = bySide;
    }

    public static Builder builder(IFluidHandler delegate) {
        return new Builder(delegate);
    }

    @Override
    public int getTanks() {
        return delegate.getTanks();
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tank) {
        return delegate.getFluidInTank(tank);
    }

    @Override
    public int getTankCapacity(int tank) {
        return delegate.getTankCapacity(tank);
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        return delegate.isFluidValid(tank, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        // The public IFluidHandler surface has no side; the capability provider already hands out
        // a per-side wrapper, so unsided access uses the delegate's own rules.
        return delegate.fill(resource, action);
    }

    @Override
    public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
        return delegate.drain(resource, action);
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
        return delegate.drain(maxDrain, action);
    }

    /**
     * Per-side wrapper handed out by the capability provider, or {@code null} when this face has
     * no declared access. Returning null makes the capability absent, so pipes do not attach to a
     * disabled face (分析/243).
     */
    @Nullable
    public IFluidHandler forSide(@Nullable Direction side) {
        if (side == null) return delegate;
        Access access = bySide.get(side);
        if (access == null) return null;
        if (access.fill && access.drain) return delegate;

        boolean allowFill = access.fill;
        boolean allowDrain = access.drain;
        return new IFluidHandler() {
            @Override public int getTanks() { return delegate.getTanks(); }
            @Override public @NotNull FluidStack getFluidInTank(int tank) { return delegate.getFluidInTank(tank); }
            @Override public int getTankCapacity(int tank) { return delegate.getTankCapacity(tank); }
            @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
                return allowFill && delegate.isFluidValid(tank, stack);
            }
            @Override public int fill(FluidStack resource, FluidAction action) {
                return allowFill ? delegate.fill(resource, action) : 0;
            }
            @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
                return allowDrain ? delegate.drain(resource, action) : FluidStack.EMPTY;
            }
            @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
                return allowDrain ? delegate.drain(maxDrain, action) : FluidStack.EMPTY;
            }
        };
    }

    public static final class Builder {
        private final IFluidHandler delegate;
        private final Map<Direction, Access> bySide = new EnumMap<>(Direction.class);

        private Builder(IFluidHandler delegate) {
            this.delegate = delegate;
        }

        private Access access(Direction side) {
            return bySide.computeIfAbsent(side, k -> new Access());
        }

        public Builder fill(Direction side) {
            access(side).fill = true;
            return this;
        }

        public Builder drain(Direction side) {
            access(side).drain = true;
            return this;
        }

        public Builder fillAllSides() {
            for (Direction side : Direction.values()) fill(side);
            return this;
        }

        public Builder drainAllSides() {
            for (Direction side : Direction.values()) drain(side);
            return this;
        }

        public SidedFluidHandler build() {
            return new SidedFluidHandler(delegate, bySide);
        }
    }

}
