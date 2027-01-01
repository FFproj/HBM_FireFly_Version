package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.fireflytech.core.common.radiation.RadiationExposure;
import org.ffp.hbm1201resource.common.init.ModItems;

/**
 * Old {@code ItemEnergy.makeBottle}: Nuka-Cola family drinks. Requires the bottle opener,
 * returns the empty bottle and its bottle cap, and heals/buffs with a radiation dose.
 */
public class EnergyDrinkItem extends Item {

    public enum Kind { NUKA, CHERRY, QUANTUM, SPARKLE, RAD, KORL, FRITZ }

    private final Kind kind;

    public EnergyDrinkItem(Kind kind) {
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!hasOpener(player)) return InteractionResultHolder.fail(player.getItemInHand(hand));
        return super.use(level, player, hand);
    }

    private static boolean hasOpener(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.BOTTLE_OPENER.get())) return true;
        }
        return false;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof Player player) {
            apply(level, player);
            giveOrDrop(player, new ItemStack(capItem()));
            giveOrDrop(player, new ItemStack(containerItem()));
        }
        return result;
    }

    private void apply(Level level, Player player) {
        switch (kind) {
            case NUKA -> {
                player.heal(4.0F);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30 * 20, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 30 * 20, 1));
                RadiationExposure.contaminateBypass(player, 5.0F);
            }
            case CHERRY -> {
                player.heal(6.0F);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 30 * 20, 2));
                RadiationExposure.contaminateBypass(player, 5.0F);
            }
            case QUANTUM -> {
                player.heal(10.0F);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30 * 20, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30 * 20, 1));
                RadiationExposure.contaminateBypass(player, 15.0F);
            }
            case SPARKLE -> {
                player.heal(10.0F);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120 * 20, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 120 * 20, 1));
                RadiationExposure.contaminateBypass(player, 5.0F);
            }
            case RAD -> {
                player.heal(10.0F);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120 * 20, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 120 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120 * 20, 4));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 120 * 20, 1));
                RadiationExposure.contaminateBypass(player, 15.0F);
            }
            case KORL -> {
                player.heal(6.0F);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30 * 20, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 30 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30 * 20, 2));
            }
            case FRITZ -> {
                player.heal(6.0F);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30 * 20, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 30 * 20, 2));
            }
        }
    }

    private Item capItem() {
        return switch (kind) {
            case NUKA, CHERRY -> ModItems.CAP_NUKA.get();
            case QUANTUM -> ModItems.CAP_QUANTUM.get();
            case SPARKLE -> ModItems.CAP_SPARKLE.get();
            case RAD -> org.ffp.hbm1201nuclear.common.init.ModItems.CAP_RAD.get();
            case KORL -> ModItems.CAP_KORL.get();
            case FRITZ -> ModItems.CAP_FRITZ.get();
        };
    }

    private Item containerItem() {
        return kind == Kind.KORL || kind == Kind.FRITZ
            ? ModItems.BOTTLE2_EMPTY.get() : ModItems.BOTTLE_EMPTY.get();
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
