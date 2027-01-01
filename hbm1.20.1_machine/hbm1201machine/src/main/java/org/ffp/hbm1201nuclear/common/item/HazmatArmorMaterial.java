package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Old {@code MainRegistry.aMatHaz} / {@code aMatPaa} armor materials.
 *
 * <p>1.7.10 {@code EnumHelper.addArmorMaterial(name, maxDamageFactor, {helmet, chest, legs, boots},
 * enchantability)}: durability is {@code factor × 11/16/15/13}, defense is the array, toughness and
 * knockback resistance were not used. The material name carries the namespace so Forge resolves
 * {@code textures/models/armor/<name>_layer_1.png} inside the nuclear assets.</p>
 */
public final class HazmatArmorMaterial implements ArmorMaterial {

    private final String textureName;
    private final int durabilityFactor;
    private final int[] defense;
    private final int enchantment;

    public HazmatArmorMaterial(String textureName, int durabilityFactor, int[] defense,
                               int enchantment) {
        this.textureName = "hbm1201nuclear:" + textureName;
        this.durabilityFactor = durabilityFactor;
        this.defense = defense;
        this.enchantment = enchantment;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        int base = switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
        return durabilityFactor * base;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> defense[0];
            case CHESTPLATE -> defense[1];
            case LEGGINGS -> defense[2];
            case BOOTS -> defense[3];
        };
    }

    @Override
    public int getEnchantmentValue() {
        return enchantment;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public Ingredient getRepairIngredient() {
        // Old repair material was hazmat cloth, which is not ported yet.
        return Ingredient.EMPTY;
    }

    @Override
    public String getName() {
        return textureName;
    }

    @Override
    public float getToughness() {
        return 0.0F;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.0F;
    }
}
