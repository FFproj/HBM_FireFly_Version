package org.ffp.hbm1201nuclear.common.item.mods;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.ArrayList;
import java.util.List;

/**
 * The old one-effect {@code ItemMod*}"extra" pieces, grouped into one class:
 * {@code ItemModPolish}, {@code Bandaid}, {@code Serum}, {@code Quartz}, {@code MorningGlory},
 * {@code Ink}, {@code Bathwater}, {@code Milk}, {@code WD40} and {@code ItemModCard} (QoS).
 */
public class UtilityModItem extends ArmorModItem {

    public enum Utility {
        POLISH,
        BANDAID,
        SERUM,
        QUARTZ,
        MORNING_GLORY,
        INK,
        BATHWATER,
        BATHWATER_MK2,
        MILK,
        WD40,
        CARD_QOS
    }

    private final Utility utility;

    public UtilityModItem(Utility utility) {
        super(utility == Utility.CARD_QOS ? ArmorModType.HELMET_ONLY : ArmorModType.EXTRA,
            true, true, utility != Utility.CARD_QOS, utility != Utility.CARD_QOS);
        this.utility = utility;
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (entity.level().isClientSide) return;
        switch (utility) {
            case SERUM -> {
                if (entity.hasEffect(MobEffects.POISON)) {
                    entity.removeEffect(MobEffects.POISON);
                    entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 4,
                        true, false, false));
                }
            }
            case MORNING_GLORY -> entity.removeEffect(MobEffects.WITHER);
            case MILK -> {
                List<net.minecraft.world.effect.MobEffect> harmful = new ArrayList<>();
                for (MobEffectInstance effect : entity.getActiveEffects()) {
                    if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                        harmful.add(effect.getEffect());
                    }
                }
                for (var effect : harmful) entity.removeEffect(effect);
            }
            default -> {
            }
        }
    }

    @Override
    public void modDamage(LivingHurtEvent event, ItemStack armor) {
        LivingEntity entity = event.getEntity();
        switch (utility) {
            case POLISH -> {
                if (entity.getRandom().nextInt(20) == 0) event.setAmount(0.0F);
            }
            case BANDAID -> {
                if (entity.getRandom().nextInt(100) < 3) {
                    event.setAmount(0.0F);
                    entity.heal(entity.getMaxHealth());
                }
            }
            case QUARTZ -> {
                if (!entity.level().isClientSide) {
                    RadiationSystem.setDose(entity,
                        Math.max(0.0D, RadiationSystem.dose(entity) - 10.0D));
                }
            }
            case MORNING_GLORY -> {
                if (!entity.level().isClientSide && entity.getRandom().nextInt(20) == 0) {
                    entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4,
                        true, false, false));
                }
            }
            case INK -> {
                if (entity.getRandom().nextInt(10) == 0) {
                    event.setAmount(0.0F);
                    if (!entity.level().isClientSide) {
                        entity.spawnAtLocation(new ItemStack(
                            entity.getRandom().nextInt(10) == 0 ? Items.DANDELION : Items.POPPY));
                    }
                }
            }
            case BATHWATER -> poisonAttacker(event, 200, 2);
            case BATHWATER_MK2 -> poisonAttacker(event, 200, 4);
            case WD40 -> {
                if (!entity.level().isClientSide && armor.getDamageValue() > 0
                    && entity.getRandom().nextInt(5) != 0) {
                    armor.setDamageValue(armor.getDamageValue() - 1);
                }
            }
            case CARD_QOS -> {
                if (entity instanceof Player player && entity.getRandom().nextInt(3) == 0) {
                    plink(player);
                    event.setAmount(0.0F);
                    event.setCanceled(true);
                }
            }
            default -> {
            }
        }
    }

    /** Old bathwater: poison/wither whoever hit you. */
    private void poisonAttacker(LivingHurtEvent event, int duration, int amplifier) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            attacker.addEffect(new MobEffectInstance(
                utility == Utility.BATHWATER ? MobEffects.POISON : MobEffects.WITHER,
                duration, amplifier, true, false, false));
        }
    }

    /** Old {@code HbmPlayerProps.plink}: 10-tick cooldown per player. */
    private static void plink(Player player) {
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props == null || props.plinkCooldown() > 0) return;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.5F,
            1.0F + player.getRandom().nextFloat() * 0.5F);
        props.setPlinkCooldown(10);
    }

    @Override
    public void applyAttributes(Player player, ItemStack armor, int armorSlot) {
        if (utility == Utility.WD40) {
            ArmorModHandler.addModifier(player, Attributes.MAX_HEALTH, armorSlot,
                "NTM Armor Mod Health", 4.0D, AttributeModifier.Operation.ADDITION);
        }
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return switch (utility) {
            case POLISH -> List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.polish")
                .withStyle(ChatFormatting.BLUE));
            case BANDAID -> List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.bandaid")
                .withStyle(ChatFormatting.RED));
            case SERUM -> List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.serum")
                .withStyle(ChatFormatting.GREEN));
            case QUARTZ -> List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.quartz")
                .withStyle(ChatFormatting.DARK_GRAY));
            case MORNING_GLORY -> List.of(
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.morning_glory")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            case INK -> List.of(
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.ink.damage").withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.ink.flowers").withStyle(ChatFormatting.LIGHT_PURPLE));
            case BATHWATER -> List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.bathwater")
                .withStyle(ChatFormatting.BLUE));
            case BATHWATER_MK2 -> List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.bathwater_mk2")
                .withStyle(ChatFormatting.GREEN));
            case MILK -> List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.milk")
                .withStyle(ChatFormatting.WHITE));
            case WD40 -> List.of(
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.wd40")
                    .withStyle(ChatFormatting.BLUE));
            case CARD_QOS -> List.of(
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.power").withStyle(ChatFormatting.RED),
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.power_desc")
                    .withStyle(ChatFormatting.RED));
        };
    }
}
