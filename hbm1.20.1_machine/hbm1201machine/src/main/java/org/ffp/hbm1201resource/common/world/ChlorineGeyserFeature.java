package org.ffp.hbm1201resource.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.ffp.hbm1201resource.common.init.ModBlocks;

/** Old {@code Geyser}: a 5x5 stone/grass/gravel mound with a chlorine geyser on top. */
public final class ChlorineGeyserFeature extends Feature<NoneFeatureConfiguration> {

    public ChlorineGeyserFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        BlockPos top = origin.below();
        if (!level.getBlockState(top).is(Blocks.GRASS_BLOCK)) return false;

        RandomSource random = context.random();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 0; dy <= 5; dy++) {
                    BlockPos pos = top.offset(dx, -dy, dz);
                    BlockState state;
                    if (dy == 0 && dx == 0 && dz == 0) {
                        state = ModBlocks.GEYSIR_CHLORINE.get().defaultBlockState();
                    } else if (dy == 0) {
                        state = random.nextInt(5) == 0
                            ? Blocks.GRAVEL.defaultBlockState()
                            : Blocks.GRASS_BLOCK.defaultBlockState();
                    } else if (dy <= 3) {
                        state = random.nextInt(6) == 0
                            ? Blocks.GRAVEL.defaultBlockState()
                            : Blocks.STONE.defaultBlockState();
                    } else {
                        state = Blocks.STONE.defaultBlockState();
                    }
                    level.setBlock(pos, state, 2);
                }
            }
        }
        return true;
    }
}
