package com.fireflytech.core.api.fluid;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * Internal transfer surface used by the HBM fluid net. It bypasses the external pressure-0 view
 * and side access flags; only core network settlement should call these methods.
 */
public interface InternalFluidHandler {

    int fillInternal(FluidStack resource, IFluidHandler.FluidAction action);

    FluidStack drainInternal(FluidStack resource, IFluidHandler.FluidAction action);

    FluidStack drainInternal(int maxDrain, IFluidHandler.FluidAction action);
}
