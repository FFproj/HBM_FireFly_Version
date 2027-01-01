package com.fireflytech.core.common.network.nodes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.network.NodeKind;

/**
 * Public energy-network facade. Stateless: all node/component state lives in
 * {@link NetworkRegistry} / {@link NodeGraph} instances. The method signatures match the old
 * {@code api/energy/EnergyNet}, so only the import changes for content modules.
 */
public final class EnergyNet {

    private EnergyNet() {
    }

    public static void register(ResourceKey<Level> dimension, BlockPos pos, boolean conduit) {
        register(dimension, pos, conduit, pos);
    }

    /**
     * @param owner identity used to merge multi-port machines (ports pass the master position);
     *              ordinary terminals and conduits pass their own position
     */
    public static void register(ResourceKey<Level> dimension, BlockPos pos, boolean conduit, BlockPos owner) {
        register(dimension, pos, conduit, owner, 0L);
    }

    /** Register a cable conduit with an FE/t cap (0 = uncapped); terminals ignore the cap. */
    public static void register(ResourceKey<Level> dimension, BlockPos pos, boolean conduit,
                                BlockPos owner, long throughput) {
        NetworkRegistry.instance().energy(dimension).register(pos, conduit, owner, throughput);
    }

    public static void unregister(ResourceKey<Level> dimension, BlockPos pos) {
        NodeGraph graph = NetworkRegistry.instance().energyIfPresent(dimension);
        if (graph != null && graph.unregister(pos)) {
            NetworkRegistry.instance().removeIfEmpty(graph.key());
        }
    }

    /** D14: a foreign {@code IEnergyStorage} touching this cable joins the energy net. */
    public static boolean registerForeign(ResourceKey<Level> dimension, BlockPos pos,
                                          Direction sideTowardCable) {
        return NetworkRegistry.instance().energy(dimension).registerForeign(pos, sideTowardCable);
    }

    public static void unregisterForeign(ResourceKey<Level> dimension, BlockPos pos) {
        NodeGraph graph = NetworkRegistry.instance().energyIfPresent(dimension);
        if (graph != null && graph.unregisterForeign(pos)) {
            NetworkRegistry.instance().removeIfEmpty(graph.key());
        }
    }

    /** Settle every energy component in one level. */
    public static void settle(ServerLevel level) {
        NodeGraph graph = NetworkRegistry.instance().energyIfPresent(level.dimension());
        if (graph != null) graph.settle(level, EnergyNetwork.INSTANCE);
    }

    /** Drop energy graphs of one dimension (keeps other kinds intact). */
    public static void clear(ResourceKey<Level> dimension) {
        NetworkRegistry.instance().clear(dimension, NodeKind.ENERGY);
    }
}
