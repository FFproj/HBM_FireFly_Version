package com.fireflytech.core.common.network.nodes;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import com.fireflytech.core.api.energy.EnergyPriority;
import com.fireflytech.core.api.energy.HbmEnergyStorage;

import java.util.List;

/**
 * Energy settlement. Moved from {@code api/energy/EnergyNet} in S2; the math is unchanged:
 * 64-bit, five priority levels, weighted sharing, deterministic rounding remainders.
 *
 * <p>Nodes are deduplicated by {@link Node#owner()} (ports of one machine point at the master);
 * conduits are skipped. All temporary buffers live in {@link EnergyScratch}, so settlement does
 * not allocate collections or boxed integers per tick.
 */
@ApiStatus.Internal
public final class EnergyNetwork implements SettleStrategy {

    public static final EnergyNetwork INSTANCE = new EnergyNetwork();

    private final EnergyScratch scratch = new EnergyScratch();

    private EnergyNetwork() {
    }

    @Override
    public void settle(ServerLevel level, NodeGraph graph) {
        for (List<BlockPos> component : graph.components()) {
            scratch.clear();
            if (!collectMembers(level, graph, component)) continue;
            if (!groupByPriority()) continue;
            long used = fillReceivers();
            if (used > 0) {
                deductProviders(used);
                graph.recordTransfer(used);
            }
        }
    }

    /** Collect providers/receivers into the scratch, deduplicated by node owner. */
    private boolean collectMembers(ServerLevel level, NodeGraph graph, List<BlockPos> positions) {
        for (BlockPos pos : positions) {
            Node node = graph.nodes().get(pos);
            if (node == null) continue;
            if (node.conduit()) {
                // Cables carry a per-tick cap; the component is limited by its weakest cable.
                if (node.throughput() > 0) {
                    scratch.conduitLimit = Math.min(scratch.conduitLimit, node.throughput());
                }
                continue;
            }

            IEnergyStorage storage = CapabilityLookup.find(level, pos, ForgeCapabilities.ENERGY, node.side());
            if (storage == null) continue;

            if (storage.canExtract() && stored(storage) > 0 && scratch.seenProviders.add(node.owner())) {
                long available = Math.min(stored(storage), providerSpeed(storage));
                scratch.addProvider(storage, Math.max(0, available));
                scratch.totalAvailable += Math.max(0, available);
            }
            if (storage.canReceive() && capacity(storage) - stored(storage) > 0
                && scratch.seenReceivers.add(node.owner())) {
                long space = capacity(storage) - stored(storage);
                long demand = Math.min(space, receiverSpeed(storage));
                if (demand > 0) scratch.addReceiver(storage, demand);
            }
        }
        return scratch.providerCount > 0 && scratch.receiverCount > 0;
    }

    /** Bucket receivers by priority, skipping the degenerate lone bidirectional storage. */
    private boolean groupByPriority() {
        IEnergyStorage loneProvider = scratch.providerCount == 1 ? scratch.providers[0] : null;
        for (int i = 0; i < scratch.receiverCount; i++) {
            IEnergyStorage receiver = scratch.receivers[i];
            if (receiver == loneProvider) continue;
            long demand = scratch.receiverDemand[i];
            if (demand <= 0) continue;
            int priority = priority(receiver).ordinal();
            scratch.addToPriority(priority, i);
            scratch.demandByPriority[priority] += demand;
            scratch.totalDemand += demand;
        }
        return scratch.totalDemand > 0;
    }

    /** Fill receivers highest priority first, then hand out deterministic rounding remainders. */
    private long fillReceivers() {
        long available = Math.min(scratch.totalAvailable, scratch.conduitLimit);
        long toTransfer = Math.min(available, scratch.totalDemand);
        long used = 0;
        for (int p = scratch.priorityLevels - 1; p >= 0 && toTransfer > 0; p--) {
            long priorityDemand = scratch.demandByPriority[p];
            if (priorityDemand <= 0) continue;

            int count = scratch.priorityCount[p];
            int[] indices = scratch.byPriority[p];
            long budget = Math.min(toTransfer, priorityDemand);
            long priorityUsed = 0;

            for (int k = 0; k < count; k++) {
                int index = indices[k];
                long demand = scratch.receiverDemand[index];
                long share = (long) ((double) budget * demand / priorityDemand);
                if (share <= 0) continue;
                priorityUsed += receive(scratch.receivers[index], share, false);
            }
            long remainder = budget - priorityUsed;
            for (int k = 0; k < count && remainder > 0; k++) {
                int index = indices[k];
                long got = receive(scratch.receivers[index], remainder, false);
                priorityUsed += got;
                remainder -= got;
            }
            used += priorityUsed;
            toTransfer -= priorityUsed;
        }
        return used;
    }

    /** Deduct providers proportionally to availability, then cover the rounding remainder. */
    private void deductProviders(long used) {
        long remaining = used;
        long totalAvailable = scratch.totalAvailable;
        for (int i = 0; i < scratch.providerCount && remaining > 0; i++) {
            long available = scratch.providerAvail[i];
            if (available <= 0) continue;
            long share = Math.min(available, (long) ((double) used * available / totalAvailable));
            if (share <= 0) continue;
            remaining -= extract(scratch.providers[i], share, false);
        }
        for (int i = 0; i < scratch.providerCount && remaining > 0; i++) {
            long available = scratch.providerAvail[i];
            if (available <= 0) continue;
            remaining -= extract(scratch.providers[i], Math.min(remaining, available), false);
        }
    }

    // --- storage helpers: 64-bit for HBM storages, int FE for everything else ---

    private static long stored(IEnergyStorage storage) {
        return storage instanceof HbmEnergyStorage hbm ? hbm.getEnergyStoredLong() : storage.getEnergyStored();
    }

    private static long capacity(IEnergyStorage storage) {
        return storage instanceof HbmEnergyStorage hbm ? hbm.getMaxEnergyStoredLong() : storage.getMaxEnergyStored();
    }

    private static long providerSpeed(IEnergyStorage storage) {
        return storage instanceof HbmEnergyStorage hbm ? hbm.getProviderSpeedLong() : storage.getMaxEnergyStored();
    }

    private static long receiverSpeed(IEnergyStorage storage) {
        return storage instanceof HbmEnergyStorage hbm ? hbm.getReceiverSpeedLong() : storage.getMaxEnergyStored();
    }

    private static EnergyPriority priority(IEnergyStorage storage) {
        return storage instanceof HbmEnergyStorage hbm ? hbm.getPriority() : EnergyPriority.NORMAL;
    }

    private static long receive(IEnergyStorage storage, long amount, boolean simulate) {
        if (amount <= 0) return 0;
        return storage instanceof HbmEnergyStorage hbm
            ? hbm.receiveEnergyLong(amount, simulate)
            : storage.receiveEnergy((int) Math.min(amount, Integer.MAX_VALUE), simulate);
    }

    private static long extract(IEnergyStorage storage, long amount, boolean simulate) {
        if (amount <= 0) return 0;
        return storage instanceof HbmEnergyStorage hbm
            ? hbm.extractEnergyLong(amount, simulate)
            : storage.extractEnergy((int) Math.min(amount, Integer.MAX_VALUE), simulate);
    }
}
