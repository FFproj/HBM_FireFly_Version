package com.fireflytech.core.api.fluid;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Endpoint filter wrapper: exposes another handler but refuses fills that do not pass the
 * {@link FluidFilter}. Draining is always passed through, and the internal (pressure-0-bypassing)
 * path is preserved so the fluid net keeps settling at the tank's real pressure layer.
 *
 * <p>The filter is read through a supplier so changing it on the block entity takes effect without
 * rebuilding the capability.
 */
public final class FilteredFluidHandler implements HbmFluidStorage, InternalFluidHandler {

    private final IFluidHandler delegate;
    private final Supplier<FluidFilter> filter;

    public FilteredFluidHandler(IFluidHandler delegate, Supplier<FluidFilter> filter) {
        this.delegate = delegate;
        this.filter = filter;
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
        return delegate.isFluidValid(tank, stack) && filter.get().test(stack.getFluid());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return filter.get().test(resource.getFluid()) ? delegate.fill(resource, action) : 0;
    }

    @Override
    public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
        return delegate.drain(resource, action);
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
        return delegate.drain(maxDrain, action);
    }

    @Override
    public int fillInternal(FluidStack resource, FluidAction action) {
        if (!filter.get().test(resource.getFluid())) return 0;
        if (delegate instanceof InternalFluidHandler internal) {
            return internal.fillInternal(resource, action);
        }
        return delegate.fill(resource, action);
    }

    @Override
    public FluidStack drainInternal(FluidStack resource, FluidAction action) {
        if (delegate instanceof InternalFluidHandler internal) {
            return internal.drainInternal(resource, action);
        }
        return delegate.drain(resource, action);
    }

    @Override
    public FluidStack drainInternal(int maxDrain, FluidAction action) {
        if (delegate instanceof InternalFluidHandler internal) {
            return internal.drainInternal(maxDrain, action);
        }
        return delegate.drain(maxDrain, action);
    }

    // --- pressure-aware storage passthrough (the filter must not collapse a tank to pressure 0)

    private HbmFluidStorage storage() {
        return delegate instanceof HbmFluidStorage storage ? storage : null;
    }

    @Override
    public String name() {
        HbmFluidStorage storage = storage();
        return storage == null ? "filtered" : storage.name();
    }

    @Override
    public int getTier() {
        HbmFluidStorage storage = storage();
        return storage == null ? 0 : storage.getTier();
    }

    @Override
    public int getPressure() {
        HbmFluidStorage storage = storage();
        return storage == null ? 0 : storage.getPressure();
    }

    @Override
    public boolean acceptsPressure(int pressure) {
        HbmFluidStorage storage = storage();
        return storage == null ? pressure == 0 : storage.acceptsPressure(pressure);
    }

    @Override
    public int pressureMask() {
        HbmFluidStorage storage = storage();
        return storage == null ? 1 : storage.pressureMask();
    }

    @Override
    public int getTransferSpeed() {
        HbmFluidStorage storage = storage();
        return storage == null ? FluidTier.transferPerTick(0) : storage.getTransferSpeed();
    }

    @Override
    public FluidPriority getPriority() {
        HbmFluidStorage storage = storage();
        return storage == null ? FluidPriority.NORMAL : storage.getPriority();
    }

    @Override
    public IFluidHandler viewAtPressure(int pressure) {
        HbmFluidStorage storage = storage();
        if (storage == null) return pressure == 0 ? this : null;
        IFluidHandler view = storage.viewAtPressure(pressure);
        return view == null ? null : new FilteredFluidHandler(view, filter);
    }
}
