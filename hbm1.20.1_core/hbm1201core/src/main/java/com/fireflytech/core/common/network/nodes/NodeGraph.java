package com.fireflytech.core.common.network.nodes;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.network.NetworkKey;
import com.fireflytech.core.api.network.NodeNetwork;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Generic node graph: per-level positions with a conduit flag, lazily rebuilt connected
 * components and merge-by-owner. Domain settlement is delegated to a {@link SettleStrategy}.
 *
 * <p>Threading: server thread only (registration from block-entity lifecycle, settlement from
 * the core tick event). No synchronization.
 *
 * <p>Topology rule (same as the old nets): two adjacent nodes link when at least one side is a
 * conduit; terminals never link to each other directly.
 */
@ApiStatus.Internal
public final class NodeGraph implements NodeNetwork {

    private final NetworkKey key;
    /** Insertion-ordered for deterministic settlement/remainder order. */
    private final LinkedHashMap<BlockPos, Node> nodes = new LinkedHashMap<>();
    /** Cached components; {@code null} means stale. */
    private List<List<BlockPos>> components;
    /**
     * Foreign terminals discovered next to conduits (D14), keyed by block position. The same
     * foreign block can touch several conduits, so entries are reference-counted.
     */
    private final Map<BlockPos, ForeignRef> foreignRefs = new LinkedHashMap<>();

    private record ForeignRef(Direction side, int refs) {
    }

    /** Debug statistics for {@code /hbm net stats}; not used by settlement. */
    private long lastSettleNanos;
    private int lastSettleNodes;
    /** Units moved during the last settle (FE/mB); item nets accumulate until queried. */
    private long lastTransfer;
    /** Units moved since this graph was created. */
    private long totalTransfer;

    public NodeGraph(NetworkKey key) {
        this.key = key;
    }

    @Override
    public NetworkKey key() {
        return key;
    }

    @Override
    public void register(BlockPos pos, boolean conduit, BlockPos owner) {
        register(pos, conduit, owner, 0);
    }

    /** Register with a conduit throughput cap (0 = uncapped; terminals ignore it). */
    public void register(BlockPos pos, boolean conduit, BlockPos owner, long throughput) {
        register(conduit ? Node.conduit(pos, throughput) : Node.terminal(pos, owner));
    }

    /** Register a fluid terminal with a declared direction role (分析/212). */
    public void register(BlockPos pos, boolean conduit, BlockPos owner, FluidPortRole role) {
        register(conduit ? Node.conduit(pos) : Node.terminal(pos, owner, role));
    }

    /**
     * Register with a bit mask of sides this node refuses to connect through (pipe side toggle,
     * 分析/536 P3). Conduit owners stay self-owned; terminals keep the supplied owner.
     */
    public void register(BlockPos pos, boolean conduit, BlockPos owner, FluidPortRole role,
                         int blockedSides) {
        Node node = conduit
            ? Node.conduit(pos, blockedSides)
            : new Node(pos, false, owner, null, 0, role, blockedSides);
        register(node);
    }

    public void register(Node node) {
        // A real node at this position supersedes any foreign registration (the block was replaced).
        foreignRefs.remove(node.pos());
        putNode(node);
    }

    @Override
    public boolean unregister(BlockPos pos) {
        foreignRefs.remove(pos);
        if (nodes.remove(pos) == null) return false;
        components = null;
        return true;
    }

    /**
     * Registers a foreign capability block adjacent to a conduit. Returns {@code false} when a
     * real network node already occupies the position (e.g. an HBM machine), in which case the
     * caller must not track or unregister it.
     */
    public boolean registerForeign(BlockPos pos, Direction sideTowardConduit) {
        if (nodes.containsKey(pos) && !foreignRefs.containsKey(pos)) return false;

        ForeignRef existing = foreignRefs.get(pos);
        if (existing != null) {
            foreignRefs.put(pos, new ForeignRef(existing.side(), existing.refs() + 1));
            return true;
        }

        foreignRefs.put(pos, new ForeignRef(sideTowardConduit, 1));
        putNode(Node.foreign(pos, sideTowardConduit));
        return true;
    }

    /** Drops one reference; the node disappears when the last conduit lets go. */
    public boolean unregisterForeign(BlockPos pos) {
        ForeignRef existing = foreignRefs.get(pos);
        if (existing == null) return false;
        if (existing.refs() > 1) {
            foreignRefs.put(pos, new ForeignRef(existing.side(), existing.refs() - 1));
            return false;
        }
        foreignRefs.remove(pos);
        if (nodes.remove(pos) == null) return false;
        components = null;
        return true;
    }

    public boolean isForeign(BlockPos pos) {
        return foreignRefs.containsKey(pos);
    }

    public int foreignCount() {
        return foreignRefs.size();
    }

