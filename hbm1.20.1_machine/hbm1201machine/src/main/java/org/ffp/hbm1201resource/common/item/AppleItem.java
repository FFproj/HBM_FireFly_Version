package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Legacy metal apples. The old item used metadata for nugget/ingot/block tiers; the port
 * registers one item per tier and keeps the three effect packages.
 */
public class AppleItem extends Item {

    public enum Kind {
        LEAD_NUGGET(5, 0.0F), LEAD_INGOT(5, 0.0F), LEAD_BLOCK(5, 0.0F),
        SA_NUGGET(20, 100.0F), SA_INGOT(20, 100.0F), SA_BLOCK(20, 100.0F),
        EUPHEMIUM(20, 100.0F);

        private final int nutrition;
        private final float saturation;

        Kind(int nutrition, float saturation) {
            this.nutrition = nutrition;
            this.saturation = saturation;
        }
    }

    private final Kind kind;

    public AppleItem(Kind kind) {
        super(properties(kind));
        this.kind = kind;
    }

    private static Properties properties(Kind kind) {
        return new Item.Properties().food(new FoodProperties.Builder()
            .nutrition(kind.nutrition)
            .saturationMod(kind.saturation)
            .alwaysEat()
            .build());
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (level.isClientSide || !(entity instanceof Player player)) return result;
        switch (kind) {
            case LEAD_NUGGET -> player.addEffect(new MobEffectInstance(
                ModEffects.LEAD.get(), 15 * 20, 2));
            case LEAD_INGOT -> player.addEffect(new MobEffectInstance(
                ModEffects.LEAD.get(), 60 * 20, 4));
            case LEAD_BLOCK -> player.hurt(level.damageSources().magic(), 500.0F);
            case SA_NUGGET -> {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 4));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 0));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0));
            }
            case SA_INGOT -> {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 4));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 4));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 4));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 1200, 2));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 2));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 1200, 4));
                player.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 1200, 9));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 4));
                player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 1200, 9));
            }
            case SA_BLOCK -> permanent(player, new MobEffectInstance(
                MobEffects.REGENERATION, 1, 4));
            case EUPHEMIUM -> permanent(player, new MobEffectInstance(
                MobEffects.DAMAGE_RESISTANCE, 1, 120));
        }
        if (kind == Kind.SA_BLOCK) {
            permanent(player, new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1, 1));
            permanent(player, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1, 0));
            permanent(player, new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1, 9));
            permanent(player, new MobEffectInstance(MobEffects.DIG_SPEED, 1, 4));
            permanent(player, new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1, 3));
            permanent(player, new MobEffectInstance(MobEffects.JUMP, 1, 4));
            permanent(player, new MobEffectInstance(MobEffects.HEALTH_BOOST, 1, 24));
            permanent(player, new MobEffectInstance(MobEffects.ABSORPTION, 1, 14));
            permanent(player, new MobEffectInstance(MobEffects.SATURATION, 1, 99));
        } else if (kind == Kind.EUPHEMIUM) {
            permanent(player, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1, 0));
            permanent(player, new MobEffectInstance(MobEffects.SATURATION, 1, 120));
        }
        return result;
    }

    /** Applies an effect with the largest practical duration (old Integer.MAX_VALUE). */
    private static void permanent(Player player, MobEffectInstance template) {
        player.addEffect(new MobEffectInstance(template.getEffect(), Integer.MAX_VALUE,
            template.getAmplifier(), false, false, true));
    }
}
