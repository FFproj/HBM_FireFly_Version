package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;
import org.ffp.hbm1201nuclear.common.item.PoweredArmorItem;
import org.ffp.hbm1201resource.common.blockentity.TeslaBlockEntity;

import java.util.List;

/**
 * 1094: old {@code ItemModTesla} (back_tesla, Back-Mounted Tesla Coil). A chestplate armor mod:
 * while the wearer has a full powered/electric suit, it zaps every valid target within 5 blocks
 * every tick like a tesla coil. When the discharge hits anything, there is a 1-in-5 chance to
 * drain the suit one hit's worth of battery (old {@code dischargeBattery(armor, consumption)}).
 */
public class BackTeslaModItem extends ArmorModItem {

    public BackTeslaModItem() {
        super(ArmorModType.PLATE_ONLY, false, true, false, false);
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (!(entity.level() instanceof ServerLevel level) || !(entity instanceof Player player)) {
            return;
        }
        if (!(armor.getItem() instanceof PoweredArmorItem powered)
            || !powered.hasFullSet(player)) {
            return;
        }
        List<Vec3> targets = TeslaBlockEntity.zap(level, entity.getX(),
            entity.getY() + 1.25D, entity.getZ(), 5.0D, entity);
        if (!targets.isEmpty() && entity.getRandom().nextInt(5) == 0) {
            powered.discharge(armor, powered.consumption());
        }
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.back_tesla")
            .withStyle(ChatFormatting.YELLOW));
    }
}
