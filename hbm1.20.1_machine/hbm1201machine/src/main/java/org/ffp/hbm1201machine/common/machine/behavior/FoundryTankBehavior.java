package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.common.foundry.FoundryFlow;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Foundry tank (old {@code TileEntityFoundryTank}): 4 blocks of buffer. Fills a tank directly
 * below first, then pushes into a non-tank/non-channel acceptor, otherwise equalises with adjacent
 * tanks. It never pushes into a channel — that rule lives in {@link FoundryFlow} and is covered by
 * the core self-test.
 */
public final class FoundryTankBehavior extends FoundryBaseBehavior {

    public static final String MACHINE = "foundry_tank";

    private static final Direction[] HORIZONTAL =
        {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private int nextUpdate;

    /** Old RenderFoundryTank: a tank below makes this block the upper segment (side_upper). */
    private boolean upper;
    /** Attached outlet per side, old bit order N=1 E=2 S=4 W=8 (side_outlet textures). */
    private int outletMask;

    @Override
    public int capacity() {
        return MaterialShape.BLOCK.q(4);
    }

    @Override
    public void serverTick(MachineHost be) {
        updateSides(be);
        super.serverTick(be);
    }

    private void updateSides(MachineHost be) {
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        if (level == null || level.isClientSide) return;

        upper = level.getBlockEntity(pos.below())
            instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity below
            && below.behavior() instanceof FoundryTankBehavior;

        int mask = 0;
        for (Direction dir : HORIZONTAL) {
            BlockPos neighbor = pos.relative(dir);
            if (!(level.getBlockEntity(neighbor)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity machine)
                || !(machine.behavior() instanceof FoundryOutletBehavior outlet)
                || outlet instanceof FoundrySlagtapBehavior) {
                continue;
            }
            var state = level.getBlockState(neighbor);
            if (!state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)) {
                continue;
            }
            // Old rule: the outlet's facing points away from the tank.
            if (state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING) != dir) {
                continue;
            }
            mask |= switch (dir) {
                case NORTH -> 1;
                case EAST -> 2;
                case SOUTH -> 4;
                case WEST -> 8;
                default -> 0;
            };
        }
        outletMask = mask;
    }

    /** aux0 = upper segment, aux1 = per-side outlet mask. */
    @Override
    public int[] renderAux() {
        return new int[]{upper ? 1 : 0, outletMask};
    }

    @Override
    protected void flowTick(MachineHost be) {
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        if (level == null) return;
        if (--nextUpdate > 0 || amount <= 0 || type == null) return;
        nextUpdate = level.random.nextInt(6) + 5;

        @Nullable FoundryFlow.Neighbor below = FoundryNeighbors.at(level, pos, Direction.DOWN);
        List<FoundryFlow.Neighbor> neighbors = FoundryNeighbors.around(level, pos, HORIZONTAL);
        FoundryFlow.tankTick(this, below, neighbors,
            new java.util.Random(level.random.nextLong()));
    }
}
