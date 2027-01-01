package com.fireflytech.core.api.hazard;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Armor/equipment → radiation resistance; the 1.20.1 counterpart of the old
 * {@code com.hbm.handler.HazmatRegistry}.
 *
 * <p>Resistance is additive over the worn pieces and follows the old formula: the fraction of
 * ambient radiation that gets through is {@code 10^-resistance}, so a single value of {@code 1.0}
 * blocks 90% and {@code 3.0} blocks 99.9%.</p>
 *
 * <p>The old hard-coded per-slot weights are exposed as constants and
 * {@link #slotWeight(EquipmentSlot)} so the content module multiplies the same way
 * ({@code hazYellow * HELMET}, ...). Values above 1 are allowed and mean "practically immune".</p>
 */
public final class HazmatRegistry {

    /** NBT key for per-stack cladding added by armor mods (old {@code hfr_cladding}). */
    public static final String NBT_CLADDING = "hbm_cladding";

    public static final double HELMET = 0.2D;
    public static final double CHEST = 0.4D;
    public static final double LEGS = 0.3D;
    public static final double BOOTS = 0.1D;

    private static final Map<Item, Double> ITEMS = new HashMap<>();
    private static final Map<TagKey<Item>, Double> TAGS = new HashMap<>();

    /** Optional content-mod hook for temporary resistance buffs (old radx potion, +0.2). */
    public interface BonusProvider {
        double bonus(LivingEntity entity);
    }

    private static BonusProvider bonusProvider;

    private HazmatRegistry() {}

    // ------------------------------------------------------------------ registration

    public static void register(Item item, double resistance) {
        if (item != null) ITEMS.put(item, resistance);
    }

    /** Fallback for whole material families; an explicit item registration still wins. */
    public static void register(TagKey<Item> tag, double resistance) {
        if (tag != null) TAGS.put(tag, resistance);
    }

    public static void clear() {
        ITEMS.clear();
        TAGS.clear();
    }

    /**
     * Installs the temporary-buff hook. The old {@code HazmatRegistry#getResistance} added 0.2
     * while the {@code radx} potion was active; the content module supplies that value here so the
     * core registry stays free of content-specific effect storage.
     */
    public static void installBonusProvider(BonusProvider provider) {
        bonusProvider = provider;
    }

    // ------------------------------------------------------------------ queries

    /** Resistance of one stack: the item's value, else the best matching tag, plus cladding. */
    public static double stackResistance(ItemStack stack) {
        if (stack.isEmpty()) return 0.0D;
        Double value = ITEMS.get(stack.getItem());
        if (value == null) {
            double best = 0.0D;
            for (Map.Entry<TagKey<Item>, Double> entry : TAGS.entrySet()) {
                if (stack.is(entry.getKey()) && entry.getValue() > best) best = entry.getValue();
            }
            value = best;
        }
        return value + getCladding(stack);
    }

    /** Summed resistance of everything worn (old {@code getResistance(EntityPlayer)}). */
    public static double resistance(LivingEntity entity) {
        double result = 0.0D;
        for (ItemStack stack : entity.getArmorSlots()) {
            result += stackResistance(stack);
        }
        if (bonusProvider != null) {
            result += bonusProvider.bonus(entity);
        }
        return result;
    }

    /** Fraction of ambient radiation that passes through the entity's protection, in [0, 1]. */
    public static double attenuation(LivingEntity entity) {
        return attenuation(resistance(entity));
    }

    public static double attenuation(double resistance) {
        return Math.pow(10.0D, -resistance);
    }

    /** Protection in percent, for tooltips and HUDs. */
    public static double protectionPercent(LivingEntity entity) {
        return (1.0D - attenuation(entity)) * 100.0D;
    }

    // ------------------------------------------------------------------ cladding

    public static double getCladding(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains(NBT_CLADDING)) return 0.0D;
        return stack.getTag().getFloat(NBT_CLADDING);
    }

    public static void setCladding(ItemStack stack, double value) {
        if (stack.isEmpty()) return;
        if (value <= 0.0D) {
            if (stack.hasTag()) stack.getTag().remove(NBT_CLADDING);
            return;
        }
        stack.getOrCreateTag().putFloat(NBT_CLADDING, (float) value);
    }

    // ------------------------------------------------------------------ slot weights

    /** The old per-slot weight, or 0 for hands/other slots. */
    public static double slotWeight(EquipmentSlot slot) {
        if (slot == null) return 0.0D;
        return switch (slot) {
            case HEAD -> HELMET;
            case CHEST -> CHEST;
            case LEGS -> LEGS;
            case FEET -> BOOTS;
            default -> 0.0D;
        };
    }
}
