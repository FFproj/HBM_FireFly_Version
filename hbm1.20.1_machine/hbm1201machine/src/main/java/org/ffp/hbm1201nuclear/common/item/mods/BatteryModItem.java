package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/**
 * Old {@code ItemModBattery}: multiplies the armor piece's FE capacity (1.25 / 1.5 / 2).
 * The powered-armor item reads the installed mod in {@code PoweredArmorItem#maxPowerFor}.
 */
public class BatteryModItem extends ArmorModItem {

    private final double multiplier;

    public BatteryModItem(double multiplier) {
        super(ArmorModType.BATTERY, true, true, true, true);
        this.multiplier = multiplier;
    }

    public double multiplier() {
        return multiplier;
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.battery", multiplier)
            .withStyle(ChatFormatting.AQUA));
    }
}
