package org.ffp.hbm1201machine.client;

/**
 * Per-session toggles for the console BER parts, driven by {@code /rbmkconsole}.
 *
 * <p>One console draws 5,148 OBJ faces plus a 15x15 heat grid and six status screens per frame.
 * When a player reports "the console eats my FPS" there is no way to tell which of the three is
 * responsible from the outside, and every rebuild costs a client restart. This mask lets the
 * parts be switched while the game runs so the culprit can be found in one session.</p>
 *
 * <p>Not persisted on purpose: a restart returns to the full model.</p>
 */
public final class RbmkConsoleDebug {

    public static final int BODY = 1;
    public static final int GRID = 2;
    public static final int SCREENS = 4;
    public static final int ALL = BODY | GRID | SCREENS;

    private static int mask = ALL;

    private RbmkConsoleDebug() {}

    public static boolean body() { return (mask & BODY) != 0; }
    public static boolean grid() { return (mask & GRID) != 0; }
    public static boolean screens() { return (mask & SCREENS) != 0; }

    public static int mask() { return mask; }

    public static void mask(int value) { mask = value & ALL; }
}
