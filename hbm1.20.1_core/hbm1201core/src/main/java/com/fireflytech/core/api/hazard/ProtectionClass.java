package com.fireflytech.core.api.hazard;

import java.util.Locale;

/**
 * The old {@code com.hbm.util.ArmorRegistry.HazardClass} values, i.e. what a helmet (and its
 * gas-mask filter) can protect against.
 *
 * <p>This is a <b>protection</b> taxonomy and deliberately separate from {@link HazardType},
 * which describes what an item does to its holder. Old HBM only ever queried the helmet slot,
 * so {@link ProtectionRegistry} does the same.</p>
 */
public enum ProtectionClass {

    GAS_LUNG("hazard.gasChlorine"),
    GAS_MONOXIDE("hazard.gasMonoxide"),
    GAS_INERT("hazard.gasInert"),
    PARTICLE_COARSE("hazard.particleCoarse"),
    PARTICLE_FINE("hazard.particleFine"),
    BACTERIA("hazard.bacteria"),
    GAS_BLISTERING("hazard.corrosive"),
    SAND("hazard.sand"),
    LIGHT("hazard.light");

    private final String translationKey;

    ProtectionClass(String translationKey) {
        this.translationKey = translationKey;
    }

    /** Stable lowercase id; safe for NBT, JSON and config files. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Old {@code HazardClass.lang}; the content module provides the text. */
    public String translationKey() {
        return translationKey;
    }
}
