package org.ffp.hbm1201machine.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Approximate No Man's Land surface patch: a rare circular patch of waste earth, impact dirt
 * and trinitite. A true NML biome needs a biome-source injection dependency (TerraBlender),
 * which is deliberately out of scope for now.
 */
public final class NmlSurfaceFeature extends Feature<NoneFeatureConfiguration> {

    public NmlSurfaceFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        int radius = 8 + random.nextInt(5);
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight() - 1;
        boolean placed = false;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                if (y < minY || y > maxY) continue;
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (!isNaturalGround(state)) continue;

                double dist = Math.sqrt(dx * dx + dz * dz);
                BlockState target;
                if (dist < radius * 0.35D && random.nextInt(5) == 0) {
                    target = ModBlocks.WASTE_TRINITITE.get().defaultBlockState();
                } else if (random.nextInt(10) < 7) {
                    target = ModBlocks.WASTE_EARTH.get().defaultBlockState();
                } else {
                    target = ModBlocks.IMPACT_DIRT.get().defaultBlockState();
                }
                level.setBlock(pos, target, 2);
                placed = true;

                BlockPos above = pos.above();
                BlockState aboveState = level.getBlockState(above);
                if (aboveState.is(Blocks.GRASS) || aboveState.is(Blocks.TALL_GRASS)
                    || aboveState.is(Blocks.FERN) || aboveState.is(Blocks.LARGE_FERN)
                    || aboveState.is(Blocks.DEAD_BUSH) || aboveState.is(Blocks.POPPY)
                    || aboveState.is(Blocks.DANDELION)) {
                    level.setBlock(above, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        return placed;
    }

    private static boolean isNaturalGround(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
            || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)
            || state.is(Blocks.PODZOL) || state.is(Blocks.SAND)
            || state.is(Blocks.RED_SAND) || state.is(Blocks.STONE);
    }
}
