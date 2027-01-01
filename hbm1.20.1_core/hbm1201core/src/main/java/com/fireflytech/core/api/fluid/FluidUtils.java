package com.fireflytech.core.api.fluid;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/** Fluid transfer helpers shared across machines, pipes and tanks. */
public final class FluidUtils {

    private FluidUtils() {}

    /** Move up to {@code amount} mB from {@code from} to {@code to}. Returns transferred mB. */
    public static int transfer(IFluidHandler from, IFluidHandler to, int amount) {
        if (from == null || to == null || amount <= 0) return 0;
        FluidStack drained = from.drain(amount, FluidAction.SIMULATE);
        if (drained.isEmpty()) return 0;
        int filled = to.fill(drained, FluidAction.EXECUTE);
        if (filled > 0) from.drain(filled, FluidAction.EXECUTE);
        return filled;
    }

    /** Fill a tank from an external source. */
    public static int fill(IFluidHandler to, FluidStack stack) {
        return to == null ? 0 : to.fill(stack, FluidAction.EXECUTE);
    }

    /** Drain a tank to an external sink. */
    public static FluidStack drain(IFluidHandler from, int amount) {
        return from == null ? FluidStack.EMPTY : from.drain(amount, FluidAction.EXECUTE);
    }

    /** Fractional fill level of the first tank in [0, 1] for GUI rendering. */
    public static double fillRatio(IFluidHandler handler) {
        if (handler == null || handler.getTanks() == 0) return 0.0;
        int capacity = handler.getTankCapacity(0);
        return capacity <= 0 ? 0.0 : (double) handler.getFluidInTank(0).getAmount() / capacity;
    }
}
