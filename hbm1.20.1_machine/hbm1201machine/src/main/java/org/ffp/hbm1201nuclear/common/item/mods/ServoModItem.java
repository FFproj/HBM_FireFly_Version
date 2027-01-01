package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/**
 * Old {@code ItemModServos}: chest servos add haste and melee damage, leg servos add jump and
 * movement speed. {@code desh} is the stronger tier.
 */
public class ServoModItem extends ArmorModItem {

    private final boolean desh;

    public ServoModItem(boolean desh) {
        super(ArmorModType.SERVOS, false, true, true, false);
        this.desh = desh;
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (entity.level().isClientSide) return;
        if (!(armor.getItem() instanceof ArmorItem item)) return;
        if (item.getType() == ArmorItem.Type.CHESTPLATE) {
            entity.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, desh ? 2 : 0,
                true, false, false));
        } else if (item.getType() == ArmorItem.Type.LEGGINGS) {
            entity.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, desh ? 2 : 1,
                true, false, false));
        }
    }

    @Override
    public void applyAttributes(Player player, ItemStack armor, int armorSlot) {
        if (!(armor.getItem() instanceof ArmorItem item)) return;
        if (item.getType() == ArmorItem.Type.CHESTPLATE) {
            ArmorModHandler.addModifier(player, Attributes.ATTACK_DAMAGE, armorSlot,
                "NTM Armor Mod Servos", desh ? 1.5D : 0.5D,
                AttributeModifier.Operation.MULTIPLY_BASE);
        } else if (item.getType() == ArmorItem.Type.LEGGINGS) {
            ArmorModHandler.addModifier(player, Attributes.MOVEMENT_SPEED, armorSlot,
                "NTM Armor Mod Servos", desh ? 0.5D : 0.25D,
                AttributeModifier.Operation.MULTIPLY_BASE);
        }
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(
            Component.translatable(desh
                    ? "tooltip.hbm1201nuclear.armor_mod.servo.chest_desh"
                    : "tooltip.hbm1201nuclear.armor_mod.servo.chest_iron")
                .withStyle(ChatFormatting.DARK_PURPLE),
            Component.translatable(desh
                    ? "tooltip.hbm1201nuclear.armor_mod.servo.legs_desh"
                    : "tooltip.hbm1201nuclear.armor_mod.servo.legs_iron")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
