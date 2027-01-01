package org.ffp.hbm1201machine.common.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;
import org.ffp.hbm1201machine.common.config.WorldgenConfig;

/**
 * Feature-gated counterpart of {@code forge:add_features} (分析/1032).
 *
 * <p>Forge's add-features modifier has no condition hook, so the ore and meteor-impact JSONs
 * use this type instead. The codec keeps the same {@code biomes}/{@code features}/{@code step}
 * fields and adds {@code flag}, resolved through {@link FeatureConfig#worldgenEnabled(String)}.
 * Biome modifiers are applied when the server builds the biome registry (after CONFIG_LOAD), so
 * toggling a flag changes chunk generation from the next server start.</p>
 */
public record GatedAddFeaturesBiomeModifier(
    HolderSet<Biome> biomes,
    HolderSet<PlacedFeature> features,
    GenerationStep.Decoration step,
    String flag) implements BiomeModifier {

    public static final Codec<GatedAddFeaturesBiomeModifier> CODEC =
        RecordCodecBuilder.create(instance -> instance.group(
            RegistryCodecs.homogeneousList(Registries.BIOME)
                .fieldOf("biomes").forGetter(GatedAddFeaturesBiomeModifier::biomes),
            RegistryCodecs.homogeneousList(Registries.PLACED_FEATURE)
                .fieldOf("features").forGetter(GatedAddFeaturesBiomeModifier::features),
            GenerationStep.Decoration.CODEC
                .fieldOf("step").forGetter(GatedAddFeaturesBiomeModifier::step),
            Codec.STRING.fieldOf("flag").forGetter(GatedAddFeaturesBiomeModifier::flag)
        ).apply(instance, GatedAddFeaturesBiomeModifier::new));

    @Override
    public void modify(Holder<Biome> biome, Phase phase,
                       ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.ADD) return;
        if (!biomes.contains(biome)) return;
        if (!WorldgenConfig.enabled(flag)) return;
        var generation = builder.getGenerationSettings();
        features.forEach(feature -> generation.addFeature(step, feature));
    }

    @Override
    public Codec<? extends BiomeModifier> codec() {
        return CODEC;
    }
}