    private void putNode(Node node) {
        nodes.put(node.pos(), node);
        components = null;
    }

    @Override
    public boolean isRegistered(BlockPos pos) {
        return nodes.containsKey(pos);
    }

    @Override
    public int nodeCount() {
        return nodes.size();
    }

    @Override
    public void clear() {
        nodes.clear();
        foreignRefs.clear();
        components = null;
    }

    /** Read-only view for settlement strategies and debug commands. */
    public Map<BlockPos, Node> nodes() {
        return Collections.unmodifiableMap(nodes);
    }

    /**
     * Connected components, rebuilt lazily. Positions are in insertion order; components sharing
     * an {@link Node#owner()} are merged (ports of one machine are one net).
     */
    public List<List<BlockPos>> components() {
        if (components == null) {
            components = rebuild();
        }
        return components;
    }

    /** Run the domain settlement for this graph (no-op when empty). */
    public void settle(ServerLevel level, SettleStrategy strategy) {
        if (nodes.isEmpty()) return;
        lastTransfer = 0;
        long start = System.nanoTime();
        strategy.settle(level, this);
        lastSettleNanos = System.nanoTime() - start;
        lastSettleNodes = nodes.size();
    }

    /** Called by a settlement strategy (or the item net) after units actually moved. */
    public void recordTransfer(long amount) {
        if (amount <= 0) return;
        lastTransfer += amount;
        totalTransfer += amount;
    }

    public long lastTransfer() {
        return lastTransfer;
    }

    public long totalTransfer() {
        return totalTransfer;
    }

    /** Reset the counters (debug command). */
    public void resetTransferStats() {
        lastTransfer = 0;
        totalTransfer = 0;
    }

    /** Component containing {@code pos}, or an empty list when it is not a node. */
    public List<BlockPos> componentOf(BlockPos pos) {
        if (!nodes.containsKey(pos)) return List.of();
        for (List<BlockPos> component : components()) {
            if (component.contains(pos)) return component;
        }
        return List.of();
    }

    /** Force the next {@link #components()} call to rebuild (debug command). */
    public void invalidate() {
        components = null;
    }

    public long lastSettleNanos() {
        return lastSettleNanos;
    }

    public int lastSettleNodes() {
        return lastSettleNodes;
    }

    private List<List<BlockPos>> rebuild() {
        List<List<BlockPos>> raw = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>(nodes.size());
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();

        for (BlockPos start : nodes.keySet()) {
            if (!visited.add(start)) continue;

            List<BlockPos> component = new ArrayList<>();
            queue.clear();
            queue.add(start);
            while (!queue.isEmpty()) {
                BlockPos cur = queue.poll();
                component.add(cur);
                Node curNode = nodes.get(cur);
                boolean curConduit = curNode.conduit();
                for (Direction dir : Direction.values()) {
                    if (curNode.blocks(dir)) continue;
                    cursor.setWithOffset(cur, dir);
                    Node neighbour = nodes.get(cursor);
                    if (neighbour == null || neighbour.blocks(dir.getOpposite())) continue;
                    if (curConduit || neighbour.conduit()) {
                        BlockPos immutable = cursor.immutable();
                        if (visited.add(immutable)) queue.add(immutable);
                    }
                }
            }
            raw.add(component);
        }

        return mergeByOwner(raw);
    }

    /** Union components that contain nodes with the same owner (multiblock ports). */
    private List<List<BlockPos>> mergeByOwner(List<List<BlockPos>> raw) {
        int count = raw.size();
        if (count <= 1) return freeze(raw);

        int[] parent = new int[count];
        for (int i = 0; i < count; i++) parent[i] = i;

        Map<BlockPos, Integer> ownerToComponent = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            for (BlockPos pos : raw.get(i)) {
                BlockPos owner = nodes.get(pos).owner();
                Integer previous = ownerToComponent.putIfAbsent(owner, i);
                if (previous != null) union(parent, previous, i);
            }
        }

        Map<Integer, List<BlockPos>> merged = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            merged.computeIfAbsent(find(parent, i), k -> new ArrayList<>()).addAll(raw.get(i));
        }
        return freeze(new ArrayList<>(merged.values()));
    }

    private static List<List<BlockPos>> freeze(List<List<BlockPos>> lists) {
        List<List<BlockPos>> out = new ArrayList<>(lists.size());
        for (List<BlockPos> list : lists) {
            out.add(List.copyOf(list));
        }
        return List.copyOf(out);
    }

    private static int find(int[] parent, int i) {
        while (parent[i] != i) {
            parent[i] = parent[parent[i]];
            i = parent[i];
        }
        return i;
    }

    private static void union(int[] parent, int a, int b) {
        int rootA = find(parent, a);
        int rootB = find(parent, b);
        if (rootA != rootB) parent[rootB] = rootA;
    }
}
