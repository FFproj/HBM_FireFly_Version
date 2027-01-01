package org.ffp.hbm1201machine.common.reactor.icf;

/** Old {@code ItemICFPellet.EnumICFFuel}: colour, reaction multiplier, depletion and difficulty. */
public enum IcfFuel {

    HYDROGEN("hydrogen", 0x4040FF, 1.00D, 0.85D, 1.00D),
    DEUTERIUM("deuterium", 0x2828CB, 1.25D, 1.00D, 1.00D),
    TRITIUM("tritium", 0x000092, 1.50D, 1.00D, 1.05D),
    HELIUM3("helium3", 0xFFF09F, 1.75D, 1.00D, 1.25D),
    HELIUM4("helium4", 0xFF9B60, 2.00D, 1.00D, 1.50D),
    LITHIUM("lithium", 0xE9E9E9, 1.25D, 0.85D, 2.00D),
    BERYLLIUM("beryllium", 0xA79D80, 2.00D, 1.00D, 2.50D),
    BORON("boron", 0x697F89, 3.00D, 0.50D, 3.50D),
    CARBON("carbon", 0x454545, 2.00D, 1.00D, 5.00D),
    OXYGEN("oxygen", 0xB4E2FF, 1.25D, 1.50D, 7.50D),
    SODIUM("sodium", 0xDFE4E7, 3.00D, 0.75D, 8.75D),
    CHLORINE("chlorine", 0xDAE598, 2.50D, 1.00D, 9.25D),
    CALCIUM("calcium", 0xD2C7A9, 3.00D, 1.00D, 9.75D);

    private final String id;
    private final int color;
    private final double reaction;
    private final double depletionSpeed;
    private final double difficulty;

    IcfFuel(String id, int color, double reaction, double depletionSpeed, double difficulty) {
        this.id = id;
        this.color = color;
        this.reaction = reaction;
        this.depletionSpeed = depletionSpeed;
        this.difficulty = difficulty;
    }

    public String id() {
        return id;
    }

    public int color() {
        return color;
    }

    public double reaction() {
        return reaction;
    }

    public double depletionSpeed() {
        return depletionSpeed;
    }

    public double difficulty() {
        return difficulty;
    }

    public static IcfFuel byOrdinal(int ordinal) {
        IcfFuel[] values = values();
        if (ordinal < 0 || ordinal >= values.length) return DEUTERIUM;
        return values[ordinal];
    }

    public static IcfFuel byId(String id) {
        for (IcfFuel fuel : values()) {
            if (fuel.id.equals(id)) return fuel;
        }
        return DEUTERIUM;
    }
}
