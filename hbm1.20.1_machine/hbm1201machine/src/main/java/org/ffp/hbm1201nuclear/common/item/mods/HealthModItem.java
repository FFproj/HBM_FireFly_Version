package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/** Old {@code ItemModHealth}: bonus max health while worn. */
public class HealthModItem extends ArmorModItem {

    private final float health;

    public HealthModItem(float health) {
        super(ArmorModType.EXTRA, false, true, false, false);
        this.health = health;
    }

    @Override
    public void applyAttributes(Player player, ItemStack armor, int armorSlot) {
        ArmorModHandler.addModifier(player, Attributes.MAX_HEALTH, armorSlot,
            "NTM Armor Mod Health", health, AttributeModifier.Operation.ADDITION);
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.health",
            Math.round(health * 10) * 0.1F)
            .withStyle(ChatFormatting.RED));
    }
}
