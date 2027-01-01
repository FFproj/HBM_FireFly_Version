package com.fireflytech.core.api.hazard;

/**
 * The old {@code com.hbm.hazard.type.HazardTypeBase} family, reduced to its identity.
 *
 * <p>The core only carries the type tag; what a type <em>does</em> (damage, contamination,
 * ignition, glow) is decided by the content module's {@link HazardRegistry.Sink}. This keeps
 * the API usable by addons that only want to read or display hazards.</p>
 */
public enum HazardType {

    /** Emits radiation while held or carried, e.g. uranium fuel. */
    RADIATION,
    /** Digamma (anti-matter residue); not blocked by ordinary hazmat. */
    DIGAMMA,
    /** Burns the holder, scaled by the hot item's temperature. */
    HOT,
    /** Asbestos fibres; damages over time unless protected. */
    ASBESTOS,
    /** Blinding flash (used by flash powder, nuclear light). */
    BLINDING,
    /** Reacts with water (sodium, caesium, ...). */
    HYDROACTIVE,
    /** Coal dust / lung damage. */
    COAL,
    /** Detonates when the stack is destroyed or heated. */
    EXPLOSIVE;

    private final String id = name().toLowerCase(java.util.Locale.ROOT);

    /** Stable lowercase id; safe for NBT, JSON and config files. */
    public String id() {
        return id;
    }

    /**
     * Translation key the content module is expected to provide
     * (e.g. {@code trait.fireflytechcore.radiation}).
     */
    public String translationKey() {
        return "trait.fireflytechcore." + id;
    }

    public static HazardType byId(String id) {
        for (HazardType type : values()) {
            if (type.id.equals(id)) return type;
        }
        return null;
    }
}
