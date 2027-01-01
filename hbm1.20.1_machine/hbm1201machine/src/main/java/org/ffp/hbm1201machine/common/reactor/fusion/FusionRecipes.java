package org.ffp.hbm1201machine.common.reactor.fusion;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code FusionRecipes}: ten plasma recipes. Fluids are stored by resource-module path; an
 * item output may be null when the old recipe only produced fluid (pellet_charged recipes carry
 * one item).
 */
public final class FusionRecipes {

    public record Recipe(String id, long ignition, long outputTemp, double neutronFlux,
                         float r, float g, float b,
                         String[] inputFluids, int[] inputAmounts,
                         String[] outputFluids, int[] outputAmounts,
                         @Nullable String outputItem, int outputItemCount) {
    }

    private static final List<Recipe> RECIPES = List.of(
        new Recipe("fus.dd", 750_000L, 1_000_000L, 50.0D, 1.0F, 0.2F, 0.6F,
            new String[]{"deuterium"}, new int[]{20},
            new String[]{"helium4"}, new int[]{1_000}, null, 0),
        new Recipe("fus.do", 250_000L, 1_250_000L, 50.0D, 0.2F, 0.6F, 1.0F,
            new String[]{"deuterium", "oxygen"}, new int[]{10, 10},
            new String[0], new int[0], "hbm1201resource:pellet_charged", 1),
        new Recipe("fus.dt", 750_000L, 3_750_000L, 100.0D, 1.0F, 0.2F, 0.6F,
            new String[]{"deuterium", "tritium"}, new int[]{10, 10},
            new String[]{"helium4"}, new int[]{1_000}, null, 0),
        new Recipe("fus.tcl", 2_500_000L, 6_250_000L, 500.0D, 0.8F, 0.6F, 0.4F,
            new String[]{"tritium", "chlorine"}, new int[]{10, 10},
            new String[0], new int[0], "hbm1201resource:powder_chlorophyte", 1),
        new Recipe("fus.h3", 500_000L, 3_750_000L, 0.0D, 0.2F, 0.2F, 1.0F,
            new String[]{"helium3"}, new int[]{20},
            new String[]{"helium4"}, new int[]{1_000}, null, 0),
        new Recipe("fus.th4", 875_000L, 4_000_000L, 500.0D, 0.2F, 0.2F, 1.0F,
            new String[]{"tritium", "helium4"}, new int[]{10, 10},
            new String[0], new int[0], "hbm1201resource:pellet_charged", 1),
        new Recipe("fus.cl", 3_750_000L, 10_000_000L, 1_000.0D, 1.0F, 0.6F, 0.2F,
            new String[]{"chlorine"}, new int[]{20},
            new String[0], new int[0], "hbm1201resource:powder_chlorophyte", 1),
        new Recipe("fus.dhc", 10_000_000L, 25_000_000L, 2_000.0D, 0.2F, 0.8F, 0.8F,
            new String[]{"dhc"}, new int[]{20},
            new String[0], new int[0], "hbm1201resource:powder_chlorophyte", 1),
        new Recipe("fus.bf", 1_000_000L, 12_500_000L, 2_000.0D, 0.2F, 1.0F, 0.2F,
            new String[]{"balefire", "amat"}, new int[]{15, 5},
            new String[0], new int[0], "hbm1201resource:powder_balefire", 1),
        new Recipe("fus.stellar", 10_000_000L, 50_000_000L, 10_000.0D, 1.0F, 0.4F, 0.1F,
            new String[]{"stellar_flux"}, new int[]{5},
            new String[0], new int[0], "hbm1201resource:powder_gold", 1)
    );

    public static final long DURATION = 100L;
    public static final long POWER = 25_000L;

    private FusionRecipes() {
    }

    public static List<Recipe> all() {
        return RECIPES;
    }
}
