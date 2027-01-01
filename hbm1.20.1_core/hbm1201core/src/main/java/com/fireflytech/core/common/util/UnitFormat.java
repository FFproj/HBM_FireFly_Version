package com.fireflytech.core.common.util;

import java.util.Locale;

/**
 * Display helpers for the unit policy (see 分析/10): FE for energy, mB for fluids, TU for heat,
 * ticks internally with seconds shown in GUIs. Only for UI/tooltips — never call these from a
 * tick hot path (String.format allocates).
 */
public final class UnitFormat {

    private UnitFormat() {}

    public static String fe(long value) {
        return value + " FE";
    }

    public static String fePerTick(long value) {
        return value + " FE/t";
    }

    public static String tu(int value) {
        return value + " TU";
    }

    /** Long overload for values that exceed the int range in a menu (heat is an unbounded int). */
    public static String tu(long value) {
        return value + " TU";
    }

    public static String tuPerTick(int value) {
        return value + " TU/t";
    }

    public static String tuPerTick(long value) {
        return value + " TU/t";
    }

    public static String mb(int value) {
        return value + " mB";
    }

    public static String mb(long value) {
        return value + " mB";
    }

    public static String mbPerTick(int value) {
        return value + " mB/t";
    }

    public static String mbPerTick(long value) {
        return value + " mB/t";
    }

    /** Ticks -> seconds, one decimal (20 ticks per second). */
    public static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.1f s", ticks / 20.0D);
    }
}
