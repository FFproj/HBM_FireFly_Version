package org.ffp.hbm1201machine.common.rbmk;

import java.util.Locale;

/**
 * Old {@code TileEntityRBMKConsole.ScreenType}: the six status-screen slots. The texture offset
 * is the U coordinate of the 18x18 icon at v=238 in {@code gui_rbmk_console.png}.
 */
public enum RbmkConsoleScreenType {
    NONE(0),
    COL_TEMP(18),
    ROD_EXTRACTION(36),
    FUEL_DEPLETION(54),
    FUEL_POISON(72),
    FUEL_TEMP(90);

    private final int offset;

    RbmkConsoleScreenType(int offset) {
        this.offset = offset;
    }

    public int offset() {
        return offset;
    }

    public String translationKey() {
        return "rbmk.console." + name().toLowerCase(Locale.ROOT);
    }

    public RbmkConsoleScreenType next() {
        RbmkConsoleScreenType[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static RbmkConsoleScreenType byOrdinal(int ordinal) {
        RbmkConsoleScreenType[] values = values();
        if (ordinal < 0 || ordinal >= values.length) return NONE;
        return values[ordinal];
    }

    /** Value shown by the status screen for one cell, or {@code null} when not applicable. */
    public Double valueOf(RbmkConsoleCell cell) {
        if (cell == null) return null;
        return switch (this) {
            case COL_TEMP -> (double) cell.heat();
            case ROD_EXTRACTION -> isControl(cell) ? cell.level() * 100.0D : null;
            case FUEL_DEPLETION -> isFuel(cell)
                ? (1.0D - cell.enrichment()) * 100.0D : null;
            case FUEL_POISON -> isFuel(cell) ? (double) cell.xenon() : null;
            case FUEL_TEMP -> isFuel(cell) ? (double) cell.hullHeat() : null;
            case NONE -> null;
        };
    }

    public String valueTranslationKey() {
        return switch (this) {
            case COL_TEMP -> "rbmk.screen.temp";
            case ROD_EXTRACTION -> "rbmk.screen.rod";
            case FUEL_DEPLETION -> "rbmk.screen.depletion";
            case FUEL_POISON -> "rbmk.screen.xenon";
            case FUEL_TEMP -> "rbmk.screen.core";
            case NONE -> "rbmk.console.none";
        };
    }

    private static boolean isControl(RbmkConsoleCell cell) {
        return cell.type() == RbmkConsoleColumnType.CONTROL.ordinal()
            || cell.type() == RbmkConsoleColumnType.CONTROL_AUTO.ordinal();
    }

    private static boolean isFuel(RbmkConsoleCell cell) {
        RbmkConsoleColumnType[] values = RbmkConsoleColumnType.values();
        int type = cell.type();
        return type >= 0 && type < values.length
            && (values[type] == RbmkConsoleColumnType.FUEL
                || values[type] == RbmkConsoleColumnType.FUEL_SIM);
    }

    /** Human-readable type name for the tooltip; the client localises the key. */
    public String tooltipKey() {
        return translationKey();
    }

    public static String colorNameKey(int color) {
        String name = switch (color) {
            case 0 -> "red";
            case 1 -> "yellow";
            case 2 -> "green";
            case 3 -> "blue";
            case 4 -> "purple";
            default -> "none";
        };
        return "rbmk.control." + name.toLowerCase(Locale.ROOT);
    }
}
