package com.fireflytech.core.common.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.foundry.FoundryNetwork;
import com.fireflytech.core.api.foundry.FoundryNetworkProvider;
import com.fireflytech.core.api.foundry.FoundryNode;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Per-level foundry node registry, the modern equivalent of {@code UniNodespace} for channels.
 *
 * <p>Connectivity is horizontal only: the old {@code FoundryChannel.createNode} connected exactly
 * the four side neighbours (no up/down). Components are rebuilt on every register/unregister,
 * which is O(n) but networks are small and changes are rare; this avoids the uninos expiration
 * bookkeeping while keeping the same observable behaviour.
 */
public final class FoundryNetworkManager {

    private static final Direction[] HORIZONTAL =
        {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private static final Map<Level, FoundryNetworkManager> LEVELS = new WeakHashMap<>();

    private final FoundryNetworkProvider provider;
    private final Map<BlockPos, FoundryNode> nodes = new HashMap<>();

    public FoundryNetworkManager() {
        this(FoundryNetworkProvider.DEFAULT);
    }

    public FoundryNetworkManager(FoundryNetworkProvider provider) {
        this.provider = provider;
    }

    /** Manager for a level (one weak entry per level instance). */
    public static synchronized FoundryNetworkManager get(Level level) {
        return LEVELS.computeIfAbsent(level, ignored -> new FoundryNetworkManager());
    }

    /** Drops the cached manager for a level (world unload). */
    public static synchronized void forget(Level level) {
        FoundryNetworkManager manager = LEVELS.remove(level);
        if (manager != null) manager.clear();
    }

    @Nullable
    public synchronized FoundryNode node(BlockPos pos) {
        return nodes.get(pos);
    }

    /** Registers a channel position, creating a node and rebuilding adjacent networks. */
    public synchronized FoundryNode register(BlockPos pos) {
        FoundryNode existing = nodes.get(pos);
        if (existing != null) return existing;
        FoundryNode node = new FoundryNodeImpl(pos);
        nodes.put(pos, node);
        rebuild();
        return node;
    }

    /** Registers an externally created node (add-ons); its position becomes authoritative. */
    public synchronized FoundryNode register(FoundryNode node) {
        FoundryNode existing = nodes.putIfAbsent(node.pos(), node);
        if (existing != null) return existing;
        rebuild();
        return node;
    }

    /** Removes a node and re-splits the surrounding network. */
    public synchronized void unregister(BlockPos pos) {
        FoundryNode removed = nodes.remove(pos);
        if (removed != null) {
            if (removed.network() != null) removed.setNetwork(null);
            rebuild();
        }
    }

    /** Drops every node (level unload). */
    public synchronized void clear() {
        for (FoundryNode node : nodes.values()) node.setNetwork(null);
        nodes.clear();
    }

    public synchronized Collection<FoundryNode> nodes() {
        return List.copyOf(nodes.values());
    }

    /** Distinct networks currently owning nodes. */
    public synchronized Set<FoundryNetwork> networks() {
        Set<FoundryNetwork> networks = new LinkedHashSet<>();
        for (FoundryNode node : nodes.values()) {
            if (node.network() != null) networks.add(node.network());
        }
        return networks;
    }

    /**
     * Recomputes the connected components. Every old network is discarded and nodes are assigned
     * fresh ones, which mirrors a full uninos graph rebuild.
     */
    public synchronized void rebuild() {
        for (FoundryNode node : nodes.values()) node.setNetwork(null);

        Set<BlockPos> visited = new HashSet<>();
        for (BlockPos start : new ArrayList<>(nodes.keySet())) {
            if (!visited.add(start)) continue;
            FoundryNetwork network = provider.create();
            Deque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            while (!queue.isEmpty()) {
                BlockPos current = queue.poll();
                FoundryNode node = nodes.get(current);
                if (node == null) continue;
                network.add(node);
                for (Direction dir : HORIZONTAL) {
                    BlockPos neighbor = current.relative(dir);
                    if (nodes.containsKey(neighbor) && visited.add(neighbor)) {
                        queue.add(neighbor);
                    }
                }
            }
        }
    }
}
