package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;
import org.ffp.hbm1201nuclear.common.item.PoweredArmorItem;
import org.ffp.hbm1201nuclear.common.item.SetBonusArmorItem;

import java.util.List;

/**
 * Old {@code ItemModPads}: fall-damage reduction. The static variant also trickle-charges a worn
 * powered suit while walking (old {@code pads_static}).
 */
public class PadsModItem extends ArmorModItem {

    private final float damageMod;
    private final boolean staticCharge;

    public PadsModItem(float damageMod, boolean staticCharge) {
        super(ArmorModType.BOOTS_ONLY, false, false, false, true);
        this.damageMod = damageMod;
        this.staticCharge = staticCharge;
    }

    @Override
    public void modDamage(LivingHurtEvent event, ItemStack armor) {
        if (event.getSource().is(DamageTypeTags.IS_FALL)) {
            event.setAmount(event.getAmount() * damageMod);
        }
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (!staticCharge || entity.level().isClientSide) return;
        if (!(entity instanceof Player player)) return;
        if (player.walkDist == player.walkDistO) return;
        if (!wearsFullPoweredSet(player)) return;

        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof PoweredArmorItem powered)) continue;
            int charge = powered.drain() / 2;
            if (charge == 0) charge = powered.consumption() / 40;
            if (charge <= 0) continue;
            powered.setCharge(stack, Math.min(powered.maxPower(),
                powered.getCharge(stack) + charge));
        }
    }

    /** Old {@code ArmorFSB.hasFSBArmorIgnoreCharge}. */
    private static boolean wearsFullPoweredSet(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof SetBonusArmorItem)) return false;
        var material = ((ArmorItem) chest.getItem()).getMaterial();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem armor)
                || armor.getMaterial() != material) {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        if (staticCharge) {
            return List.of(
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.pads.fall",
                    Math.round((1.0F - damageMod) * 100))
                    .withStyle(ChatFormatting.RED),
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.pads.charge")
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.pads.fall",
            Math.round((1.0F - damageMod) * 100)).withStyle(ChatFormatting.RED));
    }
}
