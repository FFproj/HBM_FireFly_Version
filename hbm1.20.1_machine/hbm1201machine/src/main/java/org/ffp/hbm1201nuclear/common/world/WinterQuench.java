package org.ffp.hbm1201nuclear.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

import java.util.HashMap;
import java.util.Map;

/**
 * Nuclear-winter quench: the second detonation that promotes a crater chunk to a winter tier
 * puts out every fire and slakes the molten terrain in that chunk.
 *
 * <p>The old version had no winter transition, so the mapping is mine:</p>
 * <ul>
 *   <li>{@code sellafield_core/_4/_3/_2/_1/_0} → {@code sellafield_slaked}
 *       (the same end state as the old random-tick cooling chain);</li>
 *   <li>{@code scorched_deepslate} / {@code waste_deepslate} → {@code waste_tuff}
 *       (hot/molten → slaked);</li>
 *   <li>{@code block_corium} → {@code block_corium_cobble};</li>
 *   <li>molten ores → their normal (cooled) ore block; the sellafield-only radgem has no
 *       normal counterpart and stays;</li>
 *   <li>fire / soul fire removed, {@code burning_earth} → {@code impact_dirt};</li>
 *   <li>surface grass → dirt, bushes/leaves removed (old {@code ImpactWorldHandler.die}).</li>
 * </ul>
 *
 * <p>Cost: every section is rejected by one palette predicate check
 * ({@link LevelChunkSection#maybeHas}) unless it actually contains a target, so an ordinary
 * chunk costs 24 palette checks. Only molten-heavy sections are scanned block by block, and the
 * pass runs once per chunk on the second detonation.</p>
 */
public final class WinterQuench {

    private static final Map<Block, BlockState> REPLACEMENTS = buildReplacements();

    private WinterQuench() {}

    public static boolean needsQuench(BlockState state) {
        if (state.isAir()) return false;
        return state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)
            || state.is(ModBlocks.BURNING_EARTH.get())
            || REPLACEMENTS.containsKey(state.getBlock());
    }

    /** Quenches one chunk; called by the fallout pass when a cell is promoted to winter. */
    public static void quenchChunk(ServerLevel level, LevelChunk chunk) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        int minY = chunk.getMinBuildHeight();

        for (int index = 0; index < chunk.getSectionsCount(); index++) {
            LevelChunkSection section = chunk.getSection(index);
            if (section.hasOnlyAir() || !section.maybeHas(WinterQuench::needsQuench)) continue;
            int baseY = minY + (index << 4);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (!needsQuench(state)) continue;
                        pos.set(minX + x, baseY + y, minZ + z);
                        if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
                            level.removeBlock(pos, false);
                        } else if (state.is(ModBlocks.BURNING_EARTH.get())) {
                            level.setBlock(pos,
                                ModBlocks.IMPACT_DIRT.get().defaultBlockState(), 2);
                        } else {
                            BlockState cooled = REPLACEMENTS.get(state.getBlock());
                            if (cooled != null) {
                                // Flag 2 only: a bulk pass must not cascade neighbour updates.
                                level.setBlock(pos, cooled, 2);
                            }
                        }
                    }
                }
            }
        }

        quenchVegetation(level, chunk);

        AABB bounds = new AABB(minX, level.getMinBuildHeight(), minZ,
            minX + 16, level.getMaxBuildHeight(), minZ + 16);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, bounds)) {
            if (entity.isOnFire()) {
                entity.clearFire();
            }
        }
    }

    /**
     * Old {@code ImpactWorldHandler.die}: surface grass turns to dirt and bushes/leaves are
     * removed. The port does it once when the chunk enters winter instead of every dust tick.
     */
    private static void quenchVegetation(ServerLevel level, LevelChunk chunk) {
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        int minY = level.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int bx = minX + x;
                int bz = minZ + z;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz);
                for (int y = top - 1; y >= top - 6 && y >= minY; y--) {
                    pos.set(bx, y, bz);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.GRASS_BLOCK)) {
                        level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
                    } else if (state.is(BlockTags.LEAVES)
                        || state.getBlock() instanceof BushBlock) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static Map<Block, BlockState> buildReplacements() {
        Map<Block, BlockState> map = new HashMap<>();
        put(map, ModBlocks.SELLAFIELD_CORE.get(), ModBlocks.SELLAFIELD_SLAKED.get());
        put(map, ModBlocks.SELLAFIELD_4.get(), ModBlocks.SELLAFIELD_SLAKED.get());
        put(map, ModBlocks.SELLAFIELD_3.get(), ModBlocks.SELLAFIELD_SLAKED.get());
        put(map, ModBlocks.SELLAFIELD_2.get(), ModBlocks.SELLAFIELD_SLAKED.get());
        put(map, ModBlocks.SELLAFIELD_1.get(), ModBlocks.SELLAFIELD_SLAKED.get());
        put(map, ModBlocks.SELLAFIELD_0.get(), ModBlocks.SELLAFIELD_SLAKED.get());
        put(map, ModBlocks.SCORCHED_DEEPSLATE.get(), ModBlocks.WASTE_TUFF.get());
        put(map, ModBlocks.WASTE_DEEPSLATE.get(), ModBlocks.WASTE_TUFF.get());
        put(map, ModBlocks.BLOCK_CORIUM.get(), ModBlocks.BLOCK_CORIUM_COBBLE.get());

        for (Map.Entry<String, net.minecraftforge.registries.RegistryObject<Block>> entry
            : ModBlocks.SELLAFIELD_ORES.entrySet()) {
            Block normal = normalOre(entry.getKey());
            if (normal != null) {
                put(map, entry.getValue().get(), normal);
            }
        }
        Block scorchedUranium = resourceOre("ore_uranium_scorched");
        if (scorchedUranium != null) {
            put(map, ModBlocks.ORE_SELLAFIELD_URANIUM_SCORCHED.get(), scorchedUranium);
        }
        return Map.copyOf(map);
    }

    private static void put(Map<Block, BlockState> map, Block from, Block to) {
        map.put(from, to.defaultBlockState());
    }

    /** The cooled counterpart of a molten ore; {@code null} keeps the block unchanged. */
    private static Block normalOre(String material) {
        // Materials whose normal ore uses a variant path or a vanilla block.
        switch (material) {
            case "diamond": return Blocks.DIAMOND_ORE;
            case "emerald": return Blocks.EMERALD_ORE;
            case "radgem": return null;
            case "coal": return resourceOre("ore_nether_coal");
            case "plutonium": return resourceOre("ore_nether_plutonium");
            case "phosphorus": return resourceOre("ore_nether_fire");
            case "iron": return resourceOre("ore_gneiss_iron");
            case "gold": return resourceOre("ore_gneiss_gold");
            case "lithium": return resourceOre("ore_gneiss_lithium");
            case "zirconium": return resourceOre("ore_depth_zirconium");
            case "borax": return resourceOre("ore_depth_borax");
            case "osmiridium": return resourceOre("ore_tektite_osmiridium");
            default: return resourceOre("ore_" + material);
        }
    }

    private static Block resourceOre(String path) {
        Block block = ForgeRegistries.BLOCKS.getValue(
            new ResourceLocation("hbm1201resource", path));
        return block == null || block == Blocks.AIR ? null : block;
    }
}
