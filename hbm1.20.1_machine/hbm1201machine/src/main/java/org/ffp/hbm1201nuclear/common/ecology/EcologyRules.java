package org.ffp.hbm1201nuclear.common.ecology;

import com.fireflytech.core.api.pollution.PollutionType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Stage thresholds and block conversion table for the pollution-driven succession.
 * This is deliberately conservative: only natural surface blocks are converted, and block
 * entities/containers are left alone.
 */
public final class EcologyRules {

    private EcologyRules() {}

    /** Weighted severity used for stage thresholds. */
    public static float severity(float[] values) {
        return Math.max(values[PollutionType.POISON.ordinal()],
            Math.max(values[PollutionType.FALLOUT.ordinal()] * 1.2F,
                Math.max(values[PollutionType.HEAVYMETAL.ordinal()] * 0.8F,
                    values[PollutionType.SOOT.ordinal()] * 0.5F)));
    }

    /** Target stage with a 30% hysteresis band when demoting. */
    public static EcologyStage targetStage(float[] values, EcologyStage current) {
        float severity = severity(values);
        int target = severity >= 60.0F ? 4
            : severity >= 30.0F ? 3
            : severity >= 15.0F ? 2
            : severity >= 5.0F ? 1 : 0;

        int currentOrdinal = current.ordinal();
        if (target < currentOrdinal) {
            float demote = switch (currentOrdinal) {
                case 1 -> 5.0F;
                case 2 -> 15.0F;
                case 3 -> 30.0F;
                case 4 -> 60.0F;
                default -> 0.0F;
            };
            if (severity >= demote * 0.7F) return current;
        }
        return EcologyStage.byOrdinal(target);
    }

    /** Apply one stage conversion at a surface position. Returns true when the block changed. */
    public static boolean convertColumn(ServerLevel level, BlockPos pos, EcologyStage stage) {
        if (stage == EcologyStage.HEALTHY) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || level.getBlockEntity(pos) != null) return false;

