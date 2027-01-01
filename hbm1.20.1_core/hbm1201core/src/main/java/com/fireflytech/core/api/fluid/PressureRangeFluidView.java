package com.fireflytech.core.api.fluid;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Per-face pressure window (分析/536 P2b): exposes a storage only on the configured HBM pressure
 * layers. The delegate's own pressure/priority/throughput are preserved, so wrapping a tank here
 * does not collapse it to pressure 0 the way a plain {@code IFluidHandler} wrapper would.
 */
public final class PressureRangeFluidView implements HbmFluidStorage, InternalFluidHandler {

    private final IFluidHandler delegate;
    private final int minPressure;
    private final int maxPressure;

    public PressureRangeFluidView(IFluidHandler delegate, int minPressure, int maxPressure) {
        this.delegate = delegate;
        this.minPressure = Math.max(0, Math.min(5, minPressure));
        // Keep max < min when the aggregated window is empty: allowsPressure() then rejects
        // every layer instead of silently widening to a single layer.
        this.maxPressure = Math.max(-1, Math.min(5, maxPressure));
    }

    private HbmFluidStorage storage() {
        return delegate instanceof HbmFluidStorage storage ? storage : null;
    }

    public boolean allowsPressure(int pressure) {
        return pressure >= minPressure && pressure <= maxPressure;
    }

    private int rangeMask() {
        int mask = 0;
        for (int p = minPressure; p <= maxPressure; p++) mask |= 1 << p;
        return mask;
    }

    @Override public int getTanks() { return delegate.getTanks(); }
    @Override public @NotNull FluidStack getFluidInTank(int tank) { return delegate.getFluidInTank(tank); }
    @Override public int getTankCapacity(int tank) { return delegate.getTankCapacity(tank); }
    @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        return delegate.isFluidValid(tank, stack);
    }
    @Override public int fill(FluidStack resource, FluidAction action) {
        return delegate.fill(resource, action);
    }
    @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
        return delegate.drain(resource, action);
    }
    @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
        return delegate.drain(maxDrain, action);
    }

    @Override public int fillInternal(FluidStack resource, FluidAction action) {
        return delegate instanceof InternalFluidHandler internal
            ? internal.fillInternal(resource, action) : delegate.fill(resource, action);
    }
    @Override public FluidStack drainInternal(FluidStack resource, FluidAction action) {
        return delegate instanceof InternalFluidHandler internal
            ? internal.drainInternal(resource, action) : delegate.drain(resource, action);
    }
    @Override public FluidStack drainInternal(int maxDrain, FluidAction action) {
        return delegate instanceof InternalFluidHandler internal
            ? internal.drainInternal(maxDrain, action) : delegate.drain(maxDrain, action);
    }

    @Override public String name() {
        HbmFluidStorage storage = storage();
        return storage == null ? "pressure-window" : storage.name();
    }
    @Override public int getTier() {
        HbmFluidStorage storage = storage();
        return storage == null ? 0 : storage.getTier();
    }
    @Override public int getPressure() {
        HbmFluidStorage storage = storage();
        return storage == null ? 0 : storage.getPressure();
    }
    @Override public boolean acceptsPressure(int pressure) {
        if (!allowsPressure(pressure)) return false;
        HbmFluidStorage storage = storage();
        // A plain Forge handler only participates at pressure 0, like an unwrapped foreign block.
        return storage == null ? pressure == 0 : storage.acceptsPressure(pressure);
    }
    @Override public int pressureMask() {
        HbmFluidStorage storage = storage();
        return storage == null ? (allowsPressure(0) ? 1 : 0)
            : (storage.pressureMask() & rangeMask());
    }
    @Override public int getTransferSpeed() {
        HbmFluidStorage storage = storage();
        return storage == null ? FluidTier.transferPerTick(0) : storage.getTransferSpeed();
    }
    @Override public FluidPriority getPriority() {
        HbmFluidStorage storage = storage();
        return storage == null ? FluidPriority.NORMAL : storage.getPriority();
    }

    @Override
    public @Nullable IFluidHandler viewAtPressure(int pressure) {
        if (!acceptsPressure(pressure)) return null;
        HbmFluidStorage storage = storage();
        if (storage == null) return this;
        IFluidHandler view = storage.viewAtPressure(pressure);
        return view == null ? null : new PressureRangeFluidView(view, minPressure, maxPressure);
    }
}
