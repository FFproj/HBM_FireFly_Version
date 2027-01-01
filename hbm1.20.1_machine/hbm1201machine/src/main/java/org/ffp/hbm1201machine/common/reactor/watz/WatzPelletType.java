package org.ffp.hbm1201machine.common.reactor.watz;

/**
 * Old {@code ItemWatzPellet.EnumWatzType}. Burn pellets add flux/heat and watz mud; absorber
 * pellets turn incoming flux into heat. Functions use the old HBM shapes (linear, sqrt,
 * sqrt-falling, quadratic) with the {@code squirt} shift.
 */
public enum WatzPelletType {

    SCHRABIDIUM("schrabidium", 0x32FFFF, 2_000.0D, 20.0D, 0.01D,
        Kind.LINEAR, 1.5D, 10.0D, Kind.NONE, 0.0D),
    HES("hes", 0x66DCD6, 1_750.0D, 20.0D, 0.005D,
        Kind.LINEAR, 1.25D, 15.0D, Kind.NONE, 0.0D),
    MES("mes", 0xCBEADF, 1_500.0D, 15.0D, 0.0025D,
        Kind.LINEAR, 1.15D, 15.0D, Kind.NONE, 0.0D),
    LES("les", 0xABB4A8, 1_250.0D, 15.0D, 0.00125D,
        Kind.LINEAR, 1.0D, 20.0D, Kind.NONE, 0.0D),
    HEN("hen", 0xA6B2A6, 0.0D, 10.0D, 0.0005D,
        Kind.SQRT, 100.0D, 10.0D, Kind.NONE, 0.0D),
    MEU("meu", 0xC1C7BD, 0.0D, 10.0D, 0.0005D,
        Kind.SQRT, 75.0D, 10.0D, Kind.NONE, 0.0D),
    MEP("mep", 0x9AA3A0, 0.0D, 15.0D, 0.0005D,
        Kind.SQRT, 150.0D, 10.0D, Kind.NONE, 0.0D),
    LEAD("lead", 0xA6A6B2, 0.0D, 0.0D, 0.0025D,
        Kind.NONE, 0.0D, 0.0D, Kind.SQRT, 10.0D),
    BORON("boron", 0xBDC8D2, 0.0D, 0.0D, 0.0025D,
        Kind.NONE, 0.0D, 0.0D, Kind.LINEAR, 10.0D),
    DU("du", 0xC1C7BD, 0.0D, 0.0D, 0.0025D,
        Kind.NONE, 0.0D, 0.0D, Kind.QUADRATIC, 100.0D),
    NQD("nqd", 0x4B4B4B, 2_000.0D, 20.0D, 0.01D,
        Kind.LINEAR, 2.0D, 25.0D, Kind.NONE, 0.0D),
    NQR("nqr", 0x2D2D2D, 2_500.0D, 30.0D, 0.01D,
        Kind.LINEAR, 1.5D, 25.0D, Kind.NONE, 0.0D);

    public static final double YIELD = 500_000_000.0D;

    public enum Kind {
        NONE,
        LINEAR,
        SQRT,
        SQRT_FALLING,
        QUADRATIC
    }

    private final String id;
    private final int color;
    private final double passive;
    private final double heatEmission;
    private final double mudContent;
    private final Kind burnKind;
    private final double burnLevel;
    private final double heatDiv;
    private final Kind absorbKind;
    private final double absorbLevel;

    WatzPelletType(String id, int color, double passive, double heatEmission,
                   double mudContent, Kind burnKind, double burnLevel, double heatDiv,
                   Kind absorbKind, double absorbLevel) {
        this.id = id;
        this.color = color;
        this.passive = passive;
        this.heatEmission = heatEmission;
        this.mudContent = mudContent;
        this.burnKind = burnKind;
        this.burnLevel = burnLevel;
        this.heatDiv = heatDiv;
        this.absorbKind = absorbKind;
        this.absorbLevel = absorbLevel;
    }

    public String id() {
        return id;
    }

    public int color() {
        return color;
    }

    public double passive() {
        return passive;
    }

    public double heatEmission() {
        return heatEmission;
    }

    public double mudContent() {
        return mudContent;
    }

    public boolean burns() {
        return burnKind != Kind.NONE;
    }

    public boolean absorbs() {
        return absorbKind != Kind.NONE;
    }

    /** Old {@code burnFunc.effonix(inputFlux) / heatDiv.effonix(heat)}. */
    public double burn(double inputFlux, double heat) {
        if (burnKind == Kind.NONE) return 0.0D;
        double burn = evaluate(burnKind, burnLevel, inputFlux);
        double div = heatDiv > 0.0D ? sqrtFalling(heat, heatDiv) : 1.0D;
        return burn / div;
    }

    public double absorb(double flux) {
        if (absorbKind == Kind.NONE) return 0.0D;
        return evaluate(absorbKind, absorbLevel, flux);
    }

    private static double evaluate(Kind kind, double level, double x) {
        if (kind == Kind.LINEAR) return x * level;
        if (kind == Kind.SQRT) return squirt(x) * level;
        if (kind == Kind.QUADRATIC) {
            double v = x / level;
            return v * v + 1.0D;
        }
        return 0.0D;
    }

    /** Old {@code FunctionSqrtFalling}: {@code squirt(x + fall^2) / fall}. */
    private static double sqrtFalling(double x, double fall) {
        return squirt(x + fall * fall) / fall;
    }

    private static double squirt(double x) {
        double shifted = x + 2.0D;
        return Math.sqrt(x + 1.0D / (shifted * shifted)) - 1.0D / shifted;
    }

    public static WatzPelletType byId(String id) {
        for (WatzPelletType type : values()) {
            if (type.id.equals(id)) return type;
        }
        return null;
    }
}
