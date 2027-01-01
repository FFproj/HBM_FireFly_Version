package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkBurnFunction;
import com.fireflytech.core.api.rbmk.RbmkDepletionFunction;
import com.fireflytech.core.api.rbmk.RbmkFuelDefinition;
import com.fireflytech.core.api.rbmk.RbmkNeutronType;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The remaining 1.7.10 RBMK fuels (UEU/MEU/HEU235/Po210Be live in {@link RbmkContent}). Values are
 * transcribed from the old {@code ModItems} registrations; the texture id is kept separately
 * because two old item ids reuse a shorter texture ({@code hep239} -> {@code rbmk_fuel_hep}).
 *
 * <p>R4a registers these as creative-obtainable items with faithful burn physics. Their crafting
 * recipes follow with the stage-6 recipe pass; the old chain used pellets and billets that are not
 * all available yet.</p>
 */
public final class RbmkFuelCatalog {

    public record Spec(String id, String texture, RbmkFuelDefinition definition) {}

    private static final List<Spec> EXTRA = new ArrayList<>();

    private RbmkFuelCatalog() {}

    private static void add(String id, String texture, double yield, double reactivity,
                            double selfRate, RbmkBurnFunction burn,
                            RbmkDepletionFunction depletion, double xenonGen, double heat,
                            double diffusion, double meltingPoint, RbmkNeutronType splitsWith,
                            RbmkNeutronType splitsInto, int color, double coeffStart,
                            double coeffLength) {
        ResourceLocation rl = new ResourceLocation("hbm1201machine", id);
        EXTRA.add(new Spec(id, texture, new RbmkFuelDefinition(rl, yield, reactivity, selfRate,
            burn, depletion, xenonGen, 50.0D, heat, diffusion, meltingPoint, splitsWith,
            splitsInto, color, coeffStart, coeffLength)));
    }

