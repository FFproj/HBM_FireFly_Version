package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/**
 * Old {@code ItemModShield} (australium_iii): adds shield capacity to the chest piece.
 * The shield pool itself lives on the player props and absorbs damage before armor mods.
 */
public class ShieldModItem extends ArmorModItem {

    private final float shield;

    public ShieldModItem(float shield) {
        super(ArmorModType.KEVLAR, false, true, false, false);
        this.shield = shield;
    }

    public float shield() {
        return shield;
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.shield",
            Math.round(shield * 10) * 0.1F)
            .withStyle(ChatFormatting.GOLD));
    }
}
