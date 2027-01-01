package org.ffp.hbm1201nuclear.common.world;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;

/**
 * Old {@code EntityFalloutRain#getBiomeChange} / {@code WorldUtil.setBiome}: the fallout pass
 * rewrites the surface biome so the sky and fog take the crater colours.
 *
 * <p>The old thresholds are percentages of the fallout radius:</p>
 * <ul>
 *   <li>{@code scale >= 150 && percent < 15} → inner crater (darkest sky);</li>
 *   <li>{@code scale >= 100 && percent < 55} → crater;</li>
 *   <li>{@code scale >= 8} → outer crater for everything else.</li>
 * </ul>
 *
 * <p>The old outer threshold was {@code scale >= 25}; the port lowers it to the fallout-rain
 * spawn threshold so every nuke's fallout ring (which is at least 1.25× the blast radius) gets
 * at least the outer crater biome.</p>
 *
 * <p>A second detonation on an existing crater cell promotes it to the matching nuclear-winter
 * tier (cold, snowing, no spawns). The tier never downgrades, so a small second nuke on an inner
 * crater keeps the winter-inner tier.</p>
 *
 * <p>The old biomes never downgrade: an inner column stays inner, a crater column stays crater.
 * 1.20 stores biomes in 4×4×4 cells (and {@code BiomeManager} fuzzes across neighbours), so the
 * pass works per 4×4 cell: each cell's centre picks the band, and the two sections around the
 * surface are written. Writing a single block-cell instead would usually be outvoted by the
 * neighbouring plains cells in the fuzzy lookup.</p>
 */
public final class FalloutBiomes {

    public static final ResourceKey<Biome> CRATER = key("crater");
    public static final ResourceKey<Biome> CRATER_INNER = key("crater_inner");
    public static final ResourceKey<Biome> CRATER_OUTER = key("crater_outer");

    /**
     * Second-stage biomes: a crater biome that is hit by another detonation turns into the
     * corresponding nuclear-winter tier (cold, snowing, no spawns). The tier only goes up, so a
     * small second nuke on an inner crater keeps {@code crater_winter_inner}.
     */
    public static final ResourceKey<Biome> CRATER_WINTER = key("crater_winter");
    public static final ResourceKey<Biome> CRATER_WINTER_INNER = key("crater_winter_inner");
    public static final ResourceKey<Biome> CRATER_WINTER_OUTER = key("crater_winter_outer");

    private FalloutBiomes() {}

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME,
            new ResourceLocation("hbm1201nuclear", path));
    }

    /**
     * Applies the old biome change to one 4×4 biome cell of a chunk.
     *
     * @param cellX   biome cell index 0..3 (4 blocks per cell)
     * @param cellZ   biome cell index 0..3
     * @param percent distance of the cell centre as a percentage of the fallout radius
     * @param scale   the fallout radius
     * @param changed receives the chunk positions that were modified
     * @return {@code true} when this cell was promoted to a nuclear-winter tier
     */
    @SuppressWarnings("unchecked")
    public static boolean applyCell(ServerLevel level, LevelChunk chunk, int cellX, int cellZ,
                                    double percent, int scale, Set<ChunkPos> changed) {
        int x = chunk.getPos().getMinBlockX() + cellX * 4 + 2;
        int z = chunk.getPos().getMinBlockZ() + cellZ * 4 + 2;
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);

        ResourceKey<Biome> current = cellKey(chunk, cellX, surface, cellZ);
        ResourceKey<Biome> target = resolveTarget(current, percent, scale);
        if (target == null || target == current) {
            return false;
        }

        Holder<Biome> holder = level.registryAccess().registryOrThrow(Registries.BIOME)
            .getHolderOrThrow(target);
        // The old biome was 2D (one value for the whole column), and Minecraft reads the biome
        // at the camera/player position for the sky and fog colour. Write the whole column, not
        // just the surface sections, or a player flying above the crater keeps the old sky.
        for (int sectionIndex = 0; sectionIndex < chunk.getSectionsCount(); sectionIndex++) {
            LevelChunkSection section = chunk.getSection(sectionIndex);
            PalettedContainer<Holder<Biome>> biomes =
                (PalettedContainer<Holder<Biome>>) section.getBiomes();
            for (int cellY = 0; cellY < 4; cellY++) {
                biomes.getAndSetUnchecked(cellX, cellY, cellZ, holder);
            }
        }
        chunk.setUnsaved(true);
        changed.add(chunk.getPos());
        return isWinter(target);
    }

    /**
     * Picks the target biome for one cell. The first detonation on fresh land produces the
     * crater ring; any later detonation touching a crater or winter cell promotes it to the
     * winter family. The tier only goes up, so a small second nuke on an inner crater keeps
     * {@code crater_winter_inner}. Returns {@code null} when the blast is too small to change
     * biomes at all.
     */
    public static ResourceKey<Biome> resolveTarget(ResourceKey<Biome> current,
                                                   double percent, int scale) {
        int blastTier = blastTier(percent, scale);
        if (blastTier == 0) {
            return null;
        }
        int existingTier = tier(current);
        if (existingTier > 0) {
            return winterTier(Math.max(existingTier, blastTier));
        }
        return craterTier(blastTier);
    }

    public static boolean isWinter(ResourceKey<Biome> biome) {
        return biome == CRATER_WINTER || biome == CRATER_WINTER_INNER
            || biome == CRATER_WINTER_OUTER;
    }

    /** 0 = not a crater/winter biome, 1 = outer, 2 = crater, 3 = inner. */
    public static int tier(ResourceKey<Biome> biome) {
        if (biome == null) return 0;
        if (biome == CRATER_OUTER || biome == CRATER_WINTER_OUTER) return 1;
        if (biome == CRATER || biome == CRATER_WINTER) return 2;
        if (biome == CRATER_INNER || biome == CRATER_WINTER_INNER) return 3;
        return 0;
    }

    private static int blastTier(double percent, int scale) {
        if (percent < 15.0D && scale >= 150) return 3;
        if (percent < 55.0D && scale >= 100) return 2;
        if (scale >= 8) return 1;
        return 0;
    }

    private static ResourceKey<Biome> craterTier(int tier) {
        if (tier >= 3) return CRATER_INNER;
        if (tier >= 2) return CRATER;
        return CRATER_OUTER;
    }

    private static ResourceKey<Biome> winterTier(int tier) {
        if (tier >= 3) return CRATER_WINTER_INNER;
        if (tier >= 2) return CRATER_WINTER;
        return CRATER_WINTER_OUTER;
    }

    /** Reads the biome stored directly in the cell (bypasses the fuzzy {@code BiomeManager}). */
    public static ResourceKey<Biome> cellKeyAt(ServerLevel level, int x, int y, int z) {
        return cellKey(level.getChunk(x >> 4, z >> 4), (x & 15) >> 2, y, (z & 15) >> 2);
    }

    private static ResourceKey<Biome> cellKey(LevelChunk chunk, int cellX, int y, int cellZ) {
        int sectionIndex = chunk.getSectionIndex(y);
        if (sectionIndex < 0 || sectionIndex >= chunk.getSectionsCount()) return null;
        return chunk.getSection(sectionIndex)
            .getNoiseBiome(cellX, (y & 15) >> 2, cellZ)
            .unwrapKey()
            .orElse(null);
    }
}
