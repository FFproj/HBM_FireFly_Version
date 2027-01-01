package org.ffp.hbm1201nuclear.common.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;

/**
 * Resource keys for the generated No Man's Land biome.
 *
 * <p>The biome itself is data ({@code data/hbm1201nuclear/worldgen/biome/nuclear_wasteland.json});
 * TerraBlender injects it into the overworld biome source, so the key is needed from code as well.
 */
public final class NmlBiomes {

    /** Generated wasteland biome (old {@code BiomeGenNoMansLand}, id 99, was never registered). */
    public static final ResourceKey<Biome> NUCLEAR_WASTELAND = ResourceKey.create(
        Registries.BIOME, new ResourceLocation(Hbm1201nuclear.MODID, "nuclear_wasteland"));

    private NmlBiomes() {
    }
}
