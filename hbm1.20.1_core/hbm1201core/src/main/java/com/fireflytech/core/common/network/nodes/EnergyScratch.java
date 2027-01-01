package com.fireflytech.core.common.network.nodes;

import net.minecraft.core.BlockPos;
import net.minecraftforge.energy.IEnergyStorage;
import com.fireflytech.core.api.energy.EnergyPriority;

import java.util.Arrays;
import java.util.HashSet;

/** Reusable energy settlement buffers (see {@link SettlementScratch}). */
final class EnergyScratch extends SettlementScratch {

    IEnergyStorage[] providers = new IEnergyStorage[16];
    long[] providerAvail = new long[16];
    int providerCount;

    IEnergyStorage[] receivers = new IEnergyStorage[16];
    long[] receiverDemand = new long[16];
    int receiverCount;

    final int priorityLevels = EnergyPriority.values().length;
    final int[][] byPriority = new int[priorityLevels][];
    final int[] priorityCount = new int[priorityLevels];
    final long[] demandByPriority = new long[priorityLevels];

    final HashSet<BlockPos> seenProviders = new HashSet<>();
    final HashSet<BlockPos> seenReceivers = new HashSet<>();

    long totalAvailable;
    long totalDemand;
    /** Component transfer cap (smallest cable tier); Long.MAX_VALUE = uncapped. */
    long conduitLimit = Long.MAX_VALUE;

    EnergyScratch() {
        for (int i = 0; i < priorityLevels; i++) byPriority[i] = new int[8];
    }

    void addProvider(IEnergyStorage storage, long available) {
        if (providerCount == providers.length) {
            int size = providers.length * 2;
            providers = Arrays.copyOf(providers, size);
            providerAvail = Arrays.copyOf(providerAvail, size);
        }
        providers[providerCount] = storage;
        providerAvail[providerCount] = available;
        providerCount++;
    }

    void addReceiver(IEnergyStorage storage, long demand) {
        if (receiverCount == receivers.length) {
            int size = receivers.length * 2;
            receivers = Arrays.copyOf(receivers, size);
            receiverDemand = Arrays.copyOf(receiverDemand, size);
        }
        receivers[receiverCount] = storage;
        receiverDemand[receiverCount] = demand;
        receiverCount++;
    }

    void addToPriority(int priority, int receiverIndex) {
        int[] bucket = byPriority[priority];
        int count = priorityCount[priority];
        if (count == bucket.length) {
            bucket = Arrays.copyOf(bucket, bucket.length * 2);
            byPriority[priority] = bucket;
        }
        bucket[count] = receiverIndex;
        priorityCount[priority] = count + 1;
    }

    @Override
    public void clear() {
        providerCount = 0;
        receiverCount = 0;
        totalAvailable = 0;
        totalDemand = 0;
        conduitLimit = Long.MAX_VALUE;
        Arrays.fill(priorityCount, 0);
        Arrays.fill(demandByPriority, 0);
        seenProviders.clear();
        seenReceivers.clear();
    }
}
