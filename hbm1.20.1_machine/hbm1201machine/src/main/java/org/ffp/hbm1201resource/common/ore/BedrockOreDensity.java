package org.ffp.hbm1201resource.common.ore;

import com.fireflytech.core.api.fluid.FluidIds;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ItemBedrockOreBase}/{@code BedrockOre.getOreLevel}/{@code getTier}/{@code getBoreFluid}:
 * six independent Perlin channels sampled at the chunk centre (old four-octave unnormalised legacy
 * simplex, same algorithm as CE {@code LegacyPerlinNoise}).
 */
public final class BedrockOreDensity {

    public record BoreFluid(Fluid fluid, int amount) {}

    private static final LegacyPerlin LEVEL = new LegacyPerlin(2114043L);
    private static final LegacyPerlin[] ORES = createOreNoises();

    private BedrockOreDensity() {}

    /** Old {@code getOreLevel}: fixed seed, chunk-aligned sample, {@code clamp(abs(n1*n2)*0.05, 0, 2)}. */
    public static double getOreLevel(int x, int z, BedrockOreData.Type type) {
        double scale = 0.01D;
        int cx = ((x >> 4) << 4) + 8;
        int cz = ((z >> 4) << 4) + 8;
        int ordinal = BedrockOreData.ALL.indexOf(type);
        if (ordinal < 0) ordinal = 0;
        return Mth.clamp(Math.abs(LEVEL.value(cx * scale, cz * scale)
            * ORES[ordinal].value(cx * scale, cz * scale)) * 0.05D, 0D, 2D);
    }

    public static double averageOreLevel(int x, int z) {
        double total = 0D;
        for (BedrockOreData.Type type : BedrockOreData.ALL) {
            total += getOreLevel(x, z, type);
        }
        return total / BedrockOreData.ALL.size();
    }

    /** Old {@code BedrockOre.getTier(double)}. */
    public static int tierForDensity(double density) {
        if (density > 1.5D) return 4;
        if (density > 1.0D) return 3;
        if (density > 0.75D) return 2;
        return 1;
    }

    /** Old {@code BedrockOre.getBoreFluid(double)}; tier 1 needs none. */
    @Nullable
    public static BoreFluid boreFluidForDensity(double density) {
        if (density > 1.5D) return fluidForTier(4);
        if (density > 1.0D) return fluidForTier(3);
        if (density > 0.75D) return fluidForTier(2);
        return null;
    }

    @Nullable
    public static BoreFluid fluidForTier(int tier) {
        if (tier <= 1) return null;
        if (tier == 2) return new BoreFluid(Fluids.WATER, 1_000);
        if (tier == 3) return new BoreFluid(fluid("sulfuric_acid"), 1_000);
        return new BoreFluid(fluid("solvent"), 2_000);
    }

    private static Fluid fluid(String path) {
        Fluid fluid = FluidIds.byName("hbm1201resource:" + path);
        if (fluid == null) return Fluids.WATER;
        return FluidIds.canonical(fluid);
    }

    private static LegacyPerlin[] createOreNoises() {
        LegacyPerlin[] noises = new LegacyPerlin[BedrockOreData.ALL.size()];
        for (int i = 0; i < noises.length; i++) noises[i] = new LegacyPerlin(2082127L + i);
        return noises;
    }

    /** 1.12.2 {@code NoiseGeneratorPerlin}: n octaves of simplex summed as sum(simplex[i](x*f,y*f)/f). */
    private static final class LegacyPerlin {
        private final SimplexNoise[] noiseLevels;

        private LegacyPerlin(long seed) {
            RandomSource random = new LegacyRandomSource(seed);
            this.noiseLevels = new SimplexNoise[4];
            for (int i = 0; i < 4; i++) {
                this.noiseLevels[i] = new SimplexNoise(random);
            }
        }

        private double value(double x, double y) {
            double value = 0.0D;
            double factor = 1.0D;
            for (SimplexNoise level : this.noiseLevels) {
                value += level.getValue(x * factor, y * factor) / factor;
                factor /= 2.0D;
            }
            return value;
        }
    }
}
