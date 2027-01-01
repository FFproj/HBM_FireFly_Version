package com.fireflytech.core.common.network.nodes;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.InternalFluidHandler;
import com.fireflytech.core.api.network.NodeKind;
import com.fireflytech.core.common.config.Config;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Fluid settlement. The primary entry point is the dimension's single untyped topology
 * (分析/536 P0): each connected component is resolved once, the fluids present on its terminals
 * are collected, and every fluid runs through the same pressure-layered allocation. Legacy
 * per-fluid graphs ({@link NodeKind#FLUID}) still use the single-fluid path.
 *
 * <p>IE-style direct routing (2026-10-30): pipes are pure connectivity. A pipe never stores
 * fluid; the component's endpoints are matched directly — receivers pull from providers in the
 * same component and pressure layer. Ends with no room simply leave the fluid in the source (no
 * pipe buffer, no backpressure). Priority decides which receiver group is served first; receivers
 * of the same priority share proportionally to their demand (old HBM behaviour).
 *
 * <p>Direction is declared, not guessed (分析/212): HBM endpoints carry a {@link FluidPortRole}
 * (input ports are never providers, output ports are never receivers). Only {@code UNSPECIFIED}
 * foreign/legacy handlers fall back to capability probing.
 *
 * <p>Pressure stays an HBM dimension: each layer is settled separately, so a tank at pressure p
 * only talks to endpoints at p. The {@code Mode} on each tank remains the direction guarantee;
 * the network only probes {@code drainInternal}/{@code fillInternal}.
 */
@ApiStatus.Internal
public final class FluidNetwork implements SettleStrategy {

    public static final FluidNetwork INSTANCE = new FluidNetwork();

    // --- dev stress-test metrics (off by default; toggled by /hbm stress) ---
    public static boolean metricsEnabled;
    public static long metricCapabilityLookups;
    public static long metricPressureViews;
    public static long metricGraphsSettled;
    public static long metricSettleNanos;

    public static void resetMetrics() {
        metricCapabilityLookups = 0L;
        metricPressureViews = 0L;
        metricGraphsSettled = 0L;
        metricSettleNanos = 0L;
    }

    private final FluidScratch scratch = new FluidScratch();
    /**
     * Capability results shared by every component within one server tick. A topology settle
     * resolves the same terminal once per component; the cache also keeps the legacy per-fluid
     * graphs cheap. Capabilities only change on block/config changes, which re-register the node.
     */
    private final Map<Long, Optional<IFluidHandler>> handlerCache = new HashMap<>();

    private FluidNetwork() {
    }

    /** Clears the per-tick capability cache. Called by {@link FluidNet#settle} before the graphs. */
    public void beginTick() {
        handlerCache.clear();
    }

    @Override
    public void settle(ServerLevel level, NodeGraph graph) {
        if (graph.key().kind() == NodeKind.FLUID_TOPOLOGY) {
            settleTopology(level, graph);
            return;
        }

        Fluid fluid = graph.key().fluid();
        if (fluid == null) return;
        long moved = 0;
        for (List<BlockPos> component : graph.components()) {
            if (!gatherMembers(level, graph, component)) continue;
            // Old HBM pressure model: one physical graph, independent settlement layers.
            for (int pressure = 0; pressure <= 5; pressure++) {
                if ((scratch.pressureMask & (1 << pressure)) == 0) continue;
                scratch.clearPressure();
                if (!collectAtPressure(fluid, pressure)) continue;
                scratch.buildReceiverOrder();
                moved += settleComponent(fluid);
            }
        }
        graph.recordTransfer(moved);
    }

    /**
     * Single-topology settlement: resolve the component once, discover the fluids on its
     * terminals, then settle each fluid through the same per-pressure allocation. An untyped pipe
     * therefore carries any fluid without being registered once per fluid.
     */
    private void settleTopology(ServerLevel level, NodeGraph graph) {
        long moved = 0;
        for (List<BlockPos> component : graph.components()) {
            if (!gatherMembers(level, graph, component)) continue;
            collectComponentFluids();
            for (int f = 0; f < scratch.fluidCount; f++) {
                Fluid fluid = scratch.fluids[f];
                for (int pressure = 0; pressure <= 5; pressure++) {
                    if ((scratch.pressureMask & (1 << pressure)) == 0) continue;
                    scratch.clearPressure();
                    if (!collectAtPressure(fluid, pressure)) continue;
                    scratch.buildReceiverOrder();
                    moved += settleComponent(fluid);
                }
            }
        }
        graph.recordTransfer(moved);
    }

    /**
     * Collect the canonical fluids currently held by the component's terminals. Empty tanks
     * contribute nothing: a fluid can only move when a source actually holds it, and the source
     * is part of the same component. The set is rebuilt every tick, so a tank changing type (or
     * filling for the first time) is picked up without re-registering any node.
     */
    private void collectComponentFluids() {
        for (int i = 0; i < scratch.rawCount; i++) {
            IFluidHandler handler = scratch.rawHandlers[i];
            for (int tank = 0; tank < handler.getTanks(); tank++) {
                FluidStack stack = handler.getFluidInTank(tank);
                if (stack.isEmpty()) continue;
                Fluid fluid = FluidIds.canonical(stack.getFluid());
                if (scratch.seenFluids.add(fluid)) scratch.addFluid(fluid);
            }
        }
    }

    // ------------------------------------------------------------------ member gathering

    /**
     * Resolve every terminal of the component once and record which pressure layers it exposes.
     * Conduits are connectivity only and are skipped.
     */
    private boolean gatherMembers(ServerLevel level, NodeGraph graph, List<BlockPos> positions) {
        scratch.clearRaw();
        for (BlockPos pos : positions) {
            Node node = graph.nodes().get(pos);
            if (node == null || node.conduit()) continue;
            IFluidHandler raw = handlerFor(level, pos, node.side());
            if (raw == null) continue;
            scratch.addRaw(raw, node.owner(), pos, roleOf(level, pos, node));
            scratch.pressureMask |= raw instanceof HbmFluidStorage storage
                ? storage.pressureMask()
                : 1;
        }
        return scratch.rawCount > 0;
    }

    @Nullable
    private IFluidHandler handlerFor(ServerLevel level, BlockPos pos, @Nullable Direction side) {
        // Side is part of the key: the same foreign block can be registered from pipes on different
        // faces, and some mods expose their handler only on one face.
        long key = pos.asLong() * 7L + (side == null ? 0L : side.ordinal() + 1L);
        Optional<IFluidHandler> cached = handlerCache.get(key);
        if (cached == null) {
            if (metricsEnabled) metricCapabilityLookups++;
            cached = Optional.ofNullable(
                CapabilityLookup.find(level, pos, ForgeCapabilities.FLUID_HANDLER, side));
            handlerCache.put(key, cached);
        }
        return cached.orElse(null);
    }

    /**
     * Declared role for a terminal. Node roles are authoritative for pumps/other explicit
     * endpoints; machine parts resolve it dynamically through {@link FluidPortRoleProvider}, so
     * changing a face's input/output mode needs no node re-registration.
     */
    private static FluidPortRole roleOf(ServerLevel level, BlockPos pos, Node node) {
        if (node.role() != FluidPortRole.UNSPECIFIED) return node.role();
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof FluidPortRoleProvider provider) {
            FluidPortRole role = provider.fluidPortRole(node.side());
            return role == null ? FluidPortRole.UNSPECIFIED : role;
        }
        return FluidPortRole.UNSPECIFIED;
    }

    /** Collect providers/receivers (with per-tick quotas) for one pressure layer. */
    private boolean collectAtPressure(Fluid fluid, int pressure) {
        for (int i = 0; i < scratch.rawCount; i++) {
            IFluidHandler raw = scratch.rawHandlers[i];
            if (metricsEnabled) metricPressureViews++;
            // HBM tanks carry pressure; foreign Forge handlers are treated as pressure 0.
            IFluidHandler handler = raw instanceof HbmFluidStorage storage
                ? storage.viewAtPressure(pressure)
                : (pressure == 0 ? raw : null);
            if (handler == null) continue;
            BlockPos owner = scratch.rawOwners[i];
            BlockPos pos = scratch.rawPositions[i];
            int speed = transferSpeed(handler);
            FluidPortRole role = scratch.rawRoles[i];
            boolean probeBoth = role == FluidPortRole.UNSPECIFIED;

            if (probeBoth || role.allowsDrain()) {
                int available = availableFor(handler, fluid);
                if (available > 0 && scratch.seenProviders.add(pos)) {
                    scratch.addProvider(handler, Math.min(available, speed), pos, owner,
                        priority(handler));
                }
            }

            if (probeBoth || role.allowsFill()) {
                int space = spaceFor(handler, fluid);
                if (space > 0 && scratch.seenReceivers.add(pos) && accepts(handler, fluid)) {
                    int demand = Math.min(space, speed);
                    if (demand > 0) {
                        scratch.addReceiver(handler, demand, pos, owner, priority(handler));
                    }
                }
            }
        }
        return scratch.providerCount > 0 || scratch.receiverCount > 0;
    }

    // -------------------------------------------------------------------- settlement

    /**
     * Receiver-driven allocation. Highest priority group first; inside a group the budget is split
     * proportionally to demand, then the deterministic remainder is topped up in order.
     */
    private int settleComponent(Fluid fluid) {
        int moved = 0;
        int index = 0;
        while (index < scratch.receiverCount) {
            int priority = scratch.receiverPriorities[scratch.receiverOrder[index]];
            int end = index;
            int totalDemand = 0;
            while (end < scratch.receiverCount
                && scratch.receiverPriorities[scratch.receiverOrder[end]] == priority) {
                int r = scratch.receiverOrder[end];
                if (scratch.receiverDemand[r] > 0 && !isSelfLoop(r)) {
                    totalDemand += scratch.receiverDemand[r];
                }
                end++;
            }
            if (totalDemand > 0) {
                int totalAvailable = 0;
                for (int p = 0; p < scratch.providerCount; p++) {
                    totalAvailable += scratch.providerAvail[p];
                }
                int budget = Math.min(totalDemand, totalAvailable);
                if (budget > 0) {
                    int used = 0;
                    for (int i = index; i < end; i++) {
                        int r = scratch.receiverOrder[i];
                        if (scratch.receiverDemand[r] <= 0 || isSelfLoop(r)) continue;
                        int share = (int) ((long) budget * scratch.receiverDemand[r] / totalDemand);
                        if (share <= 0) continue;
                        used += pullInto(r, share, fluid);
                    }
                    int remainder = budget - used;
                    for (int i = index; i < end && remainder > 0; i++) {
                        int r = scratch.receiverOrder[i];
                        if (scratch.receiverDemand[r] <= 0 || isSelfLoop(r)) continue;
                        int got = pullInto(r, Math.min(remainder, scratch.receiverDemand[r]),
                            fluid);
                        remainder -= got;
                        used += got;
                    }
                    moved += used;
                }
            }
            index = end;
        }
        return moved;
    }

    /** Pull up to {@code amount} into one receiver from the component's providers. */
    private int pullInto(int receiver, int amount, Fluid fluid) {
        int moved = 0;
        for (int p = 0; p < scratch.providerCount && amount > 0; p++) {
            if (scratch.providerAvail[p] <= 0) continue;
            if (isSelfLoop(receiver, p)) continue;
            int want = Math.min(amount, scratch.providerAvail[p]);
            int got = transfer(scratch.providers[p], scratch.receivers[receiver], fluid, want);
            if (got > 0) {
                scratch.providerAvail[p] -= got;
                scratch.receiverDemand[receiver] -= got;
                amount -= got;
                moved += got;
            }
        }
        return moved;
    }

    /**
     * IE's {@code ccFrom} rule in an owner-based terminal model: a machine must not feed a
     * <em>different</em> port group of itself (input port + output port on one network). A single
     * handler instance is one BOTH buffer (storage tank/barrel), which may still rebalance.
     */
    private boolean isSelfLoop(int receiver) {
        for (int p = 0; p < scratch.providerCount; p++) {
            if (isSelfLoop(receiver, p)) return true;
        }
        return false;
    }

    private boolean isSelfLoop(int receiver, int provider) {
        // Same machine, different port endpoints: never feed one's own input from its output.
        // The same endpoint (one BOTH buffer) is allowed; transfer(from == to) is a no-op.
        return scratch.providerOwners[provider].equals(scratch.receiverOwners[receiver])
            && !scratch.providerPositions[provider].equals(scratch.receiverPositions[receiver]);
    }

    // ------------------------------------------------------------------------ helpers

    private static int transfer(IFluidHandler from, IFluidHandler to, Fluid fluid, int amount) {
        if (amount <= 0 || from == to) return 0;
        FluidStack drained = drainForNet(from, new FluidStack(fluid, amount));
        if (drained.isEmpty()) return 0;
        // A foreign handler may report a flowing variant; fill with the canonical source fluid.
        Fluid drainedFluid = FluidIds.canonical(drained.getFluid());
        FluidStack offer = drainedFluid == drained.getFluid()
            ? drained
            : new FluidStack(drainedFluid, drained.getAmount());
        int filled = fillForNet(to, offer);
        if (filled < drained.getAmount()) {
            // Put the refused remainder back (original type) so no fluid is destroyed.
            fillForNet(from, new FluidStack(drained.getFluid(), drained.getAmount() - filled));
        }
        return filled;
    }

    /** HBM tanks bypass their external pressure-0 view; foreign handlers use Forge semantics. */
    private static FluidStack drainForNet(IFluidHandler handler, FluidStack request) {
        return handler instanceof InternalFluidHandler internal
            ? internal.drainInternal(request, IFluidHandler.FluidAction.EXECUTE)
            : handler.drain(request, IFluidHandler.FluidAction.EXECUTE);
    }

    private static int fillForNet(IFluidHandler handler, FluidStack offer) {
        return handler instanceof InternalFluidHandler internal
            ? internal.fillInternal(offer, IFluidHandler.FluidAction.EXECUTE)
            : handler.fill(offer, IFluidHandler.FluidAction.EXECUTE);
    }

    private static int spaceFor(IFluidHandler handler, Fluid fluid) {
        int space = 0;
        for (int i = 0; i < handler.getTanks(); i++) {
            FluidStack stack = handler.getFluidInTank(i);
            if (!stack.isEmpty() && !FluidIds.isSame(stack.getFluid(), fluid)) continue;
            space += Math.max(0, handler.getTankCapacity(i) - stack.getAmount());
        }
        return space;
    }

    /** HBM/internal handlers answer the drain probe without the external pressure-0 gate. */
    private static int availableFor(IFluidHandler handler, Fluid fluid) {
        int speed = transferSpeed(handler);
        if (handler instanceof InternalFluidHandler internal) {
            FluidStack probe = internal.drainInternal(new FluidStack(fluid, speed),
                IFluidHandler.FluidAction.SIMULATE);
            if (probe.isEmpty() || !FluidIds.isSame(probe.getFluid(), fluid)) return 0;
            return Math.min(probe.getAmount(), speed);
        }
        FluidStack probe = handler.drain(new FluidStack(fluid, speed), IFluidHandler.FluidAction.SIMULATE);
        if (probe.isEmpty() || !FluidIds.isSame(probe.getFluid(), fluid)) return 0;
        return Math.min(probe.getAmount(), speed);
    }

    /** A bounded one-mB probe for foreign handlers; internal handlers use the internal path. */
    private static boolean accepts(IFluidHandler handler, Fluid fluid) {
        if (handler instanceof InternalFluidHandler internal) {
            return internal.fillInternal(new FluidStack(fluid, 1),
                IFluidHandler.FluidAction.SIMULATE) > 0;
        }
        return handler.fill(new FluidStack(fluid, 1), IFluidHandler.FluidAction.SIMULATE) > 0;
    }

    private static int transferSpeed(IFluidHandler handler) {
        if (handler instanceof HbmFluidStorage storage) return storage.getTransferSpeed();
        int configured = Config.networkFluidDefaultSpeed;
        return configured > 0 ? configured : 1_000;
    }

    private static FluidPriority priority(IFluidHandler handler) {
        return handler instanceof HbmFluidStorage storage ? storage.getPriority() : FluidPriority.NORMAL;
    }
}
