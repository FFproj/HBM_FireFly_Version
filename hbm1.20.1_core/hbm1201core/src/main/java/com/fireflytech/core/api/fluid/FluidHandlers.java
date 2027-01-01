package com.fireflytech.core.api.fluid;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Role-safe composite fluid handlers (分析/209 P1).
 *
 * <p>Old HBM put direction on the tank list: {@code getReceivingTanks()} could only be filled and
 * {@code getSendingTanks()} only drained. These helpers express the same thing structurally, so the
 * network and the port config can ask <em>which operations a handler structurally supports</em>
 * instead of probing it with a made-up fluid.
 *
 * <ul>
 *   <li>{@link #of(List)} — one handler over a tank list; fill/drain follow each tank's
 *       {@link HbmFluidTank.Mode};</li>
 *   <li>{@link #both(IFluidHandler, IFluidHandler)} — fill goes to one handler, drain to another
 *       (the usual "input tanks / output tanks" composite);</li>
 *   <li>{@link #canFill}/{@link #canDrain} — structural answer for the handlers above, probe
 *       fallback for foreign ones.</li>
 * </ul>
 *
 * <p>The settlement itself only ever calls {@code fillInternal}/{@code drainInternal} probes; this
 * class does not add a second direction authority.
 */
public final class FluidHandlers {

    private FluidHandlers() {
    }

    /** Composite over {@code tanks}; fill and drain follow each tank's mode. Never null. */
    public static IFluidHandler of(List<HbmFluidTank> tanks) {
        return new TankList(tanks == null ? List.of() : List.copyOf(tanks));
    }

    /** Fill side and drain side are different sets of tanks. Either side may be null. */
    public static IFluidHandler both(@Nullable IFluidHandler fillSide,
                                     @Nullable IFluidHandler drainSide) {
        return new Both(fillSide, drainSide);
    }

    /** True when {@code handler} structurally accepts fill (not just "currently has space"). */
    public static boolean canFill(@Nullable IFluidHandler handler) {
        if (handler == null) return false;
        if (handler instanceof HbmFluidTank tank) return tank.getMode() != HbmFluidTank.Mode.OUTPUT;
        if (handler instanceof FluidSideView view) return view.allowsFill();
        if (handler instanceof TankList list) return list.canFill();
        if (handler instanceof Both both) return canFill(both.fillSide);
        return probeFill(handler);
    }

    /** True when {@code handler} structurally accepts drain (not just "currently non-empty"). */
    public static boolean canDrain(@Nullable IFluidHandler handler) {
        if (handler == null) return false;
        if (handler instanceof HbmFluidTank tank) return tank.getMode() != HbmFluidTank.Mode.INPUT;
        if (handler instanceof FluidSideView view) return view.allowsDrain();
        if (handler instanceof TankList list) return list.canDrain();
        if (handler instanceof Both both) return canDrain(both.drainSide);
        return probeDrain(handler);
    }

    /**
     * Derive the network role from a handler. Structural for the handlers above; a probe fallback
     * for foreign/custom composites. A handler that neither fills nor drains (e.g. an empty
     * output-only composite) is {@link FluidPortRole#UNSPECIFIED}, which keeps the legacy probe.
     */
    public static FluidPortRole roleOf(@Nullable IFluidHandler handler) {
        if (handler == null) return FluidPortRole.UNSPECIFIED;
        // A custom composite may serve different roles per fluid (a condenser fills spent steam
        // and drains water through one handler). Probing it once cannot describe both, so unknown
        // composites stay UNSPECIFIED and the network probes per fluid graph instead.
        if (!isRoleKnown(handler)) return FluidPortRole.UNSPECIFIED;
        boolean fill = canFill(handler);
        boolean drain = canDrain(handler);
        if (fill && drain) return FluidPortRole.BOTH;
        if (fill) return FluidPortRole.INPUT;
        if (drain) return FluidPortRole.OUTPUT;
        return FluidPortRole.UNSPECIFIED;
    }

    /**
     * True when the handler carries an explicit fill/drain role. Unknown (foreign/custom)
     * composites return false, so callers should keep their legacy default instead of guessing.
     */
    public static boolean isRoleKnown(@Nullable IFluidHandler handler) {
        return handler instanceof HbmFluidTank || handler instanceof FluidSideView
            || handler instanceof TankList || handler instanceof Both;
    }

    // --- probe fallback ------------------------------------------------------------------------

    private static boolean probeFill(IFluidHandler handler) {
        int tanks = handler.getTanks();
        for (int i = 0; i < tanks; i++) {
            FluidStack stack = handler.getFluidInTank(i);
            Fluid probe = stack.isEmpty() ? Fluids.WATER : stack.getFluid();
            if (handler.fill(new FluidStack(probe, 1), IFluidHandler.FluidAction.SIMULATE) > 0) {
                return true;
            }
        }
        return false;
    }

    private static boolean probeDrain(IFluidHandler handler) {
        int tanks = handler.getTanks();
        for (int i = 0; i < tanks; i++) {
            if (handler.getFluidInTank(i).getAmount() <= 0) continue;
            FluidStack drained = handler.drain(1, IFluidHandler.FluidAction.SIMULATE);
            if (!drained.isEmpty()) return true;
        }
        return false;
    }

    // --- tank list -----------------------------------------------------------------------------

    private static final class TankList implements HbmFluidStorage, InternalFluidHandler {

        private final List<HbmFluidTank> tanks;

        private TankList(List<HbmFluidTank> tanks) {
            this.tanks = tanks;
        }

        boolean canFill() {
            for (HbmFluidTank tank : tanks) {
                if (tank.getMode() != HbmFluidTank.Mode.OUTPUT) return true;
            }
            return false;
        }

        boolean canDrain() {
            for (HbmFluidTank tank : tanks) {
                if (tank.getMode() != HbmFluidTank.Mode.INPUT) return true;
            }
            return false;
        }

        @Override public int getTanks() { return tanks.size(); }

        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tanks.get(tank).getFluidStack();
        }

        @Override public int getTankCapacity(int tank) { return tanks.get(tank).getCapacity(); }

        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            HbmFluidTank handle = tanks.get(tank);
            return handle.getMode() != HbmFluidTank.Mode.OUTPUT && handle.isFluidValid(0, stack);
        }

        @Override public int fill(FluidStack resource, FluidAction action) {
            return fillInternal(resource, action);
        }

        @Override public int fillInternal(FluidStack resource, FluidAction action) {
            if (resource == null || resource.isEmpty()) return 0;
            int remaining = resource.getAmount();
            int filled = 0;
            for (HbmFluidTank tank : tanks) {
                if (remaining <= 0) break;
                int got = tank.fillInternal(new FluidStack(resource.getFluid(), remaining), action);
                filled += got;
                remaining -= got;
            }
            return filled;
        }

        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return drainInternal(resource, action);
        }

        @Override public @NotNull FluidStack drainInternal(FluidStack resource, FluidAction action) {
            if (resource == null || resource.isEmpty()) return FluidStack.EMPTY;
            int remaining = resource.getAmount();
            int drained = 0;
            for (HbmFluidTank tank : tanks) {
                if (remaining <= 0) break;
                FluidStack got = tank.drainInternal(
                    new FluidStack(resource.getFluid(), remaining), action);
                if (got.isEmpty()) continue;
                drained += got.getAmount();
                remaining -= got.getAmount();
            }
            return drained <= 0 ? FluidStack.EMPTY
                : new FluidStack(resource.getFluid(), drained);
        }

        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return drainInternal(maxDrain, action);
        }

        @Override public @NotNull FluidStack drainInternal(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) return FluidStack.EMPTY;
            for (HbmFluidTank tank : tanks) {
                FluidStack got = tank.drainInternal(maxDrain, action);
                if (!got.isEmpty()) return got;
            }
            return FluidStack.EMPTY;
        }

        @Override public int getTier() {
            int tier = 0;
            for (HbmFluidTank tank : tanks) tier = Math.max(tier, tank.getTier());
            return tier;
        }

        @Override public int getPressure() {
            if (tanks.isEmpty()) return 0;
            int pressure = tanks.get(0).getPressure();
            for (HbmFluidTank tank : tanks) {
                if (tank.getPressure() != pressure) return 0;
            }
            return pressure;
        }

        @Override public int pressureMask() {
            int mask = 0;
            for (HbmFluidTank tank : tanks) mask |= 1 << Math.max(0, Math.min(5, tank.getPressure()));
            return mask == 0 ? 1 : mask;
        }

        @Override public boolean acceptsPressure(int pressure) {
            for (HbmFluidTank tank : tanks) {
                if (tank.acceptsPressure(pressure)) return true;
            }
            return false;
        }

        @Override public @Nullable IFluidHandler viewAtPressure(int pressure) {
            List<HbmFluidTank> filtered = new ArrayList<>(tanks.size());
            for (HbmFluidTank tank : tanks) {
                if (tank.acceptsPressure(pressure)) filtered.add(tank);
            }
            if (filtered.isEmpty()) return null;
            if (filtered.size() == tanks.size()) return this;
            return new TankList(List.copyOf(filtered));
        }

        @Override public FluidPriority getPriority() {
            FluidPriority priority = FluidPriority.LOWEST;
            for (HbmFluidTank tank : tanks) {
                if (tank.getPriority().ordinal() > priority.ordinal()) priority = tank.getPriority();
            }
            return priority;
        }

        @Override public int getTransferSpeed() {
            return FluidTier.transferPerTick(getTier());
        }

        @Override public String name() { return "fluid_tanks"; }
    }

    // --- fill/drain composite ------------------------------------------------------------------

    private static final class Both implements HbmFluidStorage, InternalFluidHandler {

        private final @Nullable IFluidHandler fillSide;
        private final @Nullable IFluidHandler drainSide;

        private Both(@Nullable IFluidHandler fillSide, @Nullable IFluidHandler drainSide) {
            this.fillSide = fillSide;
            this.drainSide = drainSide;
        }

        private int fillTanks() { return fillSide == null ? 0 : fillSide.getTanks(); }

        private int totalTanks() {
            if (fillSide != null && fillSide == drainSide) return fillSide.getTanks();
            return fillTanks() + (drainSide == null ? 0 : drainSide.getTanks());
        }

        @Override public int getTanks() { return totalTanks(); }

        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            int fillTanks = fillTanks();
            if (tank < fillTanks) return fillSide.getFluidInTank(tank);
            if (drainSide != null && fillSide != drainSide) return drainSide.getFluidInTank(tank - fillTanks);
            return FluidStack.EMPTY;
        }

        @Override public int getTankCapacity(int tank) {
            int fillTanks = fillTanks();
            if (tank < fillTanks) return fillSide.getTankCapacity(tank);
            if (drainSide != null && fillSide != drainSide) return drainSide.getTankCapacity(tank - fillTanks);
            return 0;
        }

        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return fillSide != null && tank < fillTanks() && fillSide.isFluidValid(tank, stack);
        }

        @Override public int fill(FluidStack resource, FluidAction action) {
            return fillInternal(resource, action);
        }

        @Override public int fillInternal(FluidStack resource, FluidAction action) {
            if (fillSide == null) return 0;
            return fillSide instanceof InternalFluidHandler internal
                ? internal.fillInternal(resource, action)
                : fillSide.fill(resource, action);
        }

        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return drainInternal(resource, action);
        }

        @Override public @NotNull FluidStack drainInternal(FluidStack resource, FluidAction action) {
            if (drainSide == null) return FluidStack.EMPTY;
            return drainSide instanceof InternalFluidHandler internal
                ? internal.drainInternal(resource, action)
                : drainSide.drain(resource, action);
        }

        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return drainInternal(maxDrain, action);
        }

        @Override public @NotNull FluidStack drainInternal(int maxDrain, FluidAction action) {
            if (drainSide == null) return FluidStack.EMPTY;
            return drainSide instanceof InternalFluidHandler internal
                ? internal.drainInternal(maxDrain, action)
                : drainSide.drain(maxDrain, action);
        }

        @Override public int getTier() {
            return Math.max(tierOf(fillSide), tierOf(drainSide));
        }

        private static int tierOf(@Nullable IFluidHandler handler) {
            return handler instanceof HbmFluidStorage storage ? storage.getTier() : 0;
        }

        @Override public int getPressure() { return 0; }

        @Override public int pressureMask() {
            return maskOf(fillSide) | maskOf(drainSide);
        }

        private static int maskOf(@Nullable IFluidHandler handler) {
            return handler instanceof HbmFluidStorage storage ? storage.pressureMask() : 1;
        }

        @Override public @Nullable IFluidHandler viewAtPressure(int pressure) {
            IFluidHandler fill = viewOf(fillSide, pressure);
            IFluidHandler drain = viewOf(drainSide, pressure);
            if (fill == null && drain == null) return null;
            if (fill == fillSide && drain == drainSide) return this;
            return new Both(fill, drain);
        }

        private static @Nullable IFluidHandler viewOf(@Nullable IFluidHandler handler, int pressure) {
            if (handler == null) return null;
            return handler instanceof HbmFluidStorage storage ? storage.viewAtPressure(pressure) : handler;
        }

        @Override public FluidPriority getPriority() {
            if (fillSide instanceof HbmFluidStorage storage) return storage.getPriority();
            if (drainSide instanceof HbmFluidStorage storage) return storage.getPriority();
            return FluidPriority.NORMAL;
        }

        @Override public int getTransferSpeed() {
            int fill = fillSide instanceof HbmFluidStorage storage ? storage.getTransferSpeed() : 0;
            int drain = drainSide instanceof HbmFluidStorage storage ? storage.getTransferSpeed() : 0;
            return Math.max(fill, drain);
        }

        @Override public String name() { return "fluid_both"; }
    }
}
