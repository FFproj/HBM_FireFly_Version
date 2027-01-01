package org.ffp.hbm1201nuclear.common.ecology;

/** Pollution-driven surface succession stages (old HBM had only one-way destruction). */
public enum EcologyStage {

    HEALTHY,
    WITHERED,
    MYCELIUM,
    FUNGUS,
    GLASS;

    public static final EcologyStage[] VALUES = values();

    public static EcologyStage byOrdinal(int ordinal) {
        if (ordinal < 0) return HEALTHY;
        if (ordinal >= VALUES.length) return GLASS;
        return VALUES[ordinal];
    }
}
