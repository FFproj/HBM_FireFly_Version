package com.fireflytech.core.common.satellite;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Old {@code SatelliteDetector}: the world-session list of radiation bursts reported by nukes,
 * landmines, grenades and other big explosions. The old list was a static field on the satellite
 * class and was not persisted; this one keeps the same lifetime and per-dimension filtering.
 *
 * <p>Distances are blurred by intensity (old {@code INACCURACY_LOW/MEDIUM/HIGH}); the reported
 * coordinate is the real blast position plus a Gaussian offset clamped to ±inaccuracy.</p>
 */
public final class SatelliteDetection {

    /** Old {@code SatelliteDetector.BurstIntensity}. */
    public enum Intensity {
        /** Mini nukes, detectable for 15 seconds. */
        LOW,
        /** Particle accelerators and radar, detectable only briefly. */
        MEDIUM,
        /** Full-sized nukes, show up for a full minute. */
        HIGH
    }

    /** Old {@code DURATION_LOW / DURATION_MEDIUM / DURATION_HIGH}, in ticks. */
    public static final int DURATION_LOW = 15 * 20;
    public static final int DURATION_MEDIUM = 20 / 2;
    public static final int DURATION_HIGH = 60 * 20;

    public static final double INACCURACY_LOW = 10_000.0D;
    public static final double INACCURACY_MEDIUM = 2_500.0D;
    public static final double INACCURACY_HIGH = 500.0D;

    /** One reported burst (old {@code SatelliteDetector.RadiationBurst}). */
    public record Burst(ResourceKey<Level> dimension, long expiresOn, Intensity intensity,
                        int x, int z) {
    }

    private static final List<Burst> BURSTS = new CopyOnWriteArrayList<>();

    private SatelliteDetection() {
    }

    /**
     * Old {@code SatelliteDetector.reportEvent(world, lifetime, intensity, x, z)}. {@code x}/{@code z}
     * are the real coordinates; the stored coordinate is blurred by the intensity's inaccuracy.
     */
    public static void report(ServerLevel level, int lifetime, Intensity intensity,
                              double x, double z) {
        if (level.isClientSide) return;
        double inaccuracy = switch (intensity) {
            case LOW -> INACCURACY_LOW;
            case MEDIUM -> INACCURACY_MEDIUM;
            case HIGH -> INACCURACY_HIGH;
        };
        double jitterX = Mth.clamp(level.random.nextGaussian(), -1.0D, 1.0D) * inaccuracy;
        double jitterZ = Mth.clamp(level.random.nextGaussian(), -1.0D, 1.0D) * inaccuracy;
        BURSTS.add(new Burst(level.dimension(), level.getGameTime() + lifetime, intensity,
            (int) Math.floor(x + jitterX), (int) Math.floor(z + jitterZ)));
    }

    /** Old {@code SatelliteDetector.updateSystem}: drops the expired bursts of this level. */
    public static void prune(ServerLevel level) {
        long now = level.getGameTime();
        BURSTS.removeIf(burst -> burst.dimension().equals(level.dimension())
            && now > burst.expiresOn());
    }

    /** Active bursts in this level, oldest first (old {@code survey}). */
    public static List<Burst> active(ServerLevel level) {
        prune(level);
        List<Burst> out = new ArrayList<>();
        for (Burst burst : BURSTS) {
            if (burst.dimension().equals(level.dimension())) {
                out.add(burst);
            }
        }
        return out;
    }

    /** Debug/selftest: forget every burst (world unload). */
    public static void clear() {
        BURSTS.clear();
    }
}
