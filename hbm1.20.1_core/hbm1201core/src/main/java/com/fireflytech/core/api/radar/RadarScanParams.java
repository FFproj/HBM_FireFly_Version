package com.fireflytech.core.api.radar;

/** Old {@code IRadarDetectableNT.RadarScanParams}: which target categories a radar listens to. */
public record RadarScanParams(
    boolean scanMissiles,
    boolean scanShells,
    boolean scanPlayers,
    boolean smartMode
) {

    public static final RadarScanParams DEFAULT = new RadarScanParams(true, true, true, true);
}
