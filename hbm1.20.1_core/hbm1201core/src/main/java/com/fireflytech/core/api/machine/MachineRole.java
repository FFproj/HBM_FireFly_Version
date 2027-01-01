package com.fireflytech.core.api.machine;

/**
 * Energy role of a machine. The role decides the shape of the FE storage exposed by the generic
 * machine base — not the active production/consumption logic, which belongs to a behavior.
 */
public enum MachineRole {

    /** No FE storage: structural / tank / teleport / radar / rail / etc. */
    PASSIVE,

    /** Pure FE source: extract-only buffer, drained by an adjacent cable. */
    SOURCE,

    /** FE consumer: receive-only buffer, fed by an adjacent cable. */
    CONSUMER,

    /** FE battery: bidirectional buffer (stores and re-emits energy). */
    STORAGE
}
