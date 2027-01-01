package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/**
 * Old {@code ItemModObsidian}: "makes dropped armor indestructible". The old handler simply kept
 * the dropped piece alive; here a dropped armor entity carrying this mod is made invulnerable
 * (lava/fire/cactus cannot delete it).
 */
public class ObsidianCladdingModItem extends ArmorModItem {

    public ObsidianCladdingModItem() {
        super(ArmorModType.CLADDING, true, true, true, true);
    }

    /** True when the dropped stack is armor with this mod in the cladding slot. */
    public static boolean protects(ItemEntity entity) {
        ItemStack stack = entity.getItem();
        ItemStack mod = ArmorModHandler.modOf(stack, ArmorModType.CLADDING);
        return mod.getItem() instanceof ObsidianCladdingModItem;
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.obsidian_cladding")
            .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
