package com.fireflytech.core.common.network.nodes;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.network.NodeKind;

import java.util.ArrayList;
import java.util.List;

/**
 * Item-network connectivity facade (N1). Pipes are conduits, endpoints are terminals; transfer is
 * endpoint-driven (an extractor sends to the terminals in its component), so there is no
 * per-tick settlement here.
 */
public final class ItemNet {

    private ItemNet() {
    }

    public static void registerPipe(ResourceKey<Level> dimension, BlockPos pos) {
        NetworkRegistry.instance().item(dimension).register(pos, true, pos);
    }

    public static void registerEndpoint(ResourceKey<Level> dimension, BlockPos pos) {
        NetworkRegistry.instance().item(dimension).register(pos, false, pos);
    }

    public static void unregister(ResourceKey<Level> dimension, BlockPos pos) {
        NodeGraph graph = NetworkRegistry.instance().itemIfPresent(dimension);
        if (graph != null && graph.unregister(pos)) {
            NetworkRegistry.instance().removeIfEmpty(graph.key());
        }
    }

    /** Other terminal positions in the same component (pipes alone are not returned). */
    public static List<BlockPos> connectedTerminals(ServerLevel level, BlockPos pos) {
        NodeGraph graph = NetworkRegistry.instance().itemIfPresent(level.dimension());
        if (graph == null) return List.of();
        List<BlockPos> component = graph.componentOf(pos);
        if (component.isEmpty()) return List.of();

        List<BlockPos> terminals = new ArrayList<>();
        for (BlockPos cell : component) {
            Node node = graph.nodes().get(cell);
            if (node != null && !node.conduit() && !cell.equals(pos)) {
                terminals.add(cell);
            }
        }
        return terminals;
    }

    /** Item nets have no per-tick settle; endpoints report successful moves here. */
    public static void recordTransfer(ResourceKey<Level> dimension, long amount) {
        NodeGraph graph = NetworkRegistry.instance().itemIfPresent(dimension);
        if (graph != null) graph.recordTransfer(amount);
    }

    public static void clear(ResourceKey<Level> dimension) {
        NetworkRegistry.instance().clear(dimension, NodeKind.ITEM);
    }
}
