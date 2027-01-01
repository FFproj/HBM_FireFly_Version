package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.item.DamageThresholdArmorItem;
import org.ffp.hbm1201nuclear.common.item.PoweredArmorItem;
import org.ffp.hbm1201nuclear.common.item.SetBonusArmorItem;

/**
 * Old suit combat hooks:
 * <ul>
 *   <li>{@code ArmorDNT}: a charged DNS set ignores non-explosion damage and turns explosions into
 *       0.1% damage;</li>
 *   <li>{@code ArmorTrenchmaster}: a full set blocks one attack in three (with a break sound) and
 *       negates self-inflicted explosion damage.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PoweredArmorEvents {

    private PoweredArmorEvents() {}

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof SetBonusArmorItem armor)) return;
        if (!armor.hasFullSet(player)) return;

        if (armor == ModItems.TRENCHMASTER_SET.chest().get()
            && event.getSource().is(DamageTypeTags.IS_EXPLOSION)
            && event.getSource().getEntity() == player) {
            // Old ArmorTrenchmaster.handleHurt: your own explosions do nothing.
            event.setAmount(0.0F);
            return;
        }

        if (armor == ModItems.DNS_SET.chest().get()
            && chest.getItem() instanceof PoweredArmorItem powered
            && powered.getCharge(chest) > 0) {
            if (event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
                event.setAmount(event.getAmount() * 0.001F);
            } else {
                event.setCanceled(true);
            }
        }
    }

    /** Old ArmorHat / ArmorNo9 flat damage threshold: small hits are blocked outright. */
    @SubscribeEvent
    public static void onThresholdAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!(helmet.getItem() instanceof DamageThresholdArmorItem shield)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        if (event.getAmount() > shield.threshold()) return;
        if (shield.breakSoundOnBlock()) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK,
                SoundSource.PLAYERS, 5.0F, 1.0F + player.getRandom().nextFloat() * 0.5F);
        }
        event.setCanceled(true);
    }

    /** Large hits still lose {@code threshold} damage while the helmet is worn. */
    @SubscribeEvent
    public static void onThresholdHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!(helmet.getItem() instanceof DamageThresholdArmorItem shield)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        event.setAmount(Math.max(0.0F, event.getAmount() - shield.threshold()));
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() != ModItems.TRENCHMASTER_SET.chest().get()) return;
        if (!(chest.getItem() instanceof SetBonusArmorItem armor) || !armor.hasFullSet(player)) {
            return;
        }
        if (player.getRandom().nextInt(3) != 0) return;

        // Old plink("random.break", 0.5, 1.0 + rand * 0.5).
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK,
            SoundSource.PLAYERS, 0.5F, 1.0F + player.getRandom().nextFloat() * 0.5F);
        event.setCanceled(true);
    }
}
