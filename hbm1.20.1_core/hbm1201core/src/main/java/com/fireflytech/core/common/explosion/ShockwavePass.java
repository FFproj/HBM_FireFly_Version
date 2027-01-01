package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import com.fireflytech.core.api.explosion.BlastMaterials;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.common.config.Config;

/**
 * Shockwave ring damage: between the crater radius R and the pollution ring (1.25R by default),
 * fragile blocks are removed with a distance falloff instead of being carved by the column engine.
 *
 * <p>Classification is data-driven: {@code hbm1201nuclear:shockwave_fragile} plus the optional
 * {@code shockwave_resistant} blacklist. The code only handles the ring walk and probability; an
 * addon can extend the tags without touching Java.</p>
 */
public final class ShockwavePass {

    public static final TagKey<Block> FRAGILE = BlockTags.create(
        new ResourceLocation("hbm1201nuclear", "shockwave_fragile"));
    public static final TagKey<Block> RESISTANT = BlockTags.create(
        new ResourceLocation("hbm1201nuclear", "shockwave_resistant"));

    /** How far below the surface one column is scanned for fragile blocks. */
    private static final int SCAN_DEPTH = 8;

    /** Cached tag pair from the installed materials; refreshed when the materials change. */
    private static BlastMaterials tagSource;
    private static TagKey<Block> fragileTag = FRAGILE;
    private static TagKey<Block> resistantTag = RESISTANT;

    private ShockwavePass() {}

    private static void ensureTags() {
        BlastMaterials materials = ExplosionEngine.materials();
        if (materials != tagSource) {
            tagSource = materials;
            fragileTag = materials.shockwaveFragileTag();
            resistantTag = materials.shockwaveResistantTag();
        }
    }

    /** Tag/blacklist/optional hardness fallback classification. */
    public static boolean isFragile(BlockState state, BlockGetter level, BlockPos pos) {
        ensureTags();
        if (state.is(resistantTag)) return false;
        if (state.is(fragileTag)) return true;
        if (!Config.explosionShockwaveFallbackHardness) return false;
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0.0F && hardness <= 0.5F;
    }

    /**
     * Breaks the fragile blocks in one already-loaded column.
     *
     * @param dist  horizontal distance from the blast centre
     * @param inner crater radius R
     * @param outer pollution/shockwave radius (1.25R by default)
     */
    public static int breakColumn(ServerLevel level, int x, int z, double dist,
                                  double inner, double outer) {
        return breakColumn(level, x, z, dist, inner, outer,
            Config.explosionShockwaveChance / 100.0D);
    }

    /** Testable variant with an explicit base chance. */
    public static int breakColumn(ServerLevel level, int x, int z, double dist,
                                  double inner, double outer, double baseChance) {
        if (baseChance <= 0.0D) return 0;
        double span = Math.max(1.0E-4D, outer - inner);
        double t = Math.max(0.0D, Math.min(1.0D, (dist - inner) / span));
        double chance = baseChance * (1.0D - t) * (1.0D - t);
        if (chance <= 0.0D) return 0;

        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int minY = level.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int broken = 0;
        for (int y = top; y >= minY && y > top - SCAN_DEPTH; y--) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (!isFragile(state, level, pos)) continue;
            if (level.random.nextDouble() >= chance) continue;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            broken++;
        }
        return broken;
    }

    /** Direct test/utility entry point: break one block if it is fragile and the roll passes. */
    public static boolean tryBreak(ServerLevel level, BlockPos pos, double chance) {
        BlockState state = level.getBlockState(pos);
        if (!isFragile(state, level, pos)) return false;
        if (chance < 1.0D && level.random.nextDouble() >= chance) return false;
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        return true;
    }
}
