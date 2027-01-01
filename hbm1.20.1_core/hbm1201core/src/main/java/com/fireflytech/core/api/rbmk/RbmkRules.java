package com.fireflytech.core.api.rbmk;

import net.minecraft.world.level.Level;

import java.util.function.Supplier;

/**
 * World/level rules for the RBMK simulation. Defaults are the old {@code RBMKDials} values; the
 * core replaces the source with {@code config/hbm_rbmk.toml} at load time.
 *
 * <p>Values are read once per reactor tick, so changing the config mid-game takes effect on the
 * next tick without restarting the world.</p>
 */
public record RbmkRules(
    double passiveCooling,
    double passiveCoolingInner,
    double columnHeatFlow,
    double fuelDiffusionMod,
    double heatProvision,
    double boilerHeatConsumption,
    double outgasserSpeed,
    double controlSpeed,
    double controlSurgeMod,
    double reactivityMod,
    double moderatorEfficiency,
    double reflectorEfficiency,
    double absorberEfficiency,
    double absorberHeatConversion,
    int columnHeight,
    int fluxRange,
    int reaSimRange,
    boolean reasimBoilers,
    double reasimBoilerSpeed,
    boolean meltdownsDisabled,
    boolean xenonDisabled,
    boolean depletionDisabled,
    boolean permaScrap,
    boolean meltdownOverpressure
) {

    /** Old 1.7.10 {@code RBMKDials} defaults. */
    public static final RbmkRules DEFAULTS = new RbmkRules(
        2.5D, 0.1D, 0.2D, 1.0D, 0.2D, 0.1D, 1.0D, 1.0D, 1.0D, 1.0D,
        1.0D, 1.0D, 1.0D, 0.05D, 4, 5, 10, false, 0.05D, false, false, false,
        false, false);

    private static volatile Supplier<RbmkRules> source = () -> DEFAULTS;

    public RbmkRules {
        if (columnHeight < 1) columnHeight = 1;
        if (fluxRange < 1) fluxRange = 1;
        if (reaSimRange < 1) reaSimRange = 1;
        if (!Double.isFinite(reasimBoilerSpeed)) reasimBoilerSpeed = 0.0D;
        reasimBoilerSpeed = Math.max(0.0D, Math.min(1.0D, reasimBoilerSpeed));
        if (!Double.isFinite(passiveCooling) || passiveCooling < 0.0D) passiveCooling = 0.0D;
        if (!Double.isFinite(passiveCoolingInner) || passiveCoolingInner < 0.0D) {
            passiveCoolingInner = 0.0D;
        }
        if (!Double.isFinite(columnHeatFlow) || columnHeatFlow < 0.0D) columnHeatFlow = 0.0D;
        if (!Double.isFinite(fuelDiffusionMod) || fuelDiffusionMod < 0.0D) fuelDiffusionMod = 0.0D;
        if (!Double.isFinite(heatProvision) || heatProvision < 0.0D) heatProvision = 0.0D;
        if (!Double.isFinite(boilerHeatConsumption) || boilerHeatConsumption < 0.0D) {
            boilerHeatConsumption = 0.0D;
        }
        if (!Double.isFinite(outgasserSpeed) || outgasserSpeed < 0.0D) outgasserSpeed = 0.0D;
        if (!Double.isFinite(controlSpeed) || controlSpeed < 0.0D) controlSpeed = 0.0D;
        if (!Double.isFinite(controlSurgeMod) || controlSurgeMod < 0.0D) {
            controlSurgeMod = 0.0D;
        }
        if (!Double.isFinite(reactivityMod) || reactivityMod < 0.0D) reactivityMod = 0.0D;
    }

    /** Installs the config-backed source; pass null to restore the defaults. */
    public static void installSource(Supplier<RbmkRules> supplier) {
        source = supplier == null ? () -> DEFAULTS : supplier;
    }

    /** Copy of these rules with the ReaSim boiler dial changed; used by tests and config reloads. */
    public RbmkRules withReaSimBoilers(boolean enabled, double speed) {
        return new RbmkRules(passiveCooling, passiveCoolingInner, columnHeatFlow,
            fuelDiffusionMod, heatProvision, boilerHeatConsumption, outgasserSpeed,
            controlSpeed, controlSurgeMod, reactivityMod, moderatorEfficiency,
            reflectorEfficiency, absorberEfficiency, absorberHeatConversion, columnHeight,
            fluxRange, reaSimRange, enabled, speed, meltdownsDisabled, xenonDisabled,
            depletionDisabled, permaScrap, meltdownOverpressure);
    }

    /** Rules for a level; currently the global config, world overrides may come later. */
    public static RbmkRules get(Level level) {
        RbmkRules rules = source.get();
        return rules == null ? DEFAULTS : rules;
    }
}
