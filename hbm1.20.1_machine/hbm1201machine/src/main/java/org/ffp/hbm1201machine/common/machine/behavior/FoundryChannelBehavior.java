package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.fireflytech.core.api.foundry.FoundryBase;
import com.fireflytech.core.api.foundry.FoundryNode;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.material.CrucibleUtil;
import com.fireflytech.core.api.material.ICrucibleAcceptor;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.common.foundry.FoundryFlow;
import com.fireflytech.core.common.foundry.FoundryNetworkManager;
import org.ffp.hbm1201machine.common.block.FoundryChannelBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Foundry channel (old {@code TileEntityFoundryChannel}): 2 ingots of buffer, pushes into a
 * neighbouring non-channel acceptor, otherwise equalises with adjacent channels.
 *
 * <p>F2: the network type lock now comes from {@link FoundryNetworkManager} /
 * {@link com.fireflytech.core.api.foundry.FoundryNetwork} (old uninos), and the push/equalise
 * order from {@link FoundryFlow} — the same algorithms the core self-test locks down.
 */
public final class FoundryChannelBehavior extends FoundryBaseBehavior {

    public static final String MACHINE = "foundry_channel";

    private static final Direction[] HORIZONTAL =
        {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private int nextUpdate;
    @Nullable
    private Direction lastFlow;
    @Nullable
    private FoundryNode node;

    /** Connection mask of the blockstate, cached for {@link #renderAux()}. */
    private int connectionMask;
    private boolean connectionsChecked;

    // ---------------- lifecycle / node ----------------

    @Override
    public void onLoad(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        FoundryNetworkManager manager = FoundryNetworkManager.get(level);
        FoundryNode existing = manager.node(be.getBlockPos());
        node = existing != null ? existing : manager.register(be.getBlockPos());
        syncNode();
    }

    @Override
    public void onUnload(MachineHost be) {
        Level level = be.getLevel();
        if (level != null && !level.isClientSide) {
            FoundryNetworkManager.get(level).unregister(be.getBlockPos());
        }
        node = null;
    }

    @Override
    public void onBroken(MachineHost be, Level level, BlockPos pos) {
        super.onBroken(be, level, pos);
        if (!level.isClientSide) FoundryNetworkManager.get(level).unregister(pos);
        node = null;
    }

    /** Keeps the node's material equal to the channel buffer (old {@code node.type}). */
    void syncNode() {
        if (node != null) node.setMaterial(amount > 0 ? type : null);
    }

    @Nullable
    private FoundryNode node(Level level, BlockPos pos) {
        if (node == null) {
            FoundryNetworkManager manager = FoundryNetworkManager.get(level);
            FoundryNode existing = manager.node(pos);
            node = existing != null ? existing : manager.register(pos);
        }
        return node;
    }

    // ---------------- tick ----------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (!connectionsChecked && level != null && !level.isClientSide) {
            connectionsChecked = true;
            // Repairs states saved before the connection properties existed, and guarantees the
            // neighbours are in sync after a chunk load.
            FoundryChannelBlock.refresh(level, be.getBlockPos());
        }
        if (level != null) {
            var state = level.getBlockState(be.getBlockPos());
            if (state.getBlock() instanceof FoundryChannelBlock) {
                connectionMask = FoundryChannelBlock.mask(state);
            }
        }
        super.serverTick(be);
    }

    /** Bitmask 1=N, 2=E, 4=S, 8=W; the molten controller draws only the connected arms. */
    @Override
    public int[] renderAux() {
        return new int[]{connectionMask};
    }

    @Override
    public int capacity() {
        return MaterialShape.INGOT.q(2);
    }

    // ---------------- network type lock ----------------

    /**
     * Old {@code TileEntityFoundryChannel.canAcceptPartialPour}: UP-only, then reject the pour
     * when any channel on the network already holds a different material.
     */
    @Override
    public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY,
                                        double hitZ, Direction side, MaterialStack stack) {
        if (!super.canAcceptPartialPour(level, pos, hitX, hitY, hitZ, side, stack)) return false;
        FoundryNode current = node(level, pos);
        return current != null && current.network() != null
            && current.network().accepts(stack.material());
    }

    @Override
    public MaterialStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ,
                              Direction side, MaterialStack stack) {
        MaterialStack left = super.pour(level, pos, hitX, hitY, hitZ, side, stack);
        syncNode();
        return left;
    }

    // ---------------- flow ----------------

    @Override
    protected void flowTick(MachineHost be) {
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        if (level == null) return;
        if (--nextUpdate > 0 || amount <= 0 || type == null) {
            if (amount <= 0) {
                lastFlow = null;
                nextUpdate = 5;
            }
            syncNode();
            return;
        }
        nextUpdate = 5;

        List<FoundryFlow.Neighbor> neighbors = FoundryNeighbors.around(level, pos, HORIZONTAL);
        java.util.Random random = new java.util.Random(level.random.nextLong());
        boolean pushed = FoundryFlow.channelPush(this, neighbors, lastFlow, random);
        if (!pushed) {
            List<Direction> touched = FoundryFlow.channelEqualize(this, neighbors, random);
            for (Direction side : touched) {
                BlockEntity neighbor = level.getBlockEntity(pos.relative(side));
                if (neighbor instanceof MachineBlockEntity machine
                    && machine.behavior() instanceof FoundryChannelBehavior channel) {
                    channel.lastFlow = side.getOpposite();
                    channel.syncNode();
                }
            }
        }

        syncNode();
        if (amount == 0) {
            lastFlow = null;
            nextUpdate = 5;
        }
    }

    // ---------------- persistence ----------------

    @Override
    public void save(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        if (lastFlow != null) tag.putString("flow", lastFlow.getSerializedName());
    }

    @Override
    public void load(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        super.load(tag, be);
        lastFlow = tag.contains("flow") ? Direction.byName(tag.getString("flow")) : null;
    }
}
