package com.fireflytech.core.api.fluid;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * Stable fluid abstraction for HBM content modules, mirroring {@code HbmEnergyStorage}
 * for native FE. Backed by the native Forge fluid handler ({@link IFluidHandler}) — no
 * custom fluid units, full interop with the Forge fluid ecosystem (tanks, pipes, other mods).
 */
public interface HbmFluidStorage extends IFluidHandler {

    /** Human-readable name of this storage (used by tooltips/GUI). */
    default String name() {
        return "fluid";
    }

    /** Transport tier 0..5 (throughput; separate from the old pressure dimension). */
    default int getTier() {
        return 0;
    }

    /** Old HBM pressure dimension 0..5. Defaults to 0 for every legacy/foreign storage. */
    default int getPressure() {
        return 0;
    }

    /** True when this storage participates in the given pressure layer. */
    default boolean acceptsPressure(int pressure) {
        return getPressure() == pressure;
    }

    /**
     * Bit mask of the pressure layers this storage can expose ({@code 1 << p}). Used by the fluid
     * net to skip the five empty pressure passes for the common pressure-0 network. Composite
     * tanks whose two sides sit at different pressures must override this.
     */
    default int pressureMask() {
        int pressure = Math.max(0, Math.min(5, getPressure()));
        return 1 << pressure;
    }

    /**
     * View used by the fluid net for one pressure layer. Single tanks return themselves when the
     * pressure matches; multi-tank machines filter to the tanks at that pressure. {@code null}
     * means "this storage has nothing at this pressure".
     */
    @org.jetbrains.annotations.Nullable
    default IFluidHandler viewAtPressure(int pressure) {
        return acceptsPressure(pressure) ? this : null;
    }

    /** Maximum mB this storage may move per fluid-net settlement. */
    default int getTransferSpeed() {
        return FluidTier.transferPerTick(getTier());
    }

    /** Receiver priority (5 levels). Foreign handlers without this interface are NORMAL. */
    default FluidPriority getPriority() {
        return FluidPriority.NORMAL;
    }

    /** Move up to {@code amount} mB from {@code from} into this storage. Returns the amount actually transferred. */
    default int fillFrom(IFluidHandler from, int amount, FluidAction action) {
        if (from == null) return 0;
        FluidStack drained = from.drain(amount, FluidAction.SIMULATE);
        if (drained.isEmpty()) return 0;
        int filled = fill(drained, action);
        if (action.execute() && filled > 0) {
            from.drain(filled, FluidAction.EXECUTE);
        }
        return filled;
    }

    /** Move up to {@code amount} mB from this storage into {@code to}. Returns the amount actually transferred. */
    default int drainTo(IFluidHandler to, int amount, FluidAction action) {
        if (to == null) return 0;
        FluidStack drained = drain(amount, FluidAction.SIMULATE);
        if (drained.isEmpty()) return 0;
        int filled = to.fill(drained, action);
        if (action.execute() && filled > 0) {
            drain(filled, FluidAction.EXECUTE);
        }
        return filled;
    }
}
