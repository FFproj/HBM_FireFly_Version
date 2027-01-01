package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import com.fireflytech.core.api.rbmk.RbmkControlRod;

import java.util.Locale;

/**
 * Old {@code TileEntityRBMKConsole.ColumnType}: the icon list in the console grid and the
 * texture offsets in {@code gui_rbmk_console.png} (row at v=172, ten pixels per cell).
 */
public enum RbmkConsoleColumnType {
    BLANK(0),
    FUEL(10),
    CONTROL(20),
    CONTROL_AUTO(30),
    BOILER(40),
    MODERATOR(50),
    ABSORBER(60),
    REFLECTOR(70),
    OUTGASSER(80),
    FUEL_SIM(90),
    BREEDER(100),
    STORAGE(110),
    COOLER(120),
    HEATEX(130);

    private final int offset;

    RbmkConsoleColumnType(int offset) {
        this.offset = offset;
    }

    /** Texture U coordinate of the 10x10 icon. */
    public int offset() {
        return offset;
    }

    public String translationKey() {
        return "rbmk.column." + name().toLowerCase(Locale.ROOT);
    }

    /** Maps a live column to the old console icon. Instruments are not shown in the grid. */
    public static RbmkConsoleColumnType of(RbmkColumn column) {
        if (column == null) return null;
        RbmkColumnKind kind = column.kind();
        if (kind == RbmkColumnKind.FUEL && column.reaSim()) {
            return FUEL_SIM;
        }
        if (kind == RbmkColumnKind.CONTROL) {
            if (column instanceof RbmkControlRod rod && rod.logic() != null) {
                return CONTROL_AUTO;
            }
            return CONTROL;
        }
        return switch (kind) {
            case FUEL -> FUEL;
            case CONTROL -> CONTROL;
            case BOILER -> BOILER;
            case MODERATOR -> MODERATOR;
            case ABSORBER -> ABSORBER;
            case REFLECTOR -> REFLECTOR;
            case OUTGASSER -> OUTGASSER;
            case STORAGE -> STORAGE;
            case COOLER -> COOLER;
            case HEAT_EXCHANGER -> HEATEX;
            // BLANK and INSTRUMENT: blank cells have an icon, instruments do not sit in the grid.
            case BLANK -> BLANK;
            case INSTRUMENT -> null;
        };
    }
}
