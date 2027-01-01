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

/**
 * Old {@code MapGenBedrockOil} reservoir blob and its surface-damage pass.
 *
 * <p>The old generator wrote a small diamond around y=0: {@code |dx| + |dy| + |dz| <= 6},
 * {@code dx/dz} within 5 and {@code dy} 0..4, replacing stone or bedrock. 1.20.1 keeps the same
 * shape at {@link net.minecraft.world.level.Level#getMinBuildHeight()} so fracking towers reach
 * it. A plain {@code minecraft:ore} feature is not enough here: its air-exposure/height rules
 * reject the bottom bedrock layer and it cannot express the old diamond.
 *
 * <p>1098 restores the old surface damage: 50 Gaussian spots (width 5) clipped to the generating
 * chunk inspect the top solid layer and up to two blocks below it, turning grass/dirt into oily or
 * dead dirt (10% oily) with rare mutant flowers / dead plants above, sand into oily sand, red sand
 * into red oily sand and stone into cracked stone. The old pass ran before decoration, which is
 * the same relative order as the {@code underground_ores} feature step.
 */
public final class BedrockOilFeature extends Feature<NoneFeatureConfiguration> {

    private static final int HORIZONTAL = 5;
    private static final int HEIGHT = 4;
    private static final int DIAMOND = 6;
    private static final int SURFACE_SPOT_COUNT = 50;
    private static final double SURFACE_SPOT_WIDTH = 5.0D;
    /** Old {@code EnumFlowerType.CD0.ordinal()}. */
    private static final int FLOWER_CD0_VARIANT = 4;
    /** Old {@code EnumDeadPlantType.values().length}. */
    private static final int DEAD_PLANT_VARIANTS = 5;

    public BedrockOilFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        BlockState ore = ModBlocks.ORES.get("ore_bedrock_oil").get().defaultBlockState();
        boolean placed = false;

        for (int dx = -HORIZONTAL; dx <= HORIZONTAL; dx++) {
            for (int dz = -HORIZONTAL; dz <= HORIZONTAL; dz++) {
                for (int dy = 0; dy <= HEIGHT; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + dy > DIAMOND) continue;
                    BlockPos pos = origin.offset(dx, dy, dz);
                    BlockState current = level.getBlockState(pos);
                    if (current.is(Blocks.BEDROCK) || current.is(Blocks.STONE)
                        || current.is(Blocks.DEEPSLATE)) {
                        level.setBlock(pos, ore, 2);
                        placed = true;
                    }
                }
            }
        }
        if (placed) surfaceDamage(context);
        return placed;
    }

    /**
     * Old {@code MapGenBedrockOil} surface pass. Each spot is a Gaussian sample around the
     * deposit origin, kept inside the generating chunk like the old chunk-buffer loop.
     */
    private static void surfaceDamage(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        int chunkMinX = origin.getX() & ~15;
        int chunkMinZ = origin.getZ() & ~15;
        int chunkMaxX = chunkMinX + 15;
        int chunkMaxZ = chunkMinZ + 15;
        int topY = level.getMaxBuildHeight() - 1;
        int groundFloor = level.getMinBuildHeight() + 2;
        BlockState sandDirty = ModBlocks.LEGACY_BLOCKS.get("sand_dirty").get()
            .defaultBlockState();
        BlockState sandDirtyRed = ModBlocks.LEGACY_BLOCKS.get("sand_dirty_red").get()
            .defaultBlockState();
        BlockState stoneCracked = ModBlocks.LEGACY_BLOCKS.get("stone_cracked").get()
            .defaultBlockState();
        BlockState oreOilSand = ModBlocks.ORES.get("ore_oil_sand").get().defaultBlockState();

        for (int i = 0; i < SURFACE_SPOT_COUNT; i++) {
            int rx = origin.getX() + (int) (random.nextGaussian() * SURFACE_SPOT_WIDTH);
            int rz = origin.getZ() + (int) (random.nextGaussian() * SURFACE_SPOT_WIDTH);
            if (rx < chunkMinX || rx > chunkMaxX || rz < chunkMinZ || rz > chunkMaxZ) {
                continue;
            }

            int groundY = topSolidY(level, rx, topY, groundFloor, rz);
            if (groundY == Integer.MIN_VALUE) continue;

            // Old offsets: found opaque cube +1, 0, -1, -2 (above to two below).
            for (int y = groundY + 1; y >= groundY - 2; y--) {
                BlockPos pos = new BlockPos(rx, y, rz);
                BlockState state = level.getBlockState(pos);
                if (isSurfaceDirt(state)) {
                    convertDirt(level, random, pos, y == groundY);
                    break;
                }
                if (state.is(Blocks.RED_SAND)) {
                    level.setBlock(pos, sandDirtyRed, 2);
                    break;
                }
                if (state.is(Blocks.SAND) || state.is(oreOilSand.getBlock())) {
                    level.setBlock(pos, sandDirty, 2);
                    break;
                }
                if (state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE)) {
                    level.setBlock(pos, stoneCracked, 2);
                    break;
                }
            }
        }
    }

    private static int topSolidY(WorldGenLevel level, int x, int topY, int floorY, int z) {
        for (int y = topY; y >= floorY; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (level.getBlockState(pos).isSolidRender(level, pos)) return y;
        }
        return Integer.MIN_VALUE;
    }

    /** Old grass/dirt check, extended to the 1.20 dirt surface variants. */
    private static boolean isSurfaceDirt(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
            || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL)
            || state.is(Blocks.ROOTED_DIRT);
    }

    private static void convertDirt(WorldGenLevel level, RandomSource random, BlockPos pos,
                                    boolean topLayer) {
        BlockState oily = org.ffp.hbm1201nuclear.common.init.ModBlocks.DIRT_OILY.get()
            .defaultBlockState();
        BlockState dead = org.ffp.hbm1201nuclear.common.init.ModBlocks.DIRT_DEAD.get()
            .defaultBlockState();
        level.setBlock(pos, random.nextInt(10) == 0 ? oily : dead, 2);
        if (!topLayer) return;

        // Old MapGenBedrockOil: 1/50 CD0 mutant flower, then 1/20 dead plant above the dirt.
        if (random.nextInt(50) == 0) {
            placePlant(level, pos.above(), org.ffp.hbm1201nuclear.common.init.ModBlocks
                .PLANT_FLOWER.get().defaultBlockState()
                .setValue(org.ffp.hbm1201nuclear.common.block.WasteVariantPlantBlock.VARIANT,
                    FLOWER_CD0_VARIANT));
        }
        if (random.nextInt(20) == 0) {
            placePlant(level, pos.above(), org.ffp.hbm1201nuclear.common.init.ModBlocks
                .PLANT_DEAD.get().defaultBlockState()
                .setValue(org.ffp.hbm1201nuclear.common.block.WasteVariantPlantBlock.VARIANT,
                    random.nextInt(DEAD_PLANT_VARIANTS)));
        }
    }

    private static void placePlant(WorldGenLevel level, BlockPos pos, BlockState plant) {
        BlockState current = level.getBlockState(pos);
        if (current.isAir() || current.canBeReplaced()) {
            level.setBlock(pos, plant, 2);
        }
    }
}
