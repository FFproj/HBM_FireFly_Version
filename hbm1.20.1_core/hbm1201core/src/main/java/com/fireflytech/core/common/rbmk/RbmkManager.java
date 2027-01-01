package com.fireflytech.core.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkEvents;
import com.fireflytech.core.api.rbmk.RbmkMeltdownCause;
import com.fireflytech.core.api.rbmk.RbmkReactor;
import com.fireflytech.core.api.rbmk.RbmkReactors;
import com.fireflytech.core.api.rbmk.RbmkRules;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Per-level RBMK registry and reactor discovery. Columns are grouped into one reactor when they
 * are 4-connected in X/Z <b>on the same Y layer</b>, exactly like the old {@code getFF} flood
 * fill. A column directly above another one is a separate reactor: stacks do not couple heat or
 * flux. The manager owns the tick order; columns never tick the reactor themselves.
 *
 * <p>R0 performs discovery, lifecycle, events, heat-sink distribution and snapshots. Flux
 * propagation and fuel burn arrive in R1 behind the same facade.</p>
 */
public final class RbmkManager implements RbmkReactors.Engine {

    private final Map<ResourceKey<Level>, WorldState> worlds = new HashMap<>();

    private static final class WorldState {
        final ServerLevel level;
        final Map<Long, RbmkColumn> columns = new LinkedHashMap<>();
        List<RbmkReactorImpl> reactors = List.of();
        boolean dirty = true;

        WorldState(ServerLevel level) {
            this.level = level;
        }
    }

    private WorldState state(Level level) {
        if (!(level instanceof ServerLevel server)) return null;
        return worlds.computeIfAbsent(level.dimension(), key -> new WorldState(server));
    }

    /** Read-only lookup that never allocates a state for a dimension without columns. */
    private @Nullable WorldState existingState(Level level) {
        return level == null ? null : worlds.get(level.dimension());
    }

    @Override
    public void register(ServerLevel level, RbmkColumn column) {
        WorldState state = state(level);
        if (state == null) return;
        RbmkColumn previous = state.columns.put(column.pos().asLong(), column);
        state.dirty = true;
        RbmkEvents.BUS.post(new RbmkEvents.ColumnChanged(column.pos(),
            previous == null ? null : previous.kind(), column.kind(),
            previous == null ? RbmkEvents.ColumnChanged.Change.ADDED
                : RbmkEvents.ColumnChanged.Change.REPLACED));
    }

    @Override
    public void unregister(Level level, BlockPos pos) {
        WorldState state = state(level);
        if (state == null) return;
        RbmkColumn removed = state.columns.remove(pos.asLong());
        if (removed == null) return;
        state.dirty = true;
        RbmkEvents.BUS.post(new RbmkEvents.ColumnChanged(pos, removed.kind(), null,
            RbmkEvents.ColumnChanged.Change.REMOVED));
    }

    @Override
    public @Nullable RbmkReactor find(Level level, BlockPos pos) {
        WorldState state = existingState(level);
        if (state == null) return null;
        rebuildIfDirty(state);
        for (RbmkReactorImpl reactor : state.reactors) {
            if (reactor.column(pos) != null) return reactor;
        }
        return null;
    }

    @Override
    public Collection<RbmkReactor> reactors(Level level) {
        WorldState state = existingState(level);
        if (state == null) return Collections.emptyList();
        rebuildIfDirty(state);
        return Collections.unmodifiableList(state.reactors);
    }

    @Override
    public void tick(ServerLevel level) {
        WorldState state = existingState(level);
        if (state == null) return;
        rebuildIfDirty(state);
        if (state.reactors.isEmpty()) return;
        RbmkRules rules = RbmkRules.get(level);
        for (RbmkReactorImpl reactor : state.reactors) {
            reactor.tick(rules);
        }
    }

    @Override
    public void clear(Level level) {
        if (level == null) return;
        worlds.remove(level.dimension());
    }

    @Override
    public boolean setInsertion(Level level, int x, int z, double value) {
        RbmkReactorImpl reactor = reactorAtXz(level, x, z);
        return reactor != null && reactor.setInsertion(x, z, value);
    }

    @Override
    public double insertion(Level level, int x, int z) {
        RbmkReactorImpl reactor = reactorAtXz(level, x, z);
        return reactor == null ? 0.0D : reactor.insertion(x, z);
    }

    @Override
    public void meltdown(Level level, BlockPos pos, RbmkMeltdownCause cause) {
        RbmkReactorImpl reactor = reactorAt(level, pos);
        if (reactor != null) reactor.meltdown(cause);
    }

