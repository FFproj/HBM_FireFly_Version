package com.fireflytech.core.common.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteRegistry;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.jetbrains.annotations.Nullable;

/**
 * World-facing satellite operations shared by machines, items and commands.
 *
 * <p>Old {@code Satellite.orbit} / {@code SatelliteSavedData.isFreqTaken} equivalents; all methods are
 * server-side only and operate on the level's {@link SatelliteSavedData}.
 */
public final class SatelliteManager {

    private SatelliteManager() {
    }

    public static SatelliteSavedData data(ServerLevel level) {
        return SatelliteSavedData.get(level);
    }

    public static boolean isFreqTaken(ServerLevel level, int freq) {
        return data(level).isFreqTaken(freq);
    }

    @Nullable
    public static Satellite get(ServerLevel level, int freq) {
        return data(level).getSatFromFreq(freq);
    }

    /**
     * Creates a satellite of {@code typeId} on {@code freq} and calls {@link Satellite#onOrbit}.
     * Like the old mod, an occupied frequency is replaced.
     *
     * @return the launched satellite, or {@code null} for an unknown type
     */
    @Nullable
    public static Satellite launch(ServerLevel level, ResourceLocation typeId, int freq,
                                   double x, double y, double z) {
        SatelliteType type = SatelliteRegistry.get(typeId);
        if (type == null) {
            return null;
        }
        Satellite satellite = type.create();
        data(level).put(freq, satellite);
        satellite.onOrbit(level, x, y, z);
        return satellite;
    }

    /** Removes the satellite on {@code freq}; returns it when one existed. */
    @Nullable
    public static Satellite descend(ServerLevel level, int freq) {
        return data(level).remove(freq);
    }

    /**
     * Picks a random free frequency in {@code [0, bound)}, retrying a bounded number of times and
     * falling back to a sequential scan (old sat-linker slot 2 behavior).
     *
     * @return a free frequency, or {@code -1} when all are taken
     */
    public static int randomFreeFreq(ServerLevel level, RandomSource random, int bound) {
        return randomFreeFreq(data(level), random, bound);
    }

    /** {@link #randomFreeFreq(ServerLevel, RandomSource, int)} on an explicit store (testable). */
    public static int randomFreeFreq(SatelliteSavedData data, RandomSource random, int bound) {
        if (bound <= 0) {
            return -1;
        }
        for (int attempt = 0; attempt < bound; attempt++) {
            int freq = random.nextInt(bound);
            if (!data.isFreqTaken(freq)) {
                return freq;
            }
        }
        for (int freq = 0; freq < bound; freq++) {
            if (!data.isFreqTaken(freq)) {
                return freq;
            }
        }
        return -1;
    }
}
