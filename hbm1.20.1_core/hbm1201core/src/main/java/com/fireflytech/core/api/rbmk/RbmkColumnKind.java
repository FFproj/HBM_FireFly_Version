package com.fireflytech.core.api.rbmk;

/**
 * Role a single RBMK column plays in the reactor graph. The simulation only needs the role to
 * decide how a column reacts to incoming flux and heat; the block/item visual is content-side.
 */
public enum RbmkColumnKind {
    /** Empty graphite/void column; no special behaviour. */
    BLANK,
    /** Fuel channel (holds an {@link RbmkFuelRod}). */
    FUEL,
    /** Manual or automatic control rod (see {@link RbmkControlRod}). */
    CONTROL,
    /** Graphite moderator: slows fast neutrons. */
    MODERATOR,
    /** Reflector: bounces flux back into the core. */
    REFLECTOR,
    /** Absorber: removes flux and turns it into heat. */
    ABSORBER,
    /** Steam boiler: consumes column heat and produces steam. */
    BOILER,
    /** Outgasser: consumes flux to process an item. */
    OUTGASSER,
    /** Cooler: consumes heat and a coolant fluid. */
    COOLER,
    /** Heat exchanger: moves heat to an external coolant loop. */
    HEAT_EXCHANGER,
    /** Storage column: passive heat buffer. */
    STORAGE,
    /** Instrument/console column; never participates in flux. */
    INSTRUMENT
}
