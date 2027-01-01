package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;
import org.ffp.hbm1201nuclear.common.item.SetBonusArmorItem;

import java.util.List;

/**
 * Old {@code ItemModNightVision}: full powered sets get night vision while the HUD toggle is on.
 * The old mark in the armor NBT is kept so disabling the HUD removes only this effect.
 */
public class NightVisionModItem extends ArmorModItem {

    private static final String ACTIVE_KEY = "ITEM_MOD_NV_ACTIVE";

    public NightVisionModItem() {
        super(ArmorModType.HELMET_ONLY, true, false, false, false);
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (entity.level().isClientSide || !(entity instanceof Player player)) return;
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props == null) return;
        if (!hasFullPoweredSet(player)) return;

        if (props.hudEnabled()) {
            entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 15 * 20, 0,
                true, false, false));
            armor.getOrCreateTag().putBoolean(ACTIVE_KEY, true);
            if (entity.getRandom().nextInt(200) == 0) {
                armor.hurtAndBreak(1, entity, e -> {});
            }
        } else if (armor.hasTag() && armor.getTag().getBoolean(ACTIVE_KEY)) {
            entity.removeEffect(MobEffects.NIGHT_VISION);
            armor.getTag().remove(ACTIVE_KEY);
        }
    }

    private static boolean hasFullPoweredSet(Player player) {
        ItemStack chest = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
        return chest.getItem() instanceof SetBonusArmorItem set && set.hasFullSet(player);
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.night_vision")
            .withStyle(ChatFormatting.AQUA));
    }
}
