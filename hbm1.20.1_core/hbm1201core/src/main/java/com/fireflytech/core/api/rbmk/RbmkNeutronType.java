package com.fireflytech.core.api.rbmk;

/**
 * Neutron energy class used by RBMK fuel definitions and flux splitting. Mirrors the old
 * {@code ItemRBMKRod.NType}.
 */
public enum RbmkNeutronType {
    /** Thermal neutrons; most fuels fission best on these. */
    SLOW,
    /** Fast neutrons; produced by most fuels and used by fast-spectrum fuels. */
    FAST,
    /** Accepts or emits both classes equally. */
    ANY;

    /** Whether a flux of this class can trigger the given split type. */
    public boolean accepts(RbmkNeutronType incoming) {
        return this == ANY || incoming == ANY || this == incoming;
    }
}
