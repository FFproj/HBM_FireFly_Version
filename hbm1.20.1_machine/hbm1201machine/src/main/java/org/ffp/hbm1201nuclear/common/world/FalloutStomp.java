package org.ffp.hbm1201nuclear.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * The community edition {@code EntityFalloutRain#stomp}: the per-column terrain rewrite left by
 * the fallout pass.
 *
 * <p>Distances are given as a fraction of the fallout radius {@code scale} (the old
 * {@code setScale(i, craterRadius)}):</p>
 * <ul>
 *   <li>{@code s0 = 0.8} — wood/planks and most surface changes; beyond it every column is only
 *       processed with the old {@code 0.05 + 5 * s0/dist - 4} chance;</li>
 *   <li>{@code s1 = 0.75} — leaves and the sellafite ring;</li>
 *   <li>{@code s2 = 0.55} — surface fires;</li>
 *   <li>{@code s3..s6 = 0.25 / 0.15 / 0.08 / 0.05} — the depth bands of the sellafite crater
 *       ({@code sellafield_0..4/core}), one ring per threshold.</li>
 * </ul>
 *
 * <p>Only the first {@code maxStoneDepth + 1} solid layers below the first rock layer are touched;
 * inside each band the surface layer is the hottest sellafite and the deepest one is slaked, just
 * like the old inline table.</p>
 */
public final class FalloutStomp {

    private FalloutStomp() {}

    /** Old {@code stomp(pos, dist)} for one column, without the collapse pass. */
    public static void stompColumn(ServerLevel level, int x, int z, double dist, double scale) {
        stompColumn(level, x, z, dist, scale, 0);
    }

    /**
     * Old {@code stomp(pos, dist)} plus {@code letFall}. {@code craterRadius} is the old
     * {@code fallingRadius} (blast radius + 4 in the community edition); 0 disables the collapse.
     */
    public static void stompColumn(ServerLevel level, int x, int z, double dist, double scale,
                                   int craterRadius) {
        double s0 = 0.8D * scale;
        double s1 = 0.75D * scale;
        double s2 = 0.55D * scale;
        double s3 = 0.25D * scale;
        double s4 = 0.15D * scale;
        double s5 = 0.08D * scale;
        double s6 = 0.05D * scale;

        // Old outer falloff: beyond 80% of the radius the column is skipped unless it rolls below
        // 0.05 + 5 * s0/dist - 4 (100% at s0, 5% at the fallout edge).
        if (dist > s0) {
            double chance = 0.05D + 5.0D * (s0 / dist) - 4.0D;
            if (level.random.nextFloat() > chance) return;
        }

        int maxStoneDepth = maxStoneDepth(dist, s1, s2, s3, s4, s5, s6);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int minY = level.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean reachedStone = false;
        int stoneDepth = 0;
        boolean firstSolid = true;
        int contactHeight = Integer.MAX_VALUE;
        int lastGapHeight = 0;
        boolean gapFound = false;

        for (int y = top; y >= minY; y--) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            boolean lastReachedStone = reachedStone;

            if (state.isAir() || state.liquid()) {
                reachedStone = false;
                if (contactHeight != Integer.MAX_VALUE && y < contactHeight) {
                    gapFound = true;
                    lastGapHeight = y;
                }
                continue;
            }
            if (contactHeight == Integer.MAX_VALUE && state.canOcclude()) {
                contactHeight = Math.min(y + 1, level.getMaxBuildHeight() - 1);
            }
            if (reachedStone) {
                stoneDepth++;
            } else {
                reachedStone = isRockLayer(state);
            }
            if (reachedStone && stoneDepth > maxStoneDepth) break;

            if (firstSolid) {
                firstSolid = false;
                maybeFallout(level, pos, dist, scale);
            }

            // Old: flammable surfaces within 55% of the radius catch fire.
            if (dist < s2 && state.isFlammable(level, pos, Direction.UP)
                && level.getBlockState(pos.above()).isAir()) {
                level.setBlock(pos.above(), Blocks.FIRE.defaultBlockState(), 3);
            }

            if (!NuclearConfig.falloutConvert) return;

            convert(level, pos, state, dist, scale, stoneDepth, maxStoneDepth, reachedStone,
                lastReachedStone, s0, s1, s2, s3, s4, s5, s6);
        }

        // Old: unsupported blocks above a shallow gap fall down inside the crater.
        if (craterRadius > 0 && dist < craterRadius && gapFound
            && NuclearConfig.falloutCollapse >= 1
            && (NuclearConfig.falloutCollapse >= 100
                || level.random.nextInt(100) < NuclearConfig.falloutCollapse)) {
            collapse(level, x, z, lastGapHeight, contactHeight);
        }
    }

    /** Old {@code letFall}: pack the non-replaceable blocks above the gap down into it. */
    private static void collapse(ServerLevel level, int x, int z, int lastGapHeight,
                                 int contactHeight) {
        int bottom = lastGapHeight;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos gap = new BlockPos.MutableBlockPos();
        for (int y = lastGapHeight; y <= contactHeight; y++) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.canBeReplaced()) continue;
            double hardness = state.getDestroySpeed(level, pos);
            if (hardness >= 0.0D && hardness < 50.0D && y != bottom) {
                gap.set(x, bottom, z);
                level.setBlock(gap, state, 3);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
            bottom++;
        }
    }

    /** Old depth band: the first rock layer at {@code dist} is depth 0. */
    public static int maxStoneDepth(double dist, double s1, double s2, double s3, double s4,
                                    double s5, double s6) {
        if (dist > s1) return 0;
        if (dist > s2) return 1;
        if (dist > s3) return 2;
        if (dist > s4) return 3;
        if (dist > s5) return 4;
        if (dist > s6) return 5;
        return 6;
    }

    private static void convert(ServerLevel level, BlockPos pos, BlockState state, double dist,
                                double scale, int stoneDepth, int maxStoneDepth,
                                boolean reachedStone, boolean lastReachedStone,
                                double s0, double s1, double s2, double s3, double s4,
                                double s5, double s6) {
        Block block = state.getBlock();

        Block bedrock = FalloutRules.bedrockTarget(state);
        if (bedrock != null) {
            set(level, pos, bedrock);
            return;
        }

        // Old FalloutConfigJSON ore table: coal/lignite/beryllium/uranium/diamond.
        Block oreTarget = FalloutRules.oreTarget(state, level.random);
        if (oreTarget != null) {
            set(level, pos, oreTarget);
            return;
        }

        // Old: the first rock layer being an ore leaves a toxic deposit (here sellafield_1).
        if (isOre(state) && reachedStone && !lastReachedStone && dist < s1) {
            set(level, pos, ModBlocks.SELLAFIELD_1.get());
            return;
        }

        // 1.20 stone families the old table never saw: deepslate/tuff get a short
        // scorched -> contaminated -> sellafite progression.
        Block transition = FalloutRules.transitionStone(state, dist, scale);
        if (transition != null) {
            set(level, pos, transition);
            return;
        }

        if (isStone(state)) {
            set(level, pos, sellafiteFor(dist, stoneDepth, maxStoneDepth, s1, s2, s3, s4, s5, s6));
            return;
        }

        if (block == Blocks.GRASS_BLOCK || block == Blocks.DIRT || block == Blocks.COARSE_DIRT
            || block == Blocks.ROOTED_DIRT || block == Blocks.DIRT_PATH
            || block == Blocks.FARMLAND) {
            set(level, pos, ModBlocks.WASTE_EARTH.get());
        } else if (block == Blocks.MYCELIUM || block == Blocks.PODZOL) {
            set(level, pos, ModBlocks.WASTE_MYCELIUM.get());
        } else if (block == Blocks.SAND || block == Blocks.RED_SAND) {
            Block sand = FalloutRules.sandTarget(state, dist, scale, level.random);
            if (sand != null) set(level, pos, sand);
        } else if (block == Blocks.CLAY) {
            set(level, pos, Blocks.TERRACOTTA);
        } else if (FalloutRules.snowIceTarget(state) != null) {
            set(level, pos, FalloutRules.snowIceTarget(state));
        } else if (state.is(BlockTags.LEAVES)) {
            if (dist < s1) {
                level.removeBlock(pos, false);
            } else {
                set(level, pos, ModBlocks.WASTE_LEAVES.get());
            }
        } else if (state.is(BlockTags.LOGS)) {
            if (dist < s0) {
                BlockState waste = ModBlocks.WASTE_LOG.get().defaultBlockState();
                if (state.hasProperty(RotatedPillarBlock.AXIS)) {
                    waste = waste.setValue(RotatedPillarBlock.AXIS,
                        state.getValue(RotatedPillarBlock.AXIS));
                }
                level.setBlock(pos, waste, 2);
            }
        } else if (state.is(BlockTags.PLANKS)) {
            if (dist < s0) {
                set(level, pos, ModBlocks.WASTE_PLANKS.get());
            }
        } else if (state.is(Blocks.VINE) || block instanceof BushBlock) {
            if (dist < s1) {
                level.removeBlock(pos, false);
            }
        } else if (block == ModBlocks.SELLAFIELD_4.get()) {
            set(level, pos, ModBlocks.SELLAFIELD_CORE.get());
        } else if (block == ModBlocks.SELLAFIELD_3.get()) {
            set(level, pos, ModBlocks.SELLAFIELD_4.get());
        } else if (block == ModBlocks.SELLAFIELD_2.get()) {
            set(level, pos, ModBlocks.SELLAFIELD_3.get());
        } else if (block == ModBlocks.SELLAFIELD_1.get()) {
            set(level, pos, ModBlocks.SELLAFIELD_2.get());
        } else if (block == ModBlocks.SELLAFIELD_0.get()) {
            set(level, pos, ModBlocks.SELLAFIELD_1.get());
        } else if (block == ModBlocks.SELLAFIELD_SLAKED.get()) {
            set(level, pos, ModBlocks.SELLAFIELD_0.get());
        }
    }

    /** Old nested band test, rewritten as a flat chain (same result). */
    private static Block sellafiteFor(double dist, int depth, int max, double s1, double s2,
                                      double s3, double s4, double s5, double s6) {
        if (dist > s1 || depth == max) return ModBlocks.SELLAFIELD_SLAKED.get();
        if (dist > s2 || depth == max - 1) return ModBlocks.SELLAFIELD_0.get();
        if (dist > s3 || depth == max - 2) return ModBlocks.SELLAFIELD_1.get();
        if (dist > s4 || depth == max - 3) return ModBlocks.SELLAFIELD_2.get();
        if (dist > s5 || depth == max - 4) return ModBlocks.SELLAFIELD_3.get();
        if (dist > s6 || depth == max - 5) return ModBlocks.SELLAFIELD_4.get();
        return ModBlocks.SELLAFIELD_CORE.get();
    }

    /** Old chance {@code 0.1 - (percent/100 - 0.7)^2}, placed above the first solid block. */
    private static void maybeFallout(ServerLevel level, BlockPos pos, double dist, double scale) {
        double chance = 0.1D - Math.pow(dist * 100.0D / scale / 100.0D - 0.7D, 2.0D);
        if (chance <= 0.0D || level.random.nextDouble() >= chance) return;
        BlockPos above = pos.above();
        BlockState fallout = ModBlocks.BLOCK_FALLOUT.get().defaultBlockState();
        BlockState target = level.getBlockState(above);
        if ((target.isAir() || target.canBeReplaced()) && !target.liquid()
            && fallout.canSurvive(level, above)) {
            level.setBlock(above, fallout, 3);
        }
    }

    /** Old {@code Material.rock}: stone, deepslate variants and ores. */
    private static boolean isRockLayer(BlockState state) {
        return isStone(state) || isOre(state);
    }

    private static boolean isStone(BlockState state) {
        // Deepslate/tuff/calcite/mud are not in STONE_ORE_REPLACEABLES; the shared rule knows
        // every 1.20 stone family.
        return FalloutRules.isRockLike(state);
    }

    private static boolean isOre(BlockState state) {
        if (state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES)
            || state.is(BlockTags.COPPER_ORES) || state.is(BlockTags.GOLD_ORES)
            || state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
            || state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES)) {
            return true;
        }
        var id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null) return false;
        String path = id.getPath();
        return path.startsWith("ore_") || path.endsWith("_ore");
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), 2);
    }
}