    private @Nullable RbmkReactorImpl reactorAt(Level level, BlockPos pos) {
        WorldState state = existingState(level);
        if (state == null) return null;
        rebuildIfDirty(state);
        for (RbmkReactorImpl reactor : state.reactors) {
            if (reactor.column(pos) != null) return reactor;
        }
        return null;
    }

    /**
     * X/Z-only lookup used by the legacy facade. Several layers may share an X/Z, so prefer the
     * reactor that actually has a control rod there; otherwise fall back to any column.
     */
    private @Nullable RbmkReactorImpl reactorAtXz(Level level, int x, int z) {
        WorldState state = existingState(level);
        if (state == null) return null;
        rebuildIfDirty(state);
        RbmkReactorImpl fallback = null;
        for (RbmkReactorImpl reactor : state.reactors) {
            boolean any = false;
            for (RbmkColumn column : reactor.columnsAt(x, z)) {
                any = true;
                if (column instanceof com.fireflytech.core.api.rbmk.RbmkControlRod) return reactor;
            }
            if (any && fallback == null) fallback = reactor;
        }
        return fallback;
    }

    private void rebuildIfDirty(WorldState state) {
        if (!state.dirty) return;
        state.dirty = false;
        state.reactors = discover(state);
    }

    /**
     * Deterministic 4-connected grouping in X/Z on one Y layer. The key includes Y so a column
     * placed at {@code y+1} is its own reactor even when it shares X/Z with the layer below
     * (old {@code getFF} only walked the four horizontal neighbours at the same Y).
     */
    private List<RbmkReactorImpl> discover(WorldState state) {
        if (state.columns.isEmpty()) return List.of();

        List<RbmkColumn> sorted = new ArrayList<>(state.columns.values());
        sorted.sort(RbmkReactorImpl.COLUMN_ORDER);

        List<RbmkColumn> processColumns = new ArrayList<>();
        List<RbmkColumn> instrumentColumns = new ArrayList<>();
        Map<Long, RbmkColumn> worldPositions = new LinkedHashMap<>();
        for (RbmkColumn column : sorted) {
            worldPositions.put(column.pos().asLong(), column);
            if (column.kind() == com.fireflytech.core.api.rbmk.RbmkColumnKind.INSTRUMENT) {
                instrumentColumns.add(column);
            } else {
                processColumns.add(column);
            }
        }

        Map<Long, RbmkColumn> byPos = new LinkedHashMap<>();
        for (RbmkColumn column : processColumns) {
            byPos.put(column.pos().asLong(), column);
        }
        // Flux streams cross empty gaps in the old RBMKNeutronStream (range 5), even when the
        // columns are not 4-connected. Grouping still decides heat sharing and meltdown extent,
        // but every stream resolves targets against the whole level (instruments included, and
        // simply transparent to the stream like any non-column block).
        Map<Long, RbmkColumn> worldColumns = Map.copyOf(worldPositions);

        Set<Long> visited = new HashSet<>();
        List<RbmkReactorImpl> reactors = new ArrayList<>();
        for (Long start : byPos.keySet()) {
            if (!visited.add(start)) continue;
            List<RbmkColumn> group = new ArrayList<>();
            ArrayDeque<Long> queue = new ArrayDeque<>();
            queue.add(start);
            while (!queue.isEmpty()) {
                long key = queue.removeFirst();
                RbmkColumn atKey = byPos.get(key);
                if (atKey != null) group.add(atKey);
                BlockPos pos = BlockPos.of(key);
                for (BlockPos neighbor : new BlockPos[]{
                    pos.east(), pos.west(), pos.north(), pos.south()}) {
                    long neighborKey = neighbor.asLong();
                    if (byPos.containsKey(neighborKey) && visited.add(neighborKey)) {
                        queue.addLast(neighborKey);
                    }
                }
            }
            reactors.add(new RbmkReactorImpl(state.level, group, worldColumns,
                () -> state.dirty = true));
        }

        // Instruments are not RBMKBase columns in the old mod: they observe the nearest reactor
        // instead of joining its group, heat network, column count or meltdown bounds.
        for (RbmkColumn instrument : instrumentColumns) {
            RbmkReactorImpl best = null;
            double bestDistance = Double.MAX_VALUE;
            int bestCount = -1;
            for (RbmkReactorImpl reactor : reactors) {
                double distance = reactor.distanceSqToCenter(instrument.pos());
                int count = reactor.view().columnCount();
                if (distance < bestDistance
                    || (distance == bestDistance && count > bestCount)) {
                    best = reactor;
                    bestDistance = distance;
                    bestCount = count;
                }
            }
            if (best != null) best.attachInstrument(instrument);
        }
        return List.copyOf(reactors);
    }
}
