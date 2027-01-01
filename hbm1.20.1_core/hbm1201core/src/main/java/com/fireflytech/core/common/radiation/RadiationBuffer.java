package com.fireflytech.core.common.radiation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import com.fireflytech.core.api.radiation.RadiationSystem;

/**
 * The old {@code HbmLivingProps} radiation environment buffer, the value the geiger counter's
 * "Environmental" line and the dosimeter actually read.
 *
 * <p>Old behaviour: every {@code contaminate(RADIATION, ...)} call (chunk field at {@code rad/20}
 * per tick, item hazards) added its <b>raw</b> amount to {@code radEnv}; every 20 ticks
 * {@code radBuf = radEnv; radEnv = 0}. So {@code radBuf} is "raw RAD received during the last
 * second", before armor attenuation and independent of the current instant's field. The core
 * pass already runs once per second, so {@link #rotate} is called at the end of each entity's
 * pass.</p>
 */
public final class RadiationBuffer {

    /** Accumulator for the current pass. */
    public static final String ENV = "hbm1201nuclear_rad_env";
    /** Completed last-second value (RAD/s, raw). */
    public static final String BUF = "hbm1201nuclear_rad_buf";

    private RadiationBuffer() {}

    /**
     * Adds raw radiation received this pass (already in RAD/s for a one-second pass).
     *
     * <p>Not gated by the contamination switch: the old {@code radEnv} / {@code radBuf} props
     * were never gated, only the dose itself was. With contamination disabled the geiger still
     * reports the field that is physically present while the dose reads 0 — same as old.</p>
     */
    public static void add(LivingEntity entity, double amount) {
        if (amount <= 0.0D) return;
        CompoundTag data = entity.getPersistentData();
        float env = data.getFloat(ENV);
        data.putFloat(ENV, (float) Math.min(RadiationSystem.MAX_DOSE, env + amount));
    }

    /** Ends the pass for one entity: the accumulator becomes the published buffer. */
    public static void rotate(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        float env = data.getFloat(ENV);
        if (env > 0.0F) {
            data.putFloat(BUF, env);
            data.remove(ENV);
        } else {
            // A silent pass reports 0 instead of keeping the previous second's value, matching the
            // old rotate (radBuf = radEnv, and radEnv is always written).
            data.putFloat(BUF, 0.0F);
            data.remove(ENV);
        }
    }

    /** Last completed second's raw environmental radiation, in RAD/s. */
    public static float get(LivingEntity entity) {
        return entity.getPersistentData().getFloat(BUF);
    }
}
