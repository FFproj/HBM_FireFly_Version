package com.fireflytech.core.api.fluid;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Side view of a single {@link HbmFluidStorage}: fill and/or drain can be disabled per face while
 * keeping the underlying tank's pressure layer visible to the HBM net.
 */
public final class FluidSideView implements HbmFluidStorage, InternalFluidHandler {

    private final HbmFluidStorage delegate;
    private final boolean allowFill;
    private final boolean allowDrain;

    public FluidSideView(HbmFluidStorage delegate, boolean allowFill, boolean allowDrain) {
        this.delegate = delegate;
        this.allowFill = allowFill;
        this.allowDrain = allowDrain;
    }

    /** Structural fill permission (used by {@link FluidHandlers} instead of fluid probing). */
    public boolean allowsFill() { return allowFill; }

    /** Structural drain permission (used by {@link FluidHandlers} instead of fluid probing). */
    public boolean allowsDrain() { return allowDrain; }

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

    @Override public int getTier() { return delegate.getTier(); }
    @Override public int getPressure() { return delegate.getPressure(); }
    @Override public boolean acceptsPressure(int pressure) { return delegate.acceptsPressure(pressure); }
    @Override public FluidPriority getPriority() { return delegate.getPriority(); }
    @Override public String name() { return delegate.name(); }

    @Override
    public IFluidHandler viewAtPressure(int pressure) {
        return delegate.acceptsPressure(pressure) ? this : null;
    }

    @Override
    public int fillInternal(FluidStack resource, FluidAction action) {
        if (!allowFill) return 0;
        if (delegate instanceof InternalFluidHandler internal) return internal.fillInternal(resource, action);
        return delegate.fill(resource, action);
    }

    @Override
    public FluidStack drainInternal(FluidStack resource, FluidAction action) {
        if (!allowDrain) return FluidStack.EMPTY;
        if (delegate instanceof InternalFluidHandler internal) return internal.drainInternal(resource, action);
        return delegate.drain(resource, action);
    }

    @Override
    public FluidStack drainInternal(int maxDrain, FluidAction action) {
        if (!allowDrain) return FluidStack.EMPTY;
        if (delegate instanceof InternalFluidHandler internal) return internal.drainInternal(maxDrain, action);
        return delegate.drain(maxDrain, action);
    }
}
