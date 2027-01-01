package com.fireflytech.core.api.rbmk;

/** Coarse reactor state used by consoles, indicators and snapshots. */
public enum RbmkReactorStatus {
    /** No loaded columns. */
    OFFLINE,
    /** Columns present, no self-sustaining flux. */
    ONLINE,
    /** Self-sustaining flux above zero. */
    CRITICAL,
    /** A meltdown has occurred. */
    MELTDOWN
}
