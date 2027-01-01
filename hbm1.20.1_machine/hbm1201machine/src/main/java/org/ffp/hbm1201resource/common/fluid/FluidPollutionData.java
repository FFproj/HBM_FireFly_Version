package org.ffp.hbm1201resource.common.fluid;

import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionSystem.FluidProfile;
import com.fireflytech.core.api.pollution.PollutionType;

import java.util.Map;

/**
 * Old {@code com.hbm.inventory.fluid.Fluids} {@code FT_Polluting} tables.
 *
 * <p>Kept out of the generated {@link FluidData} on purpose: the generated table only carries the
 * boolean {@code POLLUTING} trait, while the old trait also carried two per-type maps. Values are
 * pollution per millibucket, before the config multiplier (which {@code PollutionSystem.add}
 * applies), so they match the old {@code incrementPollution(..., value × amount)} path.</p>
 *
 * <pre>
 * SOOT_PER_SECOND       = 1/25   HEAVY_METAL_PER_SECOND = 1/50   POISON_PER_SECOND = 1/50
 * SOOT_UNREFINED_OIL    = 0.04 × 0.1     = 0.004
 * SOOT_REFINED_OIL      = 0.04 × 0.025   = 0.001
 * SOOT_GAS              = 0.04 × 0.005   = 0.0002
 * LEAD_FUEL             = 0.02 × 0.025   = 0.0005
 * POISON_OIL            = 0.02 × 0.0025  = 0.00005
 * POISON_EXTREME        = 0.02 × 0.025   = 0.0005
 * POISON_MINOR          = 0.02 × 0.001   = 0.00002
 * </pre>
 */
public final class FluidPollutionData {

    private static final float SOOT_UNREFINED_OIL = 0.004F;
    private static final float SOOT_REFINED_OIL = 0.001F;
    private static final float SOOT_GAS = 0.0002F;
    private static final float LEAD_FUEL = 0.0005F;
    private static final float POISON_OIL = 0.00005F;
    private static final float POISON_EXTREME = 0.0005F;
    private static final float POISON_MINOR = 0.00002F;

    private static final FluidProfile P_OIL = new FluidProfile(
        Map.of(PollutionType.SOOT, SOOT_UNREFINED_OIL),
        Map.of(PollutionType.POISON, POISON_OIL));

    private static final FluidProfile P_FUEL = new FluidProfile(
        Map.of(PollutionType.SOOT, SOOT_REFINED_OIL),
        Map.of(PollutionType.POISON, POISON_OIL));

    private static final FluidProfile P_FUEL_LEADED = new FluidProfile(
        Map.of(PollutionType.SOOT, SOOT_REFINED_OIL,
            PollutionType.HEAVYMETAL, LEAD_FUEL),
        Map.of(PollutionType.POISON, POISON_OIL,
            PollutionType.HEAVYMETAL, LEAD_FUEL * 0.1F));

    private static final FluidProfile P_GAS = new FluidProfile(
        Map.of(PollutionType.SOOT, SOOT_GAS),
        Map.of(PollutionType.POISON, POISON_OIL));

    private static final FluidProfile P_LIQUID_GAS = new FluidProfile(
        Map.of(PollutionType.SOOT, SOOT_GAS * 2.0F),
        Map.of());

    private static final FluidProfile POISON_EXTREME_ONLY = new FluidProfile(
        Map.of(), Map.of(PollutionType.POISON, POISON_EXTREME));

    private static final FluidProfile POISON_MINOR_ONLY = new FluidProfile(
        Map.of(), Map.of(PollutionType.POISON, POISON_MINOR));

    private FluidPollutionData() {}

    /** Called once during resource common setup; unknown ids are skipped. */
    public static void register() {
        // P_OIL
        apply(P_OIL, "oil", "hotoil", "heavyoil", "bitumen", "smear", "heatingoil", "lubricant");
        // P_FUEL
        apply(P_FUEL, "reclaimed", "petroil", "naphtha", "diesel", "lightoil", "kerosene",
            "biofuel", "nitan");
        // P_FUEL_LEADED
        apply(P_FUEL_LEADED, "petroil_leaded", "gasoline_leaded", "coalgas_leaded");
        // P_GAS
        apply(P_GAS, "gas", "petroleum", "biogas");
        // P_LIQUID_GAS
        apply(P_LIQUID_GAS, "lpg");

        // Single fluids with their own FT_Polluting (old Fluids.init).
        apply(new FluidProfile(Map.of(PollutionType.SOOT, SOOT_GAS),
            Map.of(PollutionType.POISON, POISON_EXTREME)), "sourgas");
        apply(new FluidProfile(Map.of(PollutionType.SOOT, SOOT_GAS),
            Map.of(PollutionType.SOOT, SOOT_GAS * 5.0F)), "flue");
        apply(POISON_EXTREME_ONLY, "watz", "nitric_acid", "phosgene", "mustardgas", "redmud");
        apply(POISON_MINOR_ONLY, "carbondioxide", "fullerene");
    }

    private static void apply(FluidProfile profile, String... ids) {
        for (String id : ids) {
            Fluid fluid = ResourceFluids.byId(id);
            if (fluid != null) {
                PollutionSystem.registerFluid(fluid, profile);
            }
        }
    }
}