        BlockState target = targetFor(state, stage, level.random);
        if (target == null || target == state) return false;
        level.setBlock(pos, target, 2);
        return true;
    }

    // ------------------------------------------------------------------ radiation branch

    /** Whether a block participates in the radiation-driven crystal/sculk branch. */
    public static boolean isRadiationTarget(BlockState state) {
        return state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.BUDDING_AMETHYST)
            || state.is(Blocks.AMETHYST_CLUSTER) || state.is(Blocks.LARGE_AMETHYST_BUD)
            || state.is(Blocks.MEDIUM_AMETHYST_BUD) || state.is(Blocks.SMALL_AMETHYST_BUD)
            || state.is(ModBlocks.WASTE_AMETHYST_BLOCK.get())
            || state.is(ModBlocks.BUDDING_WASTE_AMETHYST.get())
            || state.is(ModBlocks.WASTE_AMETHYST_CLUSTER.get())
            || state.is(Blocks.CALCITE) || state.is(Blocks.SCULK)
            || state.is(Blocks.SCULK_VEIN) || state.is(Blocks.SCULK_CATALYST)
            || state.is(ModBlocks.WASTE_CALCITE.get())
            || state.is(ModBlocks.WASTE_LIMESTONE.get())
            || state.is(org.ffp.hbm1201resource.common.init.ModBlocks.LIMESTONE.get());
    }

    /**
     * Convert one block for the radiation branch. Field is the chunk's RAD/s; 10 is the
     * contamination threshold, 50 promotes waste crystals to radiant.
     */
    public static boolean convertRadiation(ServerLevel level, BlockPos pos, double field) {
        if (field < 10.0D) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || level.getBlockEntity(pos) != null) return false;

        BlockState target = radiationTarget(state, field >= 50.0D);
        if (target == null || target == state) return false;
        level.setBlock(pos, target, 2);
        return true;
    }

    private static BlockState radiationTarget(BlockState state, boolean radiant) {
        if (state.is(Blocks.AMETHYST_BLOCK)) {
            return (radiant ? ModBlocks.RADIANT_AMETHYST_BLOCK : ModBlocks.WASTE_AMETHYST_BLOCK)
                .get().defaultBlockState();
        }
        if (state.is(Blocks.BUDDING_AMETHYST)) {
            return (radiant ? ModBlocks.BUDDING_RADIANT_AMETHYST
                : ModBlocks.BUDDING_WASTE_AMETHYST).get().defaultBlockState();
        }
        if (state.is(Blocks.AMETHYST_CLUSTER) || state.is(Blocks.LARGE_AMETHYST_BUD)
            || state.is(Blocks.MEDIUM_AMETHYST_BUD) || state.is(Blocks.SMALL_AMETHYST_BUD)) {
            return (radiant ? ModBlocks.RADIANT_AMETHYST_CLUSTER
                : ModBlocks.WASTE_AMETHYST_CLUSTER).get().defaultBlockState();
        }
        if (state.is(ModBlocks.WASTE_AMETHYST_BLOCK.get())) {
            return radiant ? ModBlocks.RADIANT_AMETHYST_BLOCK.get().defaultBlockState() : null;
        }
        if (state.is(ModBlocks.BUDDING_WASTE_AMETHYST.get())) {
            return radiant ? ModBlocks.BUDDING_RADIANT_AMETHYST.get().defaultBlockState() : null;
        }
        if (state.is(ModBlocks.WASTE_AMETHYST_CLUSTER.get())) {
            return radiant ? ModBlocks.RADIANT_AMETHYST_CLUSTER.get().defaultBlockState() : null;
        }
        if (state.is(Blocks.CALCITE)) {
            return ModBlocks.WASTE_CALCITE.get().defaultBlockState();
        }
        if (state.is(org.ffp.hbm1201resource.common.init.ModBlocks.LIMESTONE.get())) {
            return ModBlocks.WASTE_LIMESTONE.get().defaultBlockState();
        }
        if (radiant && state.is(ModBlocks.WASTE_CALCITE.get())) {
            return ModBlocks.SCORCHED_CALCITE.get().defaultBlockState();
        }
        if (radiant && state.is(ModBlocks.WASTE_LIMESTONE.get())) {
            return ModBlocks.SCORCHED_LIMESTONE.get().defaultBlockState();
        }
        if (state.is(Blocks.SCULK)) {
            return ModBlocks.IRRADIATED_SCULK.get().defaultBlockState();
        }
        if (state.is(Blocks.SCULK_CATALYST)) {
            return ModBlocks.IRRADIATED_SCULK_CATALYST.get().defaultBlockState();
        }
        if (state.is(Blocks.SCULK_VEIN)) {
            return copyVeinState(state, ModBlocks.IRRADIATED_SCULK_VEIN.get().defaultBlockState());
        }
        return null;
    }

    private static BlockState copyVeinState(BlockState from, BlockState to) {
        for (Direction direction : Direction.values()) {
            BooleanProperty property = MultifaceBlock.getFaceProperty(direction);
            if (property != null && from.hasProperty(property) && to.hasProperty(property)) {
                to = to.setValue(property, from.getValue(property));
            }
        }
        if (from.hasProperty(BlockStateProperties.WATERLOGGED)
            && to.hasProperty(BlockStateProperties.WATERLOGGED)) {
            to = to.setValue(BlockStateProperties.WATERLOGGED,
                from.getValue(BlockStateProperties.WATERLOGGED));
        }
        return to;
    }

    private static BlockState carbonateTarget(BlockState state) {
        if (state.is(Blocks.CALCITE)) return ModBlocks.WASTE_CALCITE.get().defaultBlockState();
        if (state.is(org.ffp.hbm1201resource.common.init.ModBlocks.LIMESTONE.get())) {
            return ModBlocks.WASTE_LIMESTONE.get().defaultBlockState();
        }
        return null;
    }

    private static BlockState targetFor(BlockState state, EcologyStage stage, RandomSource random) {
        BlockState carbonate = carbonateTarget(state);
        boolean soil = state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
            || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)
            || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
            || state.is(ModBlocks.DIRT_DEAD.get()) || state.is(ModBlocks.DIRT_OILY.get());
        boolean plant = state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS)
            || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.LEAVES)
            || state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS)
            || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)
            || state.is(ModBlocks.PLANT_DEAD.get()) || state.is(ModBlocks.PLANT_FLOWER.get())
            || state.is(ModBlocks.PLANT_TALL.get()) || state.is(ModBlocks.PLANT_REEDS.get());

        return switch (stage) {
            case WITHERED -> {
                if (soil) yield ModBlocks.DIRT_DEAD.get().defaultBlockState();
                if (state.is(BlockTags.LEAVES)) yield ModBlocks.WASTE_LEAVES.get().defaultBlockState();
                if (plant) yield ModBlocks.PLANT_DEAD.get().defaultBlockState();
                yield null;
            }
            case MYCELIUM -> {
                if (carbonate != null) yield carbonate;
                if (soil) {
                    yield random.nextInt(100) < 35
                        ? ModBlocks.WASTE_MYCELIUM.get().defaultBlockState()
                        : ModBlocks.WASTE_EARTH.get().defaultBlockState();
                }
                yield null;
            }
            case FUNGUS -> {
                if (carbonate != null) yield carbonate;
                if (soil || state.is(ModBlocks.WASTE_EARTH.get())) {
                    yield random.nextInt(100) < 45
                        ? ModBlocks.WASTE_MYCELIUM.get().defaultBlockState()
                        : ModBlocks.WASTE_EARTH.get().defaultBlockState();
                }
                if (plant) yield ModBlocks.PLANT_DEAD.get().defaultBlockState();
                yield null;
            }
            case GLASS -> {
                if (soil || state.is(ModBlocks.WASTE_EARTH.get())
                    || state.is(ModBlocks.WASTE_MYCELIUM.get())) {
                    yield random.nextInt(100) < 15
                        ? ModBlocks.TRINITITE_GLASS.get().defaultBlockState()
                        : ModBlocks.WASTE_TRINITITE.get().defaultBlockState();
                }
                if (plant) yield Blocks.AIR.defaultBlockState();
                yield null;
            }
            case HEALTHY -> null;
        };
    }
}
