package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/**
 * The quirky legacy foods: cotton candy, TEM flakes, pancake, loop stew, bomb waffle and vegan
 * schnitzel. Battery charging on the pancake scans every inventory item's Forge energy capability.
 */
public class SpecialFoodItem extends Item {

    public enum Kind {
        COTTON_CANDY(5, 0.25F, true),
        TEM_FLAKES(0, 0.0F, true),
        PANCAKE(20, 1.0F, true),
        LOOP_STEW(10, 0.5F, false),
        BOMB_WAFFLE(20, 1.0F, false),
        SCHNITZEL_VEGAN(0, 0.0F, false);

        private final int nutrition;
        private final float saturation;
        private final boolean alwaysEat;

        Kind(int nutrition, float saturation, boolean alwaysEat) {
            this.nutrition = nutrition;
            this.saturation = saturation;
            this.alwaysEat = alwaysEat;
        }
    }

    private final Kind kind;

    public SpecialFoodItem(Kind kind) {
        super(properties(kind));
        this.kind = kind;
    }

    private static Properties properties(Kind kind) {
        FoodProperties.Builder builder = new FoodProperties.Builder()
            .nutrition(kind.nutrition)
            .saturationMod(kind.saturation);
        if (kind.alwaysEat) builder.alwaysEat();
        return new Item.Properties().food(builder.build());
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (level.isClientSide || !(entity instanceof Player player)) return result;
        switch (kind) {
            case COTTON_CANDY -> {
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 15 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.WITHER, 5 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 25 * 20, 2));
            }
            case TEM_FLAKES -> player.heal(2.0F);
            case PANCAKE -> chargeBatteries(player);
            case LOOP_STEW -> {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 20, 2));
                return new ItemStack(Items.BOWL);
            }
            case SCHNITZEL_VEGAN -> {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 10 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 30 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 3 * 60 * 20, 4));
                player.addEffect(new MobEffectInstance(MobEffects.WITHER, 3 * 20, 0));
                player.setSecondsOnFire(5);
            }
            case BOMB_WAFFLE -> {
            }
        }
        return result;
    }

    private static void chargeBatteries(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            stack.getCapability(ForgeCapabilities.ENERGY).ifPresent(energy -> {
                int room = energy.getMaxEnergyStored() - energy.getEnergyStored();
                if (room > 0) energy.receiveEnergy(room, false);
            });
        }
    }
}
