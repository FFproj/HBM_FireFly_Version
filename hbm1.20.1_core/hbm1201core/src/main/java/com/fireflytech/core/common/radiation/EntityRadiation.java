package com.fireflytech.core.common.radiation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import com.fireflytech.core.api.radiation.RadiationSystem;

/**
 * Per-entity radiation dose, stored in Forge persistent entity data (the 1.20.1 stand-in for the
 * old {@code HbmLivingProps.radiation}).
 *
 * <p>Old semantics are preserved: the value is a float in 0..{@link RadiationSystem#MAX_DOSE},
 * only ever lowered by treatment (radaway, decontamination, commands) — there is no natural
 * decay. Holding uranium therefore keeps accumulating until treated, exactly like the old mod.</p>
 */
public final class EntityRadiation {

    /** NBT key inside the entity's Forge persistent data. */
    public static final String KEY = "hbm1201nuclear_dose";

    private EntityRadiation() {}

    public static float get(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        return data.contains(KEY) ? data.getFloat(KEY) : 0.0F;
    }

    public static void set(LivingEntity entity, double dose) {
        float clamped = (float) clamp(dose);
        CompoundTag data = entity.getPersistentData();
        if (clamped <= 0.0F) {
            data.remove(KEY);
        } else {
            data.putFloat(KEY, clamped);
        }
    }

    public static void add(LivingEntity entity, double amount) {
        if (amount == 0.0D) return;
        set(entity, get(entity) + amount);
    }

    public static double clamp(double dose) {
        if (dose > RadiationSystem.MAX_DOSE) return RadiationSystem.MAX_DOSE;
        if (dose < 0.0D) return 0.0D;
        return dose;
    }
}
