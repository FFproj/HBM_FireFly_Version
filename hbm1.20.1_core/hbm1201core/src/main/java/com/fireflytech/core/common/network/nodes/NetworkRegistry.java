package com.fireflytech.core.common.network.nodes;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.network.NetworkKey;
import com.fireflytech.core.api.network.NodeKind;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Owns the live {@link NodeGraph} instances, bucketed by dimension. State lives in this singleton
 * <em>instance</em> (not in static maps); {@code WorldUnloadEvents} calls {@link #clear}.
 *
 * <p>Server thread only. No strong references to {@code Level} or block entities — only
 * dimensions and positions.
 */
@ApiStatus.Internal
public final class NetworkRegistry {

    private static final NetworkRegistry INSTANCE = new NetworkRegistry();

    private final Map<ResourceKey<Level>, Map<NetworkKey, NodeGraph>> graphs = new HashMap<>();

    private NetworkRegistry() {
    }

    public static NetworkRegistry instance() {
        return INSTANCE;
    }

    public NodeGraph energy(ResourceKey<Level> dimension) {
        return graph(NetworkKey.energy(dimension));
    }

    public NodeGraph fluid(ResourceKey<Level> dimension, Fluid fluid) {
        return graph(NetworkKey.fluid(dimension, fluid));
    }

    /** The dimension's single untyped fluid topology (分析/536 P0). */
    public NodeGraph fluidTopology(ResourceKey<Level> dimension) {
        return graph(NetworkKey.fluidTopology(dimension));
    }

    public NodeGraph item(ResourceKey<Level> dimension) {
        return graph(NetworkKey.item(dimension));
    }

    public NodeGraph connectivity(ResourceKey<Level> dimension, ResourceLocation channel) {
        return graph(NetworkKey.connectivity(dimension, channel));
    }

    /** Reserved for a future dedicated gas network (see {@link NodeKind#GAS}). */
    public NodeGraph gas(ResourceKey<Level> dimension) {
        return graph(NetworkKey.gas(dimension));
    }

    public NodeGraph graph(NetworkKey key) {
        return graphs.computeIfAbsent(key.dimension(), d -> new HashMap<>())
            .computeIfAbsent(key, NodeGraph::new);
    }

    /** Existing graph or {@code null}; never creates an empty graph on the settle path. */
    @Nullable
    public NodeGraph graphIfPresent(NetworkKey key) {
        Map<NetworkKey, NodeGraph> byKey = graphs.get(key.dimension());
        return byKey == null ? null : byKey.get(key);
    }

    @Nullable
    public NodeGraph energyIfPresent(ResourceKey<Level> dimension) {
        return graphIfPresent(NetworkKey.energy(dimension));
    }

    @Nullable
    public NodeGraph fluidIfPresent(ResourceKey<Level> dimension, Fluid fluid) {
        return graphIfPresent(NetworkKey.fluid(dimension, fluid));
    }

    @Nullable
    public NodeGraph fluidTopologyIfPresent(ResourceKey<Level> dimension) {
        return graphIfPresent(NetworkKey.fluidTopology(dimension));
    }

    @Nullable
    public NodeGraph itemIfPresent(ResourceKey<Level> dimension) {
        return graphIfPresent(NetworkKey.item(dimension));
    }

    @Nullable
    public NodeGraph gasIfPresent(ResourceKey<Level> dimension) {
        return graphIfPresent(NetworkKey.gas(dimension));
    }

    /** Read-only view for debug commands; empty when the dimension has no graphs. */
    public Map<NetworkKey, NodeGraph> networks(ResourceKey<Level> dimension) {
        Map<NetworkKey, NodeGraph> byKey = graphs.get(dimension);
        return byKey == null ? Collections.emptyMap() : Collections.unmodifiableMap(byKey);
    }

    /** Remove a graph once its last node is gone (keeps per-fluid maps from accumulating). */
    public void removeIfEmpty(NetworkKey key) {
        Map<NetworkKey, NodeGraph> byKey = graphs.get(key.dimension());
        if (byKey == null) return;
        NodeGraph graph = byKey.get(key);
        if (graph != null && graph.nodeCount() == 0) {
            byKey.remove(key);
            if (byKey.isEmpty()) graphs.remove(key.dimension());
        }
    }

    /** Drop every graph in a dimension (world unload). */
    public void clear(ResourceKey<Level> dimension) {
        graphs.remove(dimension);
    }

    /** Drop only graphs of one kind in a dimension (used by the old per-net clear hooks). */
    public void clear(ResourceKey<Level> dimension, NodeKind kind) {
        Map<NetworkKey, NodeGraph> byKey = graphs.get(dimension);
        if (byKey == null) return;
        Iterator<Map.Entry<NetworkKey, NodeGraph>> it = byKey.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getKey().kind() == kind) it.remove();
        }
        if (byKey.isEmpty()) graphs.remove(dimension);
    }

    /** Drop every graph (server stop / tests). */
    public void clearAll() {
        graphs.clear();
    }
}
