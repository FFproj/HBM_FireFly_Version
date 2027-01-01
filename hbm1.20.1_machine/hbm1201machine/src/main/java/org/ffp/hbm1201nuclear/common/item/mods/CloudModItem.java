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

/**
 * Old {@code ItemModCloud} (bottled_cloud): +12.5% speed and three dashes, shared with the
 * bismuth dash system (old {@code IArmorModDash}).
 */
public class CloudModItem extends ArmorModItem {

    public CloudModItem() {
        super(ArmorModType.PLATE_ONLY, false, true, false, false);
    }

    @Override
    public void applyAttributes(Player player, ItemStack armor, int armorSlot) {
        ArmorModHandler.addModifier(player, Attributes.MOVEMENT_SPEED, armorSlot,
            "CLOUD SPEED", 0.125D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public int dashes() {
        return 3;
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.cloud")
            .withStyle(ChatFormatting.WHITE));
    }
}
