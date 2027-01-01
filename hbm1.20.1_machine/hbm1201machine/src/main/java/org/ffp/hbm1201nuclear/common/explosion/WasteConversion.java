package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.world.FalloutRules;

/**
 * Old {@code ExplosionNukeGeneric.waste/wasteDest}, the terrain conversion left by a meltdown or
 * small nuke. The port keeps the subset whose blocks exist:
 * grass/mycelium/sand/clay/mossy cobble/coal ore/logs/planks/mushroom blocks and the uranium ores
 * (scorched + the 1/250 schrabidium roll). Waste blocks and ores that are not ported are skipped.
 */
public final class WasteConversion {

    /** Old {@code VersatileConfig.getSchrabOreChance()} default. */
    private static final int SCHRAB_ORE_CHANCE = 250;

    private WasteConversion() {}

    /** Old {@code waste(world, x, y, z, radius)}. */
    public static void waste(ServerLevel level, BlockPos center, int radius) {
        waste(level, center, radius, true);
    }

    /** Old {@code waste}/{@code wasteNoSchrab}: the schrabidium ore roll is optional. */
    public static void waste(ServerLevel level, BlockPos center, int radius,
                             boolean allowSchrab) {
        int r2 = radius * radius;
        int r22 = r2 / 2;
        int spread = Math.max(1, r22 / 5);
        RandomSource random = level.random;

        for (int dx = -radius; dx < radius; dx++) {
            for (int dy = -radius; dy < radius; dy++) {
                for (int dz = -radius; dz < radius; dz++) {
                    int d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 >= r22 + random.nextInt(spread)) continue;
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (level.getBlockState(pos).isAir()) continue;
                    convert(level, pos, random, Math.sqrt(d2), radius, allowSchrab);
                }
            }
        }
    }

    private static void convert(ServerLevel level, BlockPos pos, RandomSource random,
                                double dist, double scale, boolean allowSchrab) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        Block bedrock = FalloutRules.bedrockTarget(state);
        if (bedrock != null) {
            set(level, pos, bedrock);
            return;
        }
        Block oreTarget = FalloutRules.oreTarget(state, random, allowSchrab);
        if (oreTarget != null) {
            set(level, pos, oreTarget);
            return;
        }

        if (FalloutRules.isDeepslateFamily(state)) {
            set(level, pos, ModBlocks.WASTE_DEEPSLATE.get());
        } else if (FalloutRules.isTuffFamily(state)) {
            set(level, pos, ModBlocks.WASTE_TUFF.get());
        } else if (block == Blocks.GRASS_BLOCK) {
            set(level, pos, ModBlocks.WASTE_EARTH.get());
        } else if (block == Blocks.MYCELIUM) {
            set(level, pos, ModBlocks.WASTE_MYCELIUM.get());
        } else if (block == Blocks.SAND || block == Blocks.RED_SAND) {
            Block sand = FalloutRules.sandTarget(state, dist, scale, random);
            if (sand != null) set(level, pos, sand);
        } else if (block == Blocks.CLAY) {
            set(level, pos, Blocks.TERRACOTTA);
        } else if (FalloutRules.snowIceTarget(state) != null) {
            set(level, pos, FalloutRules.snowIceTarget(state));
        } else if (block == Blocks.MOSSY_COBBLESTONE) {
            set(level, pos, Blocks.COAL_ORE);
        } else if (block == Blocks.COAL_ORE) {
            int roll = random.nextInt(10);
            if (roll <= 2) set(level, pos, Blocks.DIAMOND_ORE);
            else if (roll == 9) set(level, pos, Blocks.EMERALD_ORE);
        } else if (state.is(BlockTags.LOGS)) {
            set(level, pos, ModBlocks.WASTE_LOG.get());
        } else if (state.is(BlockTags.PLANKS)) {
            set(level, pos, ModBlocks.WASTE_PLANKS.get());
        } else if (block == Blocks.BROWN_MUSHROOM_BLOCK || block == Blocks.RED_MUSHROOM_BLOCK) {
            set(level, pos, Blocks.AIR);
        } else {
            convertUraniumOre(level, pos, state, random, allowSchrab);
        }
    }

    private static void convertUraniumOre(ServerLevel level, BlockPos pos, BlockState state,
                                          RandomSource random, boolean allowSchrab) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null || !id.getNamespace().equals("hbm1201resource")) return;
        String path = id.getPath();
        if ("ore_uranium_deepslate".equals(path)) {
            // Deepslate uranium keeps the nuclear sellafield host instead of turning into the
            // stone-based ore_uranium_scorched (matches FalloutRules.oreTarget for deepslate).
            if (allowSchrab && random.nextInt(SCHRAB_ORE_CHANCE) == 1) {
                Block schrab = ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("hbm1201nuclear", "ore_sellafield_schrabidium"));
                if (schrab != null) {
                    set(level, pos, schrab);
                    return;
                }
            }
            Block scorched = ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation("hbm1201nuclear", "ore_sellafield_uranium_scorched"));
            if (scorched != null) set(level, pos, scorched);
            return;
        }
        String target;
        switch (path) {
            case "ore_uranium", "uranium_ore" ->
                target = "ore_uranium_scorched";
            case "ore_nether_uranium" -> target = "ore_nether_uranium_scorched";
            case "ore_gneiss_uranium" -> target = "ore_gneiss_uranium_scorched";
            default -> {
                return;
            }
        }
        Block scorched = ForgeRegistries.BLOCKS.getValue(
            new ResourceLocation("hbm1201resource", target));
        if (scorched == null) return;
        if (allowSchrab && random.nextInt(SCHRAB_ORE_CHANCE) == 1) {
            Block schrab = ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation("hbm1201resource", "ore_schrabidium"));
            if (schrab != null) {
                set(level, pos, schrab);
                return;
            }
        }
        set(level, pos, scorched);
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, block.defaultBlockState());
    }
}
