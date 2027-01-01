package com.fireflytech.core.api.explosion;

/**
 * The old {@code com.hbm.explosion.ExplosionNT.ExAttrib} / nuke families, reduced to the kinds
 * the port actually differentiates today.
 *
 * <p>The type selects the default {@link ExplosionSpec} behaviour (crater shape, fire, fallout,
 * cloud); individual specs may still override every field.</p>
 */
public enum ExplosionType {

    /** Ordinary blast: crater, no fallout, no cloud. */
    STANDARD,
    /** Small nuclear charge: crater, fallout, small cloud. */
    MINI_NUKE,
    /** Full nuclear detonation: deep crater, heavy fallout, fire, mushroom cloud. */
    NUKE,
    /** Balefire: digamma instead of plain radiation, long-lived fire. */
    BALEFIRE,
    /** Chaos blast: irregular crater, no fallout. */
    CHAOS;

    private final String id = name().toLowerCase(java.util.Locale.ROOT);

    public String id() {
        return id;
    }
}
