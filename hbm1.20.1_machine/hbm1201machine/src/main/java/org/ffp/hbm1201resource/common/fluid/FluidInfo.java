package org.ffp.hbm1201resource.common.fluid;

/**
 * Legacy fluid metadata ported from {@code com.hbm.inventory.fluid.Fluids}.
 *
 * <p>{@code traits} is a bit mask of the constants in {@link FluidTraits}. Booleans that
 * need a value (flammability, corrosion, radiation, ...) are stored as their own fields.
 * Container colors are {@code 0xFFRRGGBB}, or {@code -1} when that container is not
 * available for the fluid.
 */
public record FluidInfo(
    String id,
    String name,
    int color,
    int temperatureC,
    int traits,
    long flammableEnergy,
    FuelGrade fuelGrade,
    long combustionEnergy,
    int corrosiveRating,
    int poisonLevel,
    float ventRadiation,
    double pwrModerator,
    int pheromoneLevel,
    int canisterColor,
    int gasBottleColor,
    int gasLabelColor) {

    public static final int GASEOUS = 1;
    public static final int GASEOUS_ART = 1 << 1;
    public static final int LIQUID = 1 << 2;
    public static final int VISCOUS = 1 << 3;
    public static final int PLASMA = 1 << 4;
    public static final int ANTIMATTER = 1 << 5;
    public static final int LEAD_CONTAINER = 1 << 6;
    public static final int NO_CONTAINER = 1 << 7;
    public static final int NO_ID = 1 << 8;
    public static final int UNSIPHONABLE = 1 << 9;
    public static final int DELICIOUS = 1 << 10;
    public static final int POISON = 1 << 11;
    public static final int POISON_WITHERING = 1 << 12;
    public static final int POLLUTING = 1 << 13;
    public static final int HEATABLE = 1 << 14;
    public static final int COOLABLE = 1 << 15;
    public static final int TOXIN = 1 << 16;

    public enum FuelGrade {
        NONE, LOW, MEDIUM, HIGH, AERO, GAS
    }

    public boolean has(int trait) {
        return (traits & trait) != 0;
    }

    public int temperatureK() {
        return temperatureC + 273;
    }

    public boolean hasCanister() {
        return canisterColor != -1;
    }

    public boolean hasGasTank() {
        return gasBottleColor != -1;
    }

    public boolean hasUniversalTank() {
        return !has(NO_CONTAINER);
    }
}
