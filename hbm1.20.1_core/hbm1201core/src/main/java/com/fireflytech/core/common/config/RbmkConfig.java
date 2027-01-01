package com.fireflytech.core.common.config;

import com.fireflytech.core.api.rbmk.RbmkRules;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * {@code config/hbm_rbmk.toml} defaults. The old mod exposed these as ~25 game rules; the port
 * keeps them in one common config so they can be edited without a world and are visible to
 * pack authors. {@link RbmkRules#get(net.minecraft.world.level.Level)} reads this file once per
 * reactor tick.
 */
public final class RbmkConfig {

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.DoubleValue PASSIVE_COOLING;
    private static final ForgeConfigSpec.DoubleValue PASSIVE_COOLING_INNER;
    private static final ForgeConfigSpec.DoubleValue COLUMN_HEAT_FLOW;
    private static final ForgeConfigSpec.DoubleValue FUEL_DIFFUSION_MOD;
    private static final ForgeConfigSpec.DoubleValue HEAT_PROVISION;
    private static final ForgeConfigSpec.DoubleValue BOILER_HEAT_CONSUMPTION;
    private static final ForgeConfigSpec.DoubleValue OUTGASSER_SPEED;
    private static final ForgeConfigSpec.DoubleValue CONTROL_SPEED;
    private static final ForgeConfigSpec.DoubleValue CONTROL_SURGE_MOD;
    private static final ForgeConfigSpec.DoubleValue REACTIVITY_MOD;
    private static final ForgeConfigSpec.DoubleValue MODERATOR_EFFICIENCY;
    private static final ForgeConfigSpec.DoubleValue REFLECTOR_EFFICIENCY;
    private static final ForgeConfigSpec.DoubleValue ABSORBER_EFFICIENCY;
    private static final ForgeConfigSpec.DoubleValue ABSORBER_HEAT_CONVERSION;
    private static final ForgeConfigSpec.IntValue COLUMN_HEIGHT;
    private static final ForgeConfigSpec.IntValue FLUX_RANGE;
    private static final ForgeConfigSpec.IntValue REASIM_RANGE;
    private static final ForgeConfigSpec.BooleanValue REASIM_BOILERS;
    private static final ForgeConfigSpec.DoubleValue REASIM_BOILER_SPEED;
    private static final ForgeConfigSpec.BooleanValue DISABLE_MELTDOWNS;
    private static final ForgeConfigSpec.BooleanValue DISABLE_XENON;
    private static final ForgeConfigSpec.BooleanValue DISABLE_DEPLETION;
    private static final ForgeConfigSpec.BooleanValue PERMA_SCRAP;
    private static final ForgeConfigSpec.BooleanValue MELTDOWN_OVERPRESSURE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("RBMK reactor simulation. Defaults match the old 1.7.10 RBMKDials.")
            .push("rbmk");

        PASSIVE_COOLING = builder
            .comment("Heat removed per tick from an exposed (edge) column.")
            .defineInRange("passiveCooling", 2.5D, 0.0D, 1_000.0D);
        PASSIVE_COOLING_INNER = builder
            .comment("Heat removed per tick from an inner column surrounded on all four sides.")
            .defineInRange("passiveCoolingInner", 0.1D, 0.0D, 1_000.0D);
        COLUMN_HEAT_FLOW = builder
            .comment("Fraction of the heat difference moved between adjacent columns per tick.")
            .defineInRange("columnHeatFlow", 0.2D, 0.0D, 1.0D);
        FUEL_DIFFUSION_MOD = builder
            .comment("Multiplier on fuel core-to-hull diffusion.")
            .defineInRange("fuelDiffusionMod", 1.0D, 0.0D, 100.0D);
        HEAT_PROVISION = builder
            .comment("Fraction of column heat the fuel may pull back into itself per tick.")
            .defineInRange("heatProvision", 0.2D, 0.0D, 1.0D);
        BOILER_HEAT_CONSUMPTION = builder
            .comment("Heat consumed per mB of steam in an RBMK boiler.")
            .defineInRange("boilerHeatConsumption", 0.1D, 0.0D, 100.0D);
        OUTGASSER_SPEED = builder
            .comment("Multiplier on RBMK outgasser irradiation progress per flux.")
            .defineInRange("outgasserSpeed", 1.0D, 0.0D, 100.0D);
        CONTROL_SPEED = builder
            .comment("Global multiplier on control-rod movement speed.")
            .defineInRange("controlSpeed", 1.0D, 0.0D, 100.0D);
        CONTROL_SURGE_MOD = builder
            .comment("Multiplier on the old positive reactivity surge while inserting rods.")
            .defineInRange("controlSurgeMod", 1.0D, 0.0D, 10.0D);
        REACTIVITY_MOD = builder
            .comment("Global multiplier on fuel reactivity.")
            .defineInRange("reactivityMod", 1.0D, 0.0D, 100.0D);
        MODERATOR_EFFICIENCY = builder
            .comment("Global multiplier on moderator efficiency.")
            .defineInRange("moderatorEfficiency", 1.0D, 0.0D, 10.0D);
        REFLECTOR_EFFICIENCY = builder
            .comment("Global multiplier on reflector efficiency.")
            .defineInRange("reflectorEfficiency", 1.0D, 0.0D, 10.0D);
        ABSORBER_EFFICIENCY = builder
            .comment("Global multiplier on absorber efficiency.")
            .defineInRange("absorberEfficiency", 1.0D, 0.0D, 10.0D);
        ABSORBER_HEAT_CONVERSION = builder
            .comment("Fraction of absorbed flux converted to heat instead of vanishing.")
            .defineInRange("absorberHeatConversion", 0.05D, 0.0D, 1.0D);
        COLUMN_HEIGHT = builder
            .comment("Maximum vertical column height used by neutron streams.")
            .defineInRange("columnHeight", 4, 1, 64);
        FLUX_RANGE = builder
            .comment("How many blocks a neutron stream travels before dissipating.")
            .defineInRange("fluxRange", 5, 1, 64);
        REASIM_RANGE = builder
            .comment("How far each of the eight ReaSim fuel streams travels.")
            .defineInRange("reaSimRange", 10, 1, 64);
        REASIM_BOILERS = builder
            .comment("Old dialReasimBoilers: every RBMK column stores water/steam and boils.")
            .define("reasimBoilers", false);
        REASIM_BOILER_SPEED = builder
            .comment("Fraction of the available water/heat processed per tick in ReaSim boiler mode.")
            .defineInRange("reasimBoilerSpeed", 0.05D, 0.0D, 1.0D);
        DISABLE_MELTDOWNS = builder
            .comment("Master switch for meltdowns. Cancelling the RbmkEvents.Meltdown event still works.")
            .define("disableMeltdowns", false);
        DISABLE_XENON = builder
            .comment("Disables xenon poison build-up.")
            .define("disableXenon", false);
        DISABLE_DEPLETION = builder
            .comment("Disables fuel depletion (rods never burn out).")
            .define("disableDepletion", false);
        PERMA_SCRAP = builder
            .comment("Old dialPermaScrap: meltdown scrap stays in the world instead of being skipped.")
            .define("permaScrap", false);
        MELTDOWN_OVERPRESSURE = builder
            .comment("Old dialEnableMeltdownOverpressure: adds the pipe overpressure blast.")
            .define("meltdownOverpressure", false);

        builder.pop();
        SPEC = builder.build();
    }

    private RbmkConfig() {}

    /** Snapshot of the current config, or the built-in defaults before the file is loaded. */
    public static RbmkRules current() {
        if (!SPEC.isLoaded()) return RbmkRules.DEFAULTS;
        return new RbmkRules(
            PASSIVE_COOLING.get(), PASSIVE_COOLING_INNER.get(), COLUMN_HEAT_FLOW.get(),
            FUEL_DIFFUSION_MOD.get(), HEAT_PROVISION.get(), BOILER_HEAT_CONSUMPTION.get(),
            OUTGASSER_SPEED.get(), CONTROL_SPEED.get(), CONTROL_SURGE_MOD.get(),
            REACTIVITY_MOD.get(), MODERATOR_EFFICIENCY.get(), REFLECTOR_EFFICIENCY.get(),
            ABSORBER_EFFICIENCY.get(), ABSORBER_HEAT_CONVERSION.get(),
            COLUMN_HEIGHT.get(), FLUX_RANGE.get(), REASIM_RANGE.get(),
            REASIM_BOILERS.get(), REASIM_BOILER_SPEED.get(),
            DISABLE_MELTDOWNS.get(), DISABLE_XENON.get(), DISABLE_DEPLETION.get(),
            PERMA_SCRAP.get(), MELTDOWN_OVERPRESSURE.get());
    }
}
