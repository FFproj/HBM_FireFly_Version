package com.fireflytech.core.api.hazard;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Rescales a hazard level at query time, mirroring the old
 * {@code com.hbm.hazard.modifier.HazardModifier}.
 *
 * <p>Modifiers are how NBT-driven hazards are expressed: a fuel rod's radiation depends on its
 * enrichment, an RBMK fuel rod's heat depends on the core state, and so on. They are evaluated in
 * registration order every time the level is read, so they never need to be re-registered.</p>
 */
@FunctionalInterface
public interface HazardModifier {

    /**
     * @param stack  the stack being queried, never null
     * @param holder the entity holding it, or {@code null} for detached queries (JEI, tooltips,
     *               dropped items, block inventories)
     * @param level  the level produced by the previous modifier
     * @return the modified level
     */
    float modify(ItemStack stack, @Nullable LivingEntity holder, float level);

    /** Applies every modifier in order. */
    static float evalAll(ItemStack stack, @Nullable LivingEntity holder, float level,
                         List<HazardModifier> modifiers) {
        float result = level;
        for (HazardModifier modifier : modifiers) {
            result = modifier.modify(stack, holder, result);
        }
        return result;
    }
}
