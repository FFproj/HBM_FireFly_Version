package com.fireflytech.core.api.hazard;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One hazard of a stack: a type, a base amount and the modifiers that rescale it.
 *
 * <p>Entries are registered through {@link HazardData}; {@link HazardRegistry#of(ItemStack)}
 * returns the resolved entries for a stack (modifiers still unevaluated).</p>
 */
public final class HazardEntry {

    private final HazardType type;
    private final float amount;
    private final List<HazardModifier> modifiers = new ArrayList<>();

    public HazardEntry(HazardType type, float amount) {
        if (type == null) throw new IllegalArgumentException("hazard type must not be null");
        this.type = type;
        this.amount = amount;
    }

    public static HazardEntry of(HazardType type, float amount) {
        return new HazardEntry(type, amount);
    }

    /** Adds a modifier and returns this entry (fluent, like the old {@code addMod}). */
    public HazardEntry withModifier(HazardModifier modifier) {
        if (modifier != null) modifiers.add(modifier);
        return this;
    }

    public HazardType type() {
        return type;
    }

    /** The registered base amount, before modifiers. */
    public float amount() {
        return amount;
    }

    public List<HazardModifier> modifiers() {
        return modifiers;
    }

    /**
     * The level after evaluating every modifier.
     *
     * @param holder entity holding the stack, or {@code null} for detached queries
     */
    public float level(ItemStack stack, @Nullable LivingEntity holder) {
        if (modifiers.isEmpty()) return amount;
        return HazardModifier.evalAll(stack, holder, amount, modifiers);
    }

    /** Copy with every base amount scaled (old {@code HazardEntry.clone(mult)}). */
    public HazardEntry scaled(float multiplier) {
        HazardEntry copy = new HazardEntry(type, amount * multiplier);
        copy.modifiers.addAll(modifiers);
        return copy;
    }
}
