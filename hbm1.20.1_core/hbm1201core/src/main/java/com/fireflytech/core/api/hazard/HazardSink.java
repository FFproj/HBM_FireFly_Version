package com.fireflytech.core.api.hazard;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Receives resolved hazard ticks from {@link HazardRegistry}. The core has no effects of its own;
 * the content module installs a sink that turns radiation into dose, hot items into fire damage,
 * explosive items into detonations, and so on.
 */
public interface HazardSink {

    /**
     * One hazard tick on a holder.
     *
     * @param level the level after modifiers — already a per-tick amount, not a rate
     */
    void onHolder(LivingEntity holder, ItemStack stack, HazardType type, float level);

    /** One hazard tick on a dropped item, for hazards that act on the world (explosive, hydroactive). */
    default void onDrop(ItemEntity item, ItemStack stack, HazardType type, float level) {
    }
}
