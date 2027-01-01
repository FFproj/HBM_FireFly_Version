package org.ffp.hbm1201machine.common.world;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import org.ffp.hbm1201nuclear.common.world.NmlBiomes;
import terrablender.api.Region;
import terrablender.api.RegionType;

import java.util.function.Consumer;

import static terrablender.api.ParameterUtils.Continentalness;
import static terrablender.api.ParameterUtils.Depth;
import static terrablender.api.ParameterUtils.Erosion;
import static terrablender.api.ParameterUtils.Humidity;
import static terrablender.api.ParameterUtils.ParameterPointListBuilder;
import static terrablender.api.ParameterUtils.Temperature;
import static terrablender.api.ParameterUtils.Weirdness;

/**
 * TerraBlender overworld region that contains exactly one biome: the generated No Man's Land.
 *
 * <p>Region selection is per-area weighted noise (vanilla's region weight is 10 by default), so a
 * weight of 1 makes the wasteland a rare but findable part of the overworld. Once the region is
 * chosen, its single parameter point always wins, which is why a full-range point is enough.
 */
public final class NuclearWastelandRegion extends Region {

    public static final ResourceLocation NAME =
        new ResourceLocation("hbm1201nuclear", "nuclear_wasteland");

    /** Vanilla's overworld region weight is 10; 1 keeps the wasteland uncommon. */
    public static final int WEIGHT = 1;

    public NuclearWastelandRegion() {
        super(NAME, RegionType.OVERWORLD, WEIGHT);
    }

    @Override
    public void addBiomes(Registry<Biome> registry,
                          Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        new ParameterPointListBuilder()
            .temperature(Temperature.FULL_RANGE)
            .humidity(Humidity.FULL_RANGE)
            .continentalness(Continentalness.FULL_RANGE)
            .erosion(Erosion.FULL_RANGE)
            .depth(Depth.FULL_RANGE)
            .weirdness(Weirdness.FULL_RANGE)
            .build()
            .forEach(point -> addBiome(mapper, point, NmlBiomes.NUCLEAR_WASTELAND));
    }
}
