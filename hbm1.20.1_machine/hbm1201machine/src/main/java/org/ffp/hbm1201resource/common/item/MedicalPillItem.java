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
 * Always-edible medical pills: {@code pill_herbal} clears radiation and applies the old
 * confusion/weakness/slowness/poison package; {@code pill_red} applies the old death effect.
 * (Pill/RadAway iodine and radx already exist in the nuclear module.)
 */
public class MedicalPillItem extends Item {

    public enum Kind { HERBAL, RED }

    private final Kind kind;

    public MedicalPillItem(Kind kind) {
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
            if (kind == Kind.HERBAL) {
                player.removeEffect(ModEffects.RADIATION.get());
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 10 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10 * 60 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 10 * 60 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 5 * 20, 2));
            } else if (kind == Kind.RED) {
                player.addEffect(new MobEffectInstance(ModEffects.DEATH.get(), 60 * 60 * 20, 0));
            }
        }
        return result;
    }
}
