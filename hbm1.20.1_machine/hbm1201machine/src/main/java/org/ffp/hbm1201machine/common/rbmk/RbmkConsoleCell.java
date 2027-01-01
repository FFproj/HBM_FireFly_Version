package org.ffp.hbm1201machine.common.rbmk;

/**
 * One non-empty cell of the 15x15 console grid, taken from the live reactor view. The field
 * names mirror the old {@code getNBTForConsole} payloads (heat/maxHeat, level, colour,
 * enrichment/xenon/c_heat/c_maxHeat, boiler water/steam) so the old GUI drawing code maps 1:1.
 */
public record RbmkConsoleCell(
    int index,
    int type,
    float heat,
    float maxHeat,
    float level,
    int color,
    float enrichment,
    float xenon,
    float hullHeat,
    float coreHeat,
    float maxHullHeat,
    int water,
    int maxWater,
    int steam,
    int maxSteam,
    int steamType,
    boolean moderated,
    float flux
) {

    public RbmkConsoleColumnType columnType() {
        RbmkConsoleColumnType[] values = RbmkConsoleColumnType.values();
        if (type < 0 || type >= values.length) return RbmkConsoleColumnType.BLANK;
        return values[type];
    }
}
