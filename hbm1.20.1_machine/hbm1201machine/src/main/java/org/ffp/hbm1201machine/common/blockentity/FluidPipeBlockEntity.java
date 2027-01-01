package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.fluid.FluidFilter;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.network.nodes.FluidNet;
import org.ffp.hbm1201machine.common.block.FluidPipeBlock;
import org.ffp.hbm1201machine.common.block.FluidPipeConnectivity;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Fluid pipe: a pure connectivity node for the HBM fluid net (IE-style direct routing,
 * 分析/211). The pipe holds no fluid and creates no backpressure; {@code FluidNetwork} settles
 * directly between the endpoints of the connected component.
 *
 * <p>Since 分析/536 P0 the pipe registers <em>once</em> in the dimension's untyped fluid topology
 * instead of once per source fluid. P3 adds the IE-style per-face toggle: a closed side is a
 * blocked direction on the topology node, so the component really splits instead of only hiding
 * the rendered arm.
 */
public class FluidPipeBlockEntity extends BlockEntity {

    private static final String CLOSED_SIDES_TAG = "ClosedSides";
    private static final String FILTER_TAG = "Filter";

    private boolean topologyNode;
    /** Bit mask of {@link Direction#ordinal()} sides the player closed. */
    private int closedSides;
    /** Optional pipe label/filter; empty = universal pipe. */
    private FluidFilter filter = FluidFilter.none();
    /** Foreign fluid handlers registered by this pipe (D14), with the face they expose. */
    private final Map<BlockPos, Direction> foreignNeighbors = new HashMap<>();

