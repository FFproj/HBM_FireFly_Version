package com.fireflytech.core.common.network.nodes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.capability.IFluidHandler;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;

import java.util.Arrays;
import java.util.HashSet;

/**
 * Reusable fluid settlement buffers (see {@link SettlementScratch}).
 *
 * <p>Endpoints keep their position and priority so the settlement can feed the pipes next to them
 * and serve receivers in priority order. Flat arrays on purpose — this runs every tick.
 */
final class FluidScratch extends SettlementScratch {

    IFluidHandler[] providers = new IFluidHandler[16];
    /** Per-pass remaining quota for each provider. */
    int[] providerAvail = new int[16];
    BlockPos[] providerPositions = new BlockPos[16];
    /** Owner identity per provider; used to exclude the machine's own receivers (no self-loop). */
    BlockPos[] providerOwners = new BlockPos[16];
    int providerCount;

    /** Terminals of the current component, resolved once and reused for every pressure layer. */
    IFluidHandler[] rawHandlers = new IFluidHandler[16];
    BlockPos[] rawOwners = new BlockPos[16];
    BlockPos[] rawPositions = new BlockPos[16];
    /** Declared direction per raw terminal (UNSPECIFIED = probe fallback). */
    FluidPortRole[] rawRoles = new FluidPortRole[16];
    int rawCount;
    /** Bit mask of pressure layers present in the current component. */
    int pressureMask;
    /** Fluids present in the current component (topology settlement); deduplicated. */
    Fluid[] fluids = new Fluid[8];
    int fluidCount;
    final HashSet<Fluid> seenFluids = new HashSet<>();

    IFluidHandler[] receivers = new IFluidHandler[16];
    /** Per-pass remaining demand for each receiver. */
    int[] receiverDemand = new int[16];
    BlockPos[] receiverPositions = new BlockPos[16];
    /** Owner identity per receiver; a provider never fills its own machine. */
    BlockPos[] receiverOwners = new BlockPos[16];
    int[] receiverPriorities = new int[16];
    /** Receiver indices sorted by priority (highest first). */
    int[] receiverOrder = new int[16];
    int receiverCount;

    final HashSet<BlockPos> seenProviders = new HashSet<>();
    final HashSet<BlockPos> seenReceivers = new HashSet<>();

    void addProvider(IFluidHandler handler, int available, BlockPos pos, BlockPos owner,
                     FluidPriority priority) {
        if (providerCount == providers.length) {
            int size = providers.length * 2;
            providers = Arrays.copyOf(providers, size);
            providerAvail = Arrays.copyOf(providerAvail, size);
            providerPositions = Arrays.copyOf(providerPositions, size);
            providerOwners = Arrays.copyOf(providerOwners, size);
        }
        providers[providerCount] = handler;
        providerAvail[providerCount] = available;
        providerPositions[providerCount] = pos.immutable();
        providerOwners[providerCount] = owner.immutable();
        providerCount++;
    }

    void addReceiver(IFluidHandler handler, int demand, BlockPos pos, BlockPos owner,
                     FluidPriority priority) {
        if (receiverCount == receivers.length) {
            int size = receivers.length * 2;
            receivers = Arrays.copyOf(receivers, size);
            receiverDemand = Arrays.copyOf(receiverDemand, size);
            receiverPositions = Arrays.copyOf(receiverPositions, size);
            receiverOwners = Arrays.copyOf(receiverOwners, size);
            receiverPriorities = Arrays.copyOf(receiverPriorities, size);
            receiverOrder = Arrays.copyOf(receiverOrder, size);
        }
        receivers[receiverCount] = handler;
        receiverDemand[receiverCount] = demand;
        receiverPositions[receiverCount] = pos.immutable();
        receiverOwners[receiverCount] = owner.immutable();
        receiverPriorities[receiverCount] = priority.ordinal();
        receiverCount++;
    }

    /** Insertion sort by priority (highest first); the arrays are tiny. */
    void buildReceiverOrder() {
        for (int i = 0; i < receiverCount; i++) receiverOrder[i] = i;
        for (int i = 1; i < receiverCount; i++) {
            int index = receiverOrder[i];
            int priority = receiverPriorities[index];
            int j = i - 1;
            while (j >= 0 && receiverPriorities[receiverOrder[j]] < priority) {
                receiverOrder[j + 1] = receiverOrder[j];
                j--;
            }
            receiverOrder[j + 1] = index;
        }
    }

    void addRaw(IFluidHandler handler, BlockPos owner, BlockPos pos, FluidPortRole role) {
        if (rawCount == rawHandlers.length) {
            int size = rawHandlers.length * 2;
            rawHandlers = Arrays.copyOf(rawHandlers, size);
            rawOwners = Arrays.copyOf(rawOwners, size);
            rawPositions = Arrays.copyOf(rawPositions, size);
            rawRoles = Arrays.copyOf(rawRoles, size);
        }
        rawHandlers[rawCount] = handler;
        rawOwners[rawCount] = owner;
        rawPositions[rawCount] = pos.immutable();
        rawRoles[rawCount] = role == null ? FluidPortRole.UNSPECIFIED : role;
        rawCount++;
    }

    /** Register one fluid discovered on the component; canonicalisation keeps variants together. */
    void addFluid(Fluid fluid) {
        if (fluidCount == fluids.length) {
            fluids = Arrays.copyOf(fluids, fluids.length * 2);
        }
        fluids[fluidCount++] = fluid;
    }

    void clearRaw() {
        rawCount = 0;
        pressureMask = 0;
        fluidCount = 0;
        seenFluids.clear();
    }

    /** Reset only the settlement buckets; keeps the gathered raw terminals for the next pressure. */
    void clearPressure() {
        providerCount = 0;
        receiverCount = 0;
        seenProviders.clear();
        seenReceivers.clear();
    }

    @Override
    public void clear() {
        clearPressure();
        clearRaw();
    }
}
