package org.ffp.hbm1201machine.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Simplified old meteor impact: a small rubble crater of meteor blocks instead of a falling
 * entity. The real falling meteor/entity and 38 meteor types are still future work.
 */
public final class MeteorImpactFeature extends Feature<NoneFeatureConfiguration> {

    public MeteorImpactFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        int radius = 3 + random.nextInt(3);
        BlockPos center = origin.below(radius / 2);

        BlockState meteor = ModBlocks.METEOR_BLOCKS.get("block_meteor").get().defaultBlockState();
        BlockState cobble = ModBlocks.METEOR_BLOCKS.get("block_meteor_cobble").get().defaultBlockState();
        BlockState broken = ModBlocks.METEOR_BLOCKS.get("block_meteor_broken").get().defaultBlockState();
        BlockState molten = ModBlocks.METEOR_BLOCKS.get("block_meteor_molten").get().defaultBlockState();
        BlockState treasure = ModBlocks.METEOR_BLOCKS.get("block_meteor_treasure").get().defaultBlockState();

        boolean placed = false;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > radius) continue;
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (pos.getY() > origin.getY()) continue;
                    if (level.getBlockState(pos).is(Blocks.BEDROCK)) continue;

                    BlockState state;
                    if (dist <= 1.5D) {
                        state = random.nextInt(10) == 0 ? treasure : meteor;
                    } else if (dist <= radius - 1.0D) {
                        state = random.nextBoolean() ? meteor : cobble;
                    } else {
                        state = random.nextBoolean() ? cobble : broken;
                    }
                    if (dist <= 1.0D && random.nextInt(4) == 0) {
                        state = molten;
                    }
                    level.setBlock(pos, state, 2);
                    placed = true;
                }
            }
        }
        return placed;
    }
}
