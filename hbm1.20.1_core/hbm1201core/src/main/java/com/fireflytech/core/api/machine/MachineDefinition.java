package com.fireflytech.core.api.machine;

/**
 * Minimal, stable description of one machine for addons (D24 stage 1).
 *
 * <p>This is deliberately smaller than the first-party {@code MachineDef}: it only fixes the
 * identity and FE shape that the core/energy layer needs. Ports, multiblock manifests and render
 * descriptors stay in the content module until stage 2/3.
 *
 * <p>Provisional API (API_VERSION 1): additive methods are allowed in a minor release; removing or
 * changing signatures requires a core API version bump.
 */
public interface MachineDefinition {

    /** Registry/content id, e.g. {@code machine_stirling}. */
    String id();

    /** Energy role (passive/source/consumer/storage). */
    MachineRole role();

    /** FE buffer capacity; 0 means "use the role/default". */
    long energyCapacity();

    /** FE/t transfer limit; 0 means "use the role/default". */
    long energyRate();

    /** Receiver-side FE/t limit; defaults to {@link #energyRate()}. */
    default long energyReceiveRate() {
        return energyRate();
    }

    /** Provider-side FE/t limit; defaults to {@link #energyRate()}. */
    default long energyExtractRate() {
        return energyRate();
    }

    /** False for passive machines that should not register an energy terminal. */
    boolean hasEnergy();
}
