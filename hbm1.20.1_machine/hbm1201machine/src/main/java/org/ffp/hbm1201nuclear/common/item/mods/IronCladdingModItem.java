package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/** Old {@code ItemModIron}: +0.5 knockback resistance. */
public class IronCladdingModItem extends ArmorModItem {

    public IronCladdingModItem() {
        super(ArmorModType.CLADDING, true, true, true, true);
    }

    @Override
    public void applyAttributes(Player player, ItemStack armor, int armorSlot) {
        ArmorModHandler.addModifier(player, Attributes.KNOCKBACK_RESISTANCE, armorSlot,
            "NTM Armor Mod Knockback", 0.5D, AttributeModifier.Operation.ADDITION);
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.iron_cladding")
            .withStyle(ChatFormatting.WHITE));
    }
}
