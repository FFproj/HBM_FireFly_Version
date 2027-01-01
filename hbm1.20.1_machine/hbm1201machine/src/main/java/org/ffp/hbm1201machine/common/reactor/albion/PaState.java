package org.ffp.hbm1201machine.common.reactor.albion;

/** Old {@code TileEntityPASource.PAState}: the source's status light colours. */
public enum PaState {
    IDLE(0x8080FF),
    RUNNING(0xFFFF00),
    SUCCESS(0x00FF00),
    PAUSE_UNLOADED(0x808080),
    CRASH_DEFOCUS(0xFF0000),
    CRASH_DERAIL(0xFF0000),
    CRASH_CANNOT_ENTER(0xFF0000),
    CRASH_NOCOOL(0xFF0000),
    CRASH_NOPOWER(0xFF0000),
    CRASH_NOCOIL(0xFF0000),
    CRASH_OVERSPEED(0xFF0000),
    CRASH_UNDERSPEED(0xFF0000),
    CRASH_NORECIPE(0xFF0000);

    public final int color;

    PaState(int color) {
        this.color = color;
    }
}
