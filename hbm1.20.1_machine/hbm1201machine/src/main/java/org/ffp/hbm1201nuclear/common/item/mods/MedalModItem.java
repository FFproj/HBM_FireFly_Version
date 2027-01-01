package org.ffp.hbm1201nuclear.common.item.mods;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/** Old {@code ItemModMedal} (medal_liquidator): -10 RAD/s while worn. */
public class MedalModItem extends ArmorModItem {

    public MedalModItem() {
        super(ArmorModType.PLATE_ONLY, true, true, false, false);
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (entity.level().isClientSide) return;
        RadiationSystem.setDose(entity,
            Math.max(0.0D, RadiationSystem.dose(entity) - 0.5D));
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.literal("-10 RAD/s").withStyle(ChatFormatting.GOLD));
    }
}
