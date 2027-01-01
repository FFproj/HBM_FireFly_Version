package com.fireflytech.core.api.recipe;

/**
 * How a machine chooses among its recipe catalog.
 *
 * <p>{@link #RANDOM} is reserved for salvage/archaeology-style machines and is intentionally not
 * selectable yet; chemplant/factory must stay deterministic.
 */
public enum RecipeSelectionMode {

    /** Pick the first recipe that satisfies inputs/outputs/filters; release when inputs change. */
    FIRST_MATCH,

    /** Player-selected recipe id; stay locked even when inputs stop matching. */
    LOCKED,

    /** Reserved for salvage/archaeology; not implemented in P1/P2. */
    RANDOM;

    public boolean selectable() {
        return this != RANDOM;
    }

    public static RecipeSelectionMode parse(String value, RecipeSelectionMode fallback) {
        if (value == null) return fallback;
        for (RecipeSelectionMode mode : values()) {
            if (mode.name().equalsIgnoreCase(value)) return mode;
        }
        return fallback;
    }
}
