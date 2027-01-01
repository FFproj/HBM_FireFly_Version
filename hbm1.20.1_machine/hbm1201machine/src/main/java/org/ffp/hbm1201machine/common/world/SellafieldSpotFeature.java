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
 * Old {@code WorldGenSurfaceSpot} from {@code BiomeDecoratorNoMansLand}: small sellafite scald
 * spots on the surface. Two spots per chunk in the No Man's Land biome, with a trinitite rim.
 */
public final class SellafieldSpotFeature extends Feature<NoneFeatureConfiguration> {

    public SellafieldSpotFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        int radius = 2 + random.nextInt(3);
        boolean placed = false;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int dist2 = dx * dx + dz * dz;
                if (dist2 > radius * radius) continue;
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (!isNaturalGround(state)) continue;

                BlockState target;
                if (dist2 > (radius - 1) * (radius - 1) && random.nextBoolean()) {
                    target = ModBlocks.WASTE_TRINITITE.get().defaultBlockState();
                } else {
                    target = ModBlocks.SELLAFIELD_SLAKED.get().defaultBlockState();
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
            || state.is(Blocks.RED_SAND) || state.is(Blocks.STONE)
            || state.is(ModBlocks.WASTE_EARTH.get()) || state.is(ModBlocks.IMPACT_DIRT.get());
    }
}
