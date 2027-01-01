package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Simple ported 1.7.10 food: nutrition/saturation plus optional always-edible and fixed potion
 * effects. The quirky food-specific behaviours (battery charging, vomiting particles, key payout)
 * stay with their dedicated batches.
 */
public class LegacyFoodItem extends Item {

    public LegacyFoodItem(String id, int nutrition, float saturation, boolean alwaysEat,
                          List<MobEffectInstance> effects) {
        super(properties(nutrition, saturation, alwaysEat, effects));
    }

    private static Properties properties(int nutrition, float saturation, boolean alwaysEat,
                                         List<MobEffectInstance> effects) {
        FoodProperties.Builder builder = new FoodProperties.Builder()
            .nutrition(nutrition)
            .saturationMod(saturation);
        if (alwaysEat) builder.alwaysEat();
        for (MobEffectInstance effect : effects) {
            builder.effect(() -> new MobEffectInstance(effect.getEffect(), effect.getDuration(),
                effect.getAmplifier()), 1.0F);
        }
        return new Item.Properties().food(builder.build());
    }
}
