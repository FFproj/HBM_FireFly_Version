package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.fireflytech.core.common.radiation.RadiationExposure;

/**
 * Remaining legacy drinks: coffee, radium coffee and the (explosive) chocolate milk.
 */
public class SpecialDrinkItem extends Item {

    public enum Kind { COFFEE, COFFEE_RADIUM, CHOCOLATE_MILK }

    private final Kind kind;

    public SpecialDrinkItem(Kind kind) {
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
        if (level.isClientSide || !(entity instanceof Player player)) return result;
        if (kind == Kind.COFFEE) {
            player.heal(10.0F);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 2));
        } else if (kind == Kind.COFFEE_RADIUM) {
            player.heal(10.0F);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 2));
            RadiationExposure.contaminateBypass(player, 500.0F);
        } else {
            // Old joke item: drinking chocolate milk creates a large explosion.
            level.explode(null, player.getX(), player.getY() + player.getBbHeight() / 2.0D,
                player.getZ(), 50.0F, Level.ExplosionInteraction.BLOCK);
        }
        return result;
    }
}
