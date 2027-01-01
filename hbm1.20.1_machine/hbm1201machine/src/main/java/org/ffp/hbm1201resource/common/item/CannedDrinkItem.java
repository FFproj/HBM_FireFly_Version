package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201resource.common.init.ModItems;

/**
 * Old {@code ItemEnergy.makeCan}: canned soft drinks. Drinking returns the empty can and the
 * pull ring; no bottle opener is needed.
 */
public class CannedDrinkItem extends Item {

    public enum Kind { SMART, CREATURE, REDBOMB, MRSUGAR, OVERCHARGE, LUNA, BEPIS, BREEN, MUG }

    private final Kind kind;

    public CannedDrinkItem(Kind kind) {
        super(properties());
        this.kind = kind;
    }

    private static Properties properties() {
        return new Item.Properties().food(new FoodProperties.Builder()
            .nutrition(0)
            .saturationMod(0.0F)
            .alwaysEat()
            .build());
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof Player player) {
            apply(player, kind);
            giveOrDrop(player, new ItemStack(ModItems.CAN_EMPTY.get()));
            giveOrDrop(player, new ItemStack(ModItems.RING_PULL.get()));
        }
        return result;
    }

    private static void apply(Player player, Kind kind) {
        int t30 = 30 * 20;
        switch (kind) {
            case SMART, OVERCHARGE -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t30, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t30, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, t30, 0));
            }
            case CREATURE -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t30, 0));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t30, 2));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, t30, 1));
            }
            case REDBOMB -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t30, 0));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, t30, 2));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, t30, 1));
            }
            case MRSUGAR -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t30, 0));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, t30, 1));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, t30, 2));
            }
            case LUNA -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t30, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t30, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, t30, 1));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, t30, 2));
            }
            case BEPIS -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t30, 3));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t30, 3));
            }
            case BREEN -> player.addEffect(
                new MobEffectInstance(MobEffects.CONFUSION, t30, 0));
            case MUG -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 3 * 60 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60 * 20, 2));
            }
        }
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
