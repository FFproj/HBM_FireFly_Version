package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Old {@code WasteLeaves}: the dead leaves left by fallout. Random-tick removal with a 1/30 roll
 * (the old falling leaf-layer entity is not ported).
 */
public class WasteLeavesBlock extends Block {

    public WasteLeavesBlock(BlockBehaviour.Properties properties) {
        // super(properties.randomTicks()) is applied by the caller's properties.
        super(properties);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(30) == 0) {
            level.removeBlock(pos, false);
        }
    }
}
