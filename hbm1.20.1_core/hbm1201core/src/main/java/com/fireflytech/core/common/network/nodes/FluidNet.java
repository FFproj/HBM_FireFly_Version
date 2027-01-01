package com.fireflytech.core.common.network.nodes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.network.NetworkKey;
import com.fireflytech.core.api.network.NodeKind;

import java.util.Map;

/**
 * Public fluid-network facade. Stateless: graphs live in {@link NetworkRegistry}.
 *
 * <p>Since 分析/536 P0 the only first-party graph is the dimension's single untyped
 * {@link NodeKind#FLUID_TOPOLOGY}: pipes and fluid terminals register once, without a fluid, and
 * {@link FluidNetwork} discovers the fluids on each connected component. The old per-fluid
 * {@code FluidNet} signatures were removed in P4; {@link NodeKind#FLUID} remains a legacy escape
 * hatch for external addons, and its graphs are still settled if one is created directly.
 */
public final class FluidNet {

    private FluidNet() {
    }

    // ------------------------------------------------------------------ topology (P0)

    public static void register(ResourceKey<Level> dimension, BlockPos pos, boolean conduit) {
        register(dimension, pos, conduit, pos);
    }

    /** Register a topology node; {@code owner} merges the ports of one multiblock. */
    public static void register(ResourceKey<Level> dimension, BlockPos pos, boolean conduit,
                                BlockPos owner) {
        NetworkRegistry.instance().fluidTopology(dimension).register(pos, conduit, owner);
    }

    /** Register a topology terminal with a declared direction role (pumps, explicit endpoints). */
    public static void register(ResourceKey<Level> dimension, BlockPos pos, boolean conduit,
                                BlockPos owner, FluidPortRole role) {
        NetworkRegistry.instance().fluidTopology(dimension).register(pos, conduit, owner, role);
    }

    /** Register with closed-side bits (pipe side toggle, 分析/536 P3). */
    public static void register(ResourceKey<Level> dimension, BlockPos pos, boolean conduit,
                                BlockPos owner, FluidPortRole role, int blockedSides) {
        NetworkRegistry.instance().fluidTopology(dimension)
            .register(pos, conduit, owner, role, blockedSides);
    }

    public static void unregister(ResourceKey<Level> dimension, BlockPos pos) {
        NodeGraph graph = NetworkRegistry.instance().fluidTopologyIfPresent(dimension);
        if (graph != null && graph.unregister(pos)) {
            NetworkRegistry.instance().removeIfEmpty(graph.key());
        }
    }

    /** D14: a foreign {@code IFluidHandler} touching this pipe joins the topology. */
    public static boolean registerForeign(ResourceKey<Level> dimension, BlockPos pos,
                                          Direction sideTowardPipe) {
        return NetworkRegistry.instance().fluidTopology(dimension)
            .registerForeign(pos, sideTowardPipe);
    }

    public static void unregisterForeign(ResourceKey<Level> dimension, BlockPos pos) {
        NodeGraph graph = NetworkRegistry.instance().fluidTopologyIfPresent(dimension);
        if (graph != null && graph.unregisterForeign(pos)) {
            NetworkRegistry.instance().removeIfEmpty(graph.key());
        }
    }

    public static NodeGraph topology(ResourceKey<Level> dimension) {
        return NetworkRegistry.instance().fluidTopology(dimension);
    }

    /** Settle the topology and any legacy per-fluid graphs in one level. */
    public static void settle(ServerLevel level) {
        FluidNetwork.INSTANCE.beginTick();
        boolean metrics = FluidNetwork.metricsEnabled;
        long start = metrics ? System.nanoTime() : 0L;
        int graphs = 0;
        for (Map.Entry<NetworkKey, NodeGraph> entry : NetworkRegistry.instance()
            .networks(level.dimension()).entrySet()) {
            NodeKind kind = entry.getKey().kind();
            if (kind == NodeKind.FLUID_TOPOLOGY || kind == NodeKind.FLUID) {
                graphs++;
                entry.getValue().settle(level, FluidNetwork.INSTANCE);
            }
        }
        if (metrics) {
            FluidNetwork.metricGraphsSettled += graphs;
            FluidNetwork.metricSettleNanos += System.nanoTime() - start;
        }
    }

    /** Drop fluid graphs of one dimension (topology + legacy per-fluid; keeps other kinds). */
    public static void clear(ResourceKey<Level> dimension) {
        NetworkRegistry.instance().clear(dimension, NodeKind.FLUID_TOPOLOGY);
        NetworkRegistry.instance().clear(dimension, NodeKind.FLUID);
    }
}