    public FluidPipeBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.FLUID_PIPE.get(), pos, state);
    }

    /** Shared implementation for the plain pipe and the 15 box-duct variants. */
    public FluidPipeBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level == null || level.isClientSide) return;
        registerNode();
        refreshForeignNeighbors();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        unregisterForeignNeighbors();
        unregisterNode();
    }

    public boolean isSideOpen(Direction direction) {
        return (closedSides & (1 << direction.ordinal())) == 0;
    }

    /** Used by endpoint variants (anchors) that conduct through one face only. */
    protected void setClosedSides(int mask) {
        closedSides = mask & 0x3F;
    }

    /** Skin override hook; anchors stay on the default skin. */
    protected int skinForFilter(FluidFilter filter) {
        return skinFor(filter);
    }

    public FluidFilter filter() {
        return filter;
    }

    /**
     * Label this pipe with a fluid filter. Compatible filtered pipes stay connected; a filtered
     * pipe refuses to join a pipe with a different filter, so old "one fluid per duct" networks
     * can be recreated without reintroducing per-fluid topology graphs. Universal (empty) pipes
     * bridge both, which keeps existing worlds working.
     */
    public void setFilter(FluidFilter next) {
        FluidFilter normalized = next == null ? FluidFilter.none() : next;
        if (Objects.equals(filter.save(), normalized.save())) return;
        filter = normalized;
        setChanged();
        if (level == null || level.isClientSide) return;
        refreshState();
        registerNode();
        refreshForeignNeighbors();
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    /** Two pipes join when either is universal, or both carry the same filter. */
    public static boolean filtersCompatible(FluidFilter a, FluidFilter b) {
        if (a == null || a.isEmpty() || b == null || b.isEmpty()) return true;
        return a.kind() == b.kind() && a.blacklist() == b.blacklist()
            && Objects.equals(a.id(), b.id());
    }

    /** Old three cosmetic skins; filtered pipes pick by fluid id, universal stays neo. */
    public static int skinFor(FluidFilter filter) {
        if (filter == null || filter.isEmpty() || filter.id() == null) return 0;
        return Math.floorMod(filter.id().hashCode(), 3);
    }

    private void refreshState() {
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof FluidPipeBlock) {
            state = state.setValue(FluidPipeBlock.SKIN, skinForFilter(filter));
            level.setBlock(worldPosition,
                FluidPipeBlock.computeConnections(level, worldPosition, state), Block.UPDATE_ALL);
        }
    }

    /** Close/open one pipe face; re-registers the topology node and refreshes the blockstate. */
    public boolean setSideOpen(Direction direction, boolean open) {
        int bit = 1 << direction.ordinal();
        int next = open ? (closedSides & ~bit) : (closedSides | bit);
        if (next == closedSides) return false;
        closedSides = next;
        setChanged();
        if (level == null || level.isClientSide) return true;
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof FluidPipeBlock) {
            level.setBlock(worldPosition, FluidPipeBlock.computeConnections(level, worldPosition, state),
                Block.UPDATE_ALL);
        }
        registerNode();
        refreshForeignNeighbors();
        return true;
    }

    /** @return true when the side is open after toggling. */
    public boolean toggleSide(Direction direction) {
        boolean open = !isSideOpen(direction);
        setSideOpen(direction, open);
        return open;
    }

    /** Re-scan adjacent blocks; called on load and by FluidPipeBlock#neighborChanged. */
    public void refreshForeignNeighbors() {
        if (level == null || level.isClientSide) return;
        if (!Config.networkForeignInterop) {
            unregisterForeignNeighbors();
            return;
        }
        for (Direction direction : Direction.values()) {
            BlockPos pos = worldPosition.relative(direction);
            if (!isSideOpen(direction) || !level.isLoaded(pos)) {
                if (foreignNeighbors.remove(pos) != null) {
                    FluidNet.unregisterForeign(level.dimension(), pos);
                }
                continue;
            }
            Direction sideTowardPipe = direction.getOpposite();
            BlockEntity neighbour = level.getBlockEntity(pos);
            boolean connectable = FluidPipeConnectivity.canConnect(level, worldPosition, direction)
                && FluidPipeConnectivity.isForeignTerminal(neighbour, sideTowardPipe);
            if (connectable) {
                if (!foreignNeighbors.containsKey(pos)
                    && FluidNet.registerForeign(level.dimension(), pos, sideTowardPipe)) {
                    foreignNeighbors.put(pos, sideTowardPipe);
                }
            } else if (foreignNeighbors.remove(pos) != null) {
                FluidNet.unregisterForeign(level.dimension(), pos);
            }
        }
    }

    /** Re-register after a neighbour/filter change; also used by the block's neighbor update. */
    public void refreshTopology() {
        registerNode();
    }

    private void registerNode() {
        if (level == null || level.isClientSide) return;
        unregisterNode();
        FluidNet.register(level.dimension(), worldPosition, true, worldPosition,
            FluidPortRole.UNSPECIFIED, topologyBlockedSides());
        topologyNode = true;
    }

    /** Closed faces plus faces whose neighbour pipe carries an incompatible filter. */
    private int topologyBlockedSides() {
        int mask = closedSides;
        for (Direction direction : Direction.values()) {
            if ((mask & (1 << direction.ordinal())) != 0) continue;
            if (level.getBlockEntity(worldPosition.relative(direction))
                instanceof FluidPipeBlockEntity other
                && !filtersCompatible(filter, other.filter())) {
                mask |= 1 << direction.ordinal();
            }
        }
        return mask;
    }

    private void unregisterForeignNeighbors() {
        if (level == null || level.isClientSide) return;
        for (BlockPos pos : foreignNeighbors.keySet()) {
            FluidNet.unregisterForeign(level.dimension(), pos);
        }
        foreignNeighbors.clear();
    }

    private void unregisterNode() {
        if (level == null || level.isClientSide || !topologyNode) return;
        FluidNet.unregister(level.dimension(), worldPosition);
        topologyNode = false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (closedSides != 0) tag.putInt(CLOSED_SIDES_TAG, closedSides);
        if (!filter.isEmpty()) tag.put(FILTER_TAG, filter.save());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        // Keep a subclass constructor's initial closed-side mask when the tag is empty
        // (anchors initialize it from their FACING state).
        if (tag.contains(CLOSED_SIDES_TAG)) closedSides = tag.getInt(CLOSED_SIDES_TAG);
        filter = tag.contains(FILTER_TAG)
            ? FluidFilter.load(tag.getCompound(FILTER_TAG)) : FluidFilter.none();
    }
}
