package com.fireflytech.core.api.pollution;

import java.util.Locale;

/**
 * Old {@code PollutionHandler.PollutionType}. The four channels are fixed and the ordinal order
 * is part of the saved data format, so addons must not reorder them.
 *
 * <p>{@link #key()} keeps the historical translation prefix so existing language files continue
 * to work.</p>
 */
public enum PollutionType {

    SOOT,
    POISON,
    HEAVYMETAL,
    FALLOUT;

    public static final PollutionType[] VALUES = values();

    public String key() {
        return "pollution.hbm1201nuclear." + name().toLowerCase(Locale.ROOT);
    }
}
