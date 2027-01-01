package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.material.CrucibleUtil;
import com.fireflytech.core.api.material.MaterialStack;
import org.ffp.hbm1201machine.common.blockentity.SlagBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * Foundry slag tap (old {@code TileEntityFoundrySlagtap}): an outlet variant that pours into a
 * dynamic {@code slag} pool 15 blocks below, creating the pool and stacking a second layer when
 * the first is full.
 */
public final class FoundrySlagtapBehavior extends FoundryOutletBehavior {

    public static final String MACHINE = "foundry_slagtap";

    public FoundrySlagtapBehavior() {
        this.range = 15.0D;
    }

    @Override
    public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        // Old filter rule: reject when (material != filter) XOR invertFilter.
        if (filter != null) {
            boolean mismatch = !filter.equals(stack.material());
            if (mismatch ^ invertFilter) return false;
        }
        if (isClosed(level, pos)) return false;
        Direction facing = facing(level, pos);
        if (facing == null || side != facing.getOpposite()) return false;

        CrucibleUtil.PourTarget target = findTarget(level, pos);
        if (target.hit() == null) return false;
        BlockPos targetPos = slagPos(level, target.hit().getBlockPos());
        if (targetPos == null) return false;
        BlockState state = level.getBlockState(targetPos);
        if (state.is(ModBlocks.SLAG.get())) {
            BlockEntity be = level.getBlockEntity(targetPos);
            return be instanceof SlagBlockEntity slag && !slag.isFull()
                && (slag.material() == null || slag.material().equals(stack.material()));
        }
        return state.canBeReplaced();
    }

    @Override
    public MaterialStack flow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        if (!canAcceptPartialFlow(level, pos, side, stack)) return stack;

        CrucibleUtil.PourTarget target = findTarget(level, pos);
        if (target.hit() == null) return stack;
        BlockPos hit = slagPos(level, target.hit().getBlockPos());
        if (hit == null) return stack;
        SlagBlockEntity slag = slagAt(level, hit);
        if (slag == null) return stack;

        MaterialStack left = slag.add(stack);
        if (left == null) {
            spawnStream(level, pos, net.minecraft.world.phys.Vec3.atCenterOf(hit.above()));
            return null;
        }

        BlockPos above = hit.above();
        if (level.getBlockState(above).canBeReplaced()) {
            SlagBlockEntity upper = slagAt(level, above);
            if (upper != null) {
                left = upper.add(left);
            }
        }
        if ((left == null ? 0 : left.amount()) < stack.amount()) {
            spawnStream(level, pos, net.minecraft.world.phys.Vec3.atCenterOf(hit.above()));
        }
        return left;
    }

    /**
     * Where the pool forms: the hit block when it is slag/replaceable, otherwise the air cell
     * directly above it (pouring onto the ground builds a layer on top).
     */
    @Nullable
    private static BlockPos slagPos(Level level, BlockPos hit) {
        BlockState state = level.getBlockState(hit);
        if (state.is(ModBlocks.SLAG.get()) || state.canBeReplaced()) return hit;
        BlockPos above = hit.above();
        return level.getBlockState(above).canBeReplaced() ? above : null;
    }

    @Nullable
    private static SlagBlockEntity slagAt(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.SLAG.get())) {
            return level.getBlockEntity(pos) instanceof SlagBlockEntity slag ? slag : null;
        }
        if (!state.canBeReplaced()) return null;
        level.setBlockAndUpdate(pos, ModBlocks.SLAG.get().defaultBlockState());
        return level.getBlockEntity(pos) instanceof SlagBlockEntity slag ? slag : null;
    }
}
