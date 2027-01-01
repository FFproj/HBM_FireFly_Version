package com.fireflytech.core.api.rbmk;

/** Why a reactor is melting down; used by events, column callbacks and console messages. */
public enum RbmkMeltdownCause {
    /** Hull temperature exceeded the fuel's melting point. */
    OVERHEAT,
    /** Excessive steam pressure in a boiler or the reactor vessel. */
    OVERPRESSURE,
    /** A control rod was inserted too far/too fast (old surge behaviour). */
    CONTROL_SURGE,
    /** Explicit API/command trigger. */
    MANUAL,
    /** A custom addon-defined cause. */
    CUSTOM
}