    static {
        add("rbmk_fuel_heu233", "rbmk_fuel_heu233", 100_000_000.0D, 27.5D, 0.0D,
            RbmkBurnFunction.LINEAR, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.25D, 0.02D,
            2_865.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x868D82, 0.0D, 0.0D);
        add("rbmk_fuel_uzh", "rbmk_fuel_uzh", 50_000_000.0D, 30.0D, 0.0D,
            RbmkBurnFunction.LOG_TEN, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 0.75D, 0.1D,
            1_845.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x7077AF, 1_000.0D, 500.0D);
        add("rbmk_fuel_thmeu", "rbmk_fuel_thmeu", 100_000_000.0D, 20.0D, 0.0D,
            RbmkBurnFunction.PLATEU, RbmkDepletionFunction.BOOSTED_SLOPE, 0.5D, 0.65D, 0.02D,
            3_350.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x665448, 0.0D, 0.0D);
        add("rbmk_fuel_lep", "rbmk_fuel_lep", 100_000_000.0D, 35.0D, 0.0D,
            RbmkBurnFunction.LOG_TEN, RbmkDepletionFunction.RAISING_SLOPE, 0.5D, 0.75D, 0.02D,
            2_744.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x656E6B, 0.0D, 0.0D);
        add("rbmk_fuel_mep", "rbmk_fuel_mep", 100_000_000.0D, 35.0D, 0.0D,
            RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.0D, 0.02D,
            2_744.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x656E6B, 0.0D, 0.0D);
        add("rbmk_fuel_hep239", "rbmk_fuel_hep", 100_000_000.0D, 30.0D, 0.0D,
            RbmkBurnFunction.LINEAR, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.25D, 0.02D,
            2_744.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x656E6B, 0.0D, 0.0D);
        add("rbmk_fuel_hep241", "rbmk_fuel_hep241", 100_000_000.0D, 40.0D, 0.0D,
            RbmkBurnFunction.LINEAR, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.75D, 0.02D,
            2_744.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x656E6B, 0.0D, 0.0D);
        add("rbmk_fuel_lea", "rbmk_fuel_lea", 100_000_000.0D, 60.0D, 10.0D,
            RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.RAISING_SLOPE, 0.5D, 1.5D, 0.02D,
            2_386.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xA88A8F, 0.0D, 0.0D);
        add("rbmk_fuel_mea", "rbmk_fuel_mea", 100_000_000.0D, 35.0D, 20.0D,
            RbmkBurnFunction.ARCH, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.75D, 0.02D,
            2_386.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xA88A8F, 0.0D, 0.0D);
        add("rbmk_fuel_hea241", "rbmk_fuel_hea241", 100_000_000.0D, 65.0D, 15.0D,
            RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.85D, 0.02D,
            2_386.0D, RbmkNeutronType.FAST, RbmkNeutronType.FAST, 0xA88A8F, 0.0D, 0.0D);
        add("rbmk_fuel_hea242", "rbmk_fuel_hea242", 100_000_000.0D, 45.0D, 0.0D,
            RbmkBurnFunction.LINEAR, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 2.0D, 0.02D,
            2_386.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xA88A8F, 0.0D, 0.0D);
        add("rbmk_fuel_men", "rbmk_fuel_men", 100_000_000.0D, 30.0D, 0.0D,
            RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.RAISING_SLOPE, 0.5D, 0.75D, 0.02D,
            2_800.0D, RbmkNeutronType.ANY, RbmkNeutronType.FAST, 0x757E73, 0.0D, 0.0D);
        add("rbmk_fuel_hen", "rbmk_fuel_hen", 100_000_000.0D, 40.0D, 0.0D,
            RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.0D, 0.02D,
            2_800.0D, RbmkNeutronType.FAST, RbmkNeutronType.FAST, 0x757E73, 0.0D, 0.0D);
        add("rbmk_fuel_mox", "rbmk_fuel_mox", 100_000_000.0D, 40.0D, 0.0D,
            RbmkBurnFunction.LOG_TEN, RbmkDepletionFunction.RAISING_SLOPE, 0.5D, 1.0D, 0.02D,
            2_815.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x868D82, 0.0D, 0.0D);
        add("rbmk_fuel_les", "rbmk_fuel_les", 100_000_000.0D, 50.0D, 0.0D,
            RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.25D, 0.02D,
            2_500.0D, RbmkNeutronType.SLOW, RbmkNeutronType.SLOW, 0x2D9A94, 0.0D, 0.0D);
        add("rbmk_fuel_mes", "rbmk_fuel_mes", 100_000_000.0D, 75.0D, 0.0D,
            RbmkBurnFunction.ARCH, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.5D, 0.02D,
            2_750.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x2D9A94, 0.0D, 0.0D);
        add("rbmk_fuel_hes", "rbmk_fuel_hes", 100_000_000.0D, 90.0D, 0.0D,
            RbmkBurnFunction.LINEAR, RbmkDepletionFunction.LINEAR, 0.5D, 1.75D, 0.02D,
            3_000.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x2D9A94, 0.0D, 0.0D);
        add("rbmk_fuel_leaus", "rbmk_fuel_leaus", 100_000_000.0D, 30.0D, 0.0D,
            RbmkBurnFunction.SIGMOID, RbmkDepletionFunction.LINEAR, 0.05D, 1.5D, 0.02D,
            7_029.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xFFEE00, 0.0D, 0.0D);
        add("rbmk_fuel_heaus", "rbmk_fuel_heaus", 100_000_000.0D, 35.0D, 0.0D,
            RbmkBurnFunction.LINEAR, RbmkDepletionFunction.GENTLE_SLOPE, 0.05D, 1.5D, 0.02D,
            5_211.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xFFEE00, 0.0D, 0.0D);
        add("rbmk_fuel_ra226be", "rbmk_fuel_ra226be", 100_000_000.0D, 0.0D, 20.0D,
            RbmkBurnFunction.PASSIVE, RbmkDepletionFunction.LINEAR, 0.0D, 0.035D, 0.5D,
            700.0D, RbmkNeutronType.SLOW, RbmkNeutronType.SLOW, 0xB3B6AD, 0.0D, 0.0D);
        add("rbmk_fuel_pu238be", "rbmk_fuel_pu238be", 50_000_000.0D, 40.0D, 40.0D,
            RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 0.1D, 0.05D,
            1_287.0D, RbmkNeutronType.SLOW, RbmkNeutronType.SLOW, 0x656E6B, 0.0D, 0.0D);
        add("rbmk_fuel_balefire_gold", "rbmk_fuel_balefire_gold", 100_000_000.0D, 50.0D, 10.0D,
            RbmkBurnFunction.ARCH, RbmkDepletionFunction.LINEAR, 0.0D, 1.0D, 0.02D,
            2_000.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xDC9613, 0.0D, 0.0D);
        add("rbmk_fuel_flashlead", "rbmk_fuel_flashlead", 250_000_000.0D, 40.0D, 50.0D,
            RbmkBurnFunction.ARCH, RbmkDepletionFunction.LINEAR, 0.0D, 1.0D, 0.02D,
            2_050.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x7B7B87, 0.0D, 0.0D);
        add("rbmk_fuel_balefire", "rbmk_fuel_balefire", 100_000_000.0D, 100.0D, 35.0D,
            RbmkBurnFunction.LINEAR, RbmkDepletionFunction.GENTLE_SLOPE, 0.0D, 3.0D, 0.02D,
            3_652.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xB2FF1B, 0.0D, 0.0D);
        add("rbmk_fuel_zfb_bismuth", "rbmk_fuel_zfb_bismuth", 50_000_000.0D, 20.0D, 0.0D,
            RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.75D, 0.02D,
            2_744.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xAAA36A, 0.0D, 0.0D);
        add("rbmk_fuel_zfb_pu241", "rbmk_fuel_zfb_pu241", 50_000_000.0D, 20.0D, 0.0D,
            RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.0D, 0.02D,
            2_865.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xAAA36A, 0.0D, 0.0D);
        add("rbmk_fuel_zfb_am_mix", "rbmk_fuel_zfb_am_mix", 50_000_000.0D, 20.0D, 0.0D,
            RbmkBurnFunction.LINEAR, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.75D, 0.02D,
            2_744.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xAAA36A, 0.0D, 0.0D);
        add("rbmk_fuel_drx", "rbmk_fuel_drx", 10_000_000.0D, 1_000.0D, 10.0D,
            RbmkBurnFunction.QUADRATIC, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 0.1D, 0.02D,
            100_000.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xD77276, 0.0D, 0.0D);
        add("rbmk_fuel_test", "rbmk_fuel_test", 1_000_000.0D, 100.0D, 0.0D,
            RbmkBurnFunction.EXPERIMENTAL, RbmkDepletionFunction.GENTLE_SLOPE, 0.5D, 1.0D, 0.02D,
            100_000.0D, RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0xFFFFFF, 0.0D, 0.0D);
    }

    public static List<Spec> extra() {
        return Collections.unmodifiableList(EXTRA);
    }
}
