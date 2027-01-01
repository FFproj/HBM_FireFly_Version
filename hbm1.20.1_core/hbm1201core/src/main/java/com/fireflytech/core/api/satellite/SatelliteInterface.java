package com.fireflytech.core.api.satellite;

/**
 * Which control surface a satellite exposes (old {@code Satellite.Interfaces}): a map/panel
 * ({@link #PANEL}) or a coordinate designator ({@link #COORD}).
 */
public enum SatelliteInterface {
    NONE,
    PANEL,
    COORD
}
