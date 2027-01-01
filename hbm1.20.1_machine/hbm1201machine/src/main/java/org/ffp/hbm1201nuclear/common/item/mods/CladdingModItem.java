package org.ffp.hbm1201nuclear.common.item.mods;

import com.fireflytech.core.api.hazard.HazmatRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/**
 * Old {@code ItemModCladding}: a radiation-cladding plate. The value lands in the core
 * {@link HazmatRegistry#NBT_CLADDING} key, which the radiation engine already reads per stack.
 */
public class CladdingModItem extends ArmorModItem {

    private final double rad;

    public CladdingModItem(double rad) {
        super(ArmorModType.CLADDING, true, true, true, true);
        this.rad = rad;
    }

    public double rad() {
        return rad;
    }

    @Override
    public void onInstalled(ItemStack armor, ItemStack mod) {
        HazmatRegistry.setCladding(armor, rad);
    }

    @Override
    public void onRemoved(ItemStack armor, ItemStack mod) {
        HazmatRegistry.setCladding(armor, 0.0D);
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.cladding", rad)
            .withStyle(ChatFormatting.YELLOW));
    }
}
