package com.fireflytech.core.api.hazard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The hazard payload registered for an item, a block or an item tag; the 1.20.1 counterpart of
 * the old {@code com.hbm.hazard.HazardData}.
 *
 * <p>Two flags reproduce the old resolution rules when several sources match the same stack:</p>
 * <ul>
 *   <li>{@link #override()} — this data discards everything collected before it (used when a
 *       specific item must fully replace its tag's hazards);</li>
 *   <li>{@link #mutex(int)} — bit mask; if any earlier accepted data claimed the same bit, this
 *       one yields entirely (used for aliases such as {@code plutonium238} vs {@code pu238}).</li>
 * </ul>
 */
public final class HazardData {

    private final List<HazardEntry> entries = new ArrayList<>();
    private boolean override;
    private int mutex;

    public static HazardData of() {
        return new HazardData();
    }

    /** Convenience for the single-entry case. */
    public static HazardData of(HazardType type, float amount) {
        return new HazardData().add(type, amount);
    }

    public HazardData add(HazardType type, float amount) {
        entries.add(new HazardEntry(type, amount));
        return this;
    }

    public HazardData add(HazardEntry entry) {
        if (entry == null) throw new IllegalArgumentException("hazard entry must not be null");
        entries.add(entry);
        return this;
    }

    public HazardData override() {
        this.override = true;
        return this;
    }

    public HazardData mutex(int bits) {
        this.mutex = bits;
        return this;
    }

    public List<HazardEntry> entries() {
        return Collections.unmodifiableList(entries);
    }

    public boolean doesOverride() {
        return override;
    }

    public int mutexBits() {
        return mutex;
    }
}
