package org.ffp.hbm1201nuclear.client.radiation;

/** Latest radiation state pushed by {@link org.ffp.hbm1201nuclear.common.network.RadiationSyncPacket}. */
public final class RadiationClientData {

    private static volatile float dose;
    private static volatile float ambient;
    private static volatile float protection;

    private RadiationClientData() {}

    public static void set(float dose, float ambient, float protection) {
        RadiationClientData.dose = dose;
        RadiationClientData.ambient = ambient;
        RadiationClientData.protection = protection;
    }

    public static void reset() {
        set(0.0F, 0.0F, 0.0F);
    }

    public static float dose() {
        return dose;
    }

    public static float ambient() {
        return ambient;
    }

    public static float protection() {
        return protection;
    }
}
