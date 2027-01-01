package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Old {@code com.hbm.blocks.generic.FragileBrick}: breaks without drops when walked on (or when
 * its scheduled tick fires) and chain-collapses into neighbouring copies of itself.
 */
public class FragileBrickBlock extends Block {

    public FragileBrickBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level.isClientSide) return;
        collapse(level, pos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        collapse(level, pos);
    }

    private void collapse(Level level, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof FragileBrickBlock)) return;
        level.destroyBlock(pos, false);
        for (Direction dir : Direction.values()) {
            BlockPos neighbour = pos.relative(dir);
            if (level.getBlockState(neighbour).is(this)) {
                level.scheduleTick(neighbour, this, 8 + level.random.nextInt(4));
            }
        }
    }
}
