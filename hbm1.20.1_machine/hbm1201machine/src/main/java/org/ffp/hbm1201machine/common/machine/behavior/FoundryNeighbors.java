package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.fireflytech.core.api.foundry.FoundryBase;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.material.CrucibleUtil;
import com.fireflytech.core.api.material.ICrucibleAcceptor;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.common.foundry.FoundryFlow;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapts level neighbours to {@link FoundryFlow.Sink}. Foundry behaviours (channel/tank) expose
 * their buffer directly; every other foundry block is wrapped through its
 * {@link ICrucibleAcceptor} (basin/mold/crucible).
 */
final class FoundryNeighbors {

    private FoundryNeighbors() {}

    /** One neighbour in {@code dir}, or {@code null} when it does not accept foundry material. */
    @Nullable
    static FoundryFlow.Neighbor at(Level level, BlockPos pos, Direction dir) {
        BlockPos neighborPos = pos.relative(dir);
        BlockEntity be = level.getBlockEntity(neighborPos);
        if (be instanceof MachineBlockEntity machine) {
            MachineBehavior behavior = machine.behavior();
            if (behavior instanceof FoundryBaseBehavior foundry) {
                return new FoundryFlow.Neighbor(dir,
                    new BehaviorSink(foundry, level, neighborPos, dir));
            }
        }
        ICrucibleAcceptor acceptor = CrucibleUtil.acceptorAt(level, neighborPos);
        if (acceptor == null) return null;
        return new FoundryFlow.Neighbor(dir, new AcceptorSink(acceptor, level, neighborPos, dir));
    }

    /** Neighbours for the given directions, skipping empty ones (order preserved). */
    static List<FoundryFlow.Neighbor> around(Level level, BlockPos pos, Direction... dirs) {
        List<FoundryFlow.Neighbor> neighbors = new ArrayList<>(dirs.length);
        for (Direction dir : dirs) {
            FoundryFlow.Neighbor neighbor = at(level, pos, dir);
            if (neighbor != null) neighbors.add(neighbor);
        }
        return neighbors;
    }

    /** Sink backed by another foundry behaviour (channel/tank). */
    record BehaviorSink(FoundryBaseBehavior foundry, Level level, BlockPos pos, Direction side)
        implements FoundryFlow.Sink {

        @Override
        public boolean isChannel() {
            return foundry instanceof FoundryChannelBehavior;
        }

        @Override
        public boolean isTank() {
            return foundry instanceof FoundryTankBehavior;
        }

        @Override
        public FoundryBase base() {
            return foundry;
        }

        @Override
        public boolean canAccept(MaterialStack stack) {
            return foundry.canAcceptPartialFlow(level, pos, side.getOpposite(), stack);
        }

        @Override
        public MaterialStack accept(MaterialStack stack) {
            return foundry.flow(level, pos, side.getOpposite(), stack);
        }

        @Override
        public void onTypeSet(@Nullable ResourceLocation material) {
            if (foundry instanceof FoundryChannelBehavior channel) channel.syncNode();
        }
    }

    /** Sink backed by a plain {@link ICrucibleAcceptor} block (basin/mold/crucible). */
    record AcceptorSink(ICrucibleAcceptor acceptor, Level level, BlockPos pos, Direction side)
        implements FoundryFlow.Sink {

        @Override
        public boolean isChannel() {
            return false;
        }

        @Override
        public boolean isTank() {
            return false;
        }

        @Override
        public FoundryBase base() {
            return null;
        }

        @Override
        public boolean canAccept(MaterialStack stack) {
            return acceptor.canAcceptPartialFlow(level, pos, side.getOpposite(), stack);
        }

        @Override
        public MaterialStack accept(MaterialStack stack) {
            return acceptor.flow(level, pos, side.getOpposite(), stack);
        }
    }
}
