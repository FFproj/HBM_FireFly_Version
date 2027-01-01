package com.fireflytech.core.api.radar;

/**
 * Entity contract for radar targets (old {@code IRadarDetectableNT}). An entity that implements this
 * is picked up by both first-party and addon radars through {@link RadarService}; addons do not need
 * a dependency on any content module.
 */
public interface IRadarDetectable {

    /** Target category, used by the radar's scan filters. */
    enum Category {
        MISSILE,
        SHELL,
        OTHER
    }

    /** Display name for the blip (server-side fallback, already localised on the server). */
    String radarName();

    /**
     * Translation key for the blip name, or {@code null} when the name is not translatable
     * (players, addon free text). The old mod sent the unlocalised key and translated on the
     * client; keeping the key lets a {@code zh_cn} client on a dedicated server see its own
     * language instead of the server's en_us fallback.
     */
    default String radarNameKey() {
        return null;
    }

    /** Blip tier 0..13 (old {@code IRadarDetectableNT} constants). */
    int blipLevel();

    /** Whether this entry counts toward the radar's redstone output. */
    default boolean suppliesRedstone() {
        return true;
    }

    /** Category used by {@link RadarScanParams} (missile/shell filters). */
    default Category category() {
        return Category.OTHER;
    }

    /**
     * Old {@code IRadarDetectableNT#canBeSeenBy(Object)} for machine radars. Stealth missiles
     * return {@code false}; the old satellite radar read the raw matching list and therefore did
     * not consult this hook, and {@link RadarService#detectableTargets} keeps that behaviour.
     */
    default boolean canBeSeenByRadar() {
        return true;
    }
}
