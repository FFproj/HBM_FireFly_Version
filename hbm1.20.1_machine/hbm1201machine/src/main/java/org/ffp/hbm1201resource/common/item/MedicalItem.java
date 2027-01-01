package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201nuclear.common.init.ModEffects;
import org.ffp.hbm1201resource.common.init.ModItems;

/**
 * Legacy medical consumables: the metal syringes (stimpak/medx/psycho/super/taint) return an
 * empty syringe, while radaway variants and the med bag are single-use.
 */
public class MedicalItem extends Item {

    public enum Kind { STIMPAK, MEDX, PSYCHO, SUPER, TAINT, RADAWAY, RADAWAY_STRONG, RADAWAY_FLUSH, MED_BAG }

    private final Kind kind;

    public Kind kind() {
        return kind;
    }

    public MedicalItem(Kind kind) {
        super(properties());
        this.kind = kind;
    }

    private static Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) apply(level, player);
        player.getCooldowns().addCooldown(this, 100);
        if (kind.ordinal() <= Kind.TAINT.ordinal()) {
            return syringeResult(level, player, stack);
        }
        stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    private void apply(Level level, Player player) {
        switch (kind) {
            case STIMPAK -> player.heal(5.0F);
            case MEDX -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                4 * 60 * 20, 2));
            case PSYCHO -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2 * 60 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2 * 60 * 20, 0));
            }
            case SUPER -> {
                player.heal(25.0F);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10 * 20, 0));
            }
            case TAINT -> {
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 60 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 5 * 20, 0));
            }
            case RADAWAY -> player.addEffect(new MobEffectInstance(ModEffects.RADAWAY.get(), 14, 9));
            case RADAWAY_STRONG -> player.addEffect(
                new MobEffectInstance(ModEffects.RADAWAY.get(), 35, 9));
            case RADAWAY_FLUSH -> player.addEffect(
                new MobEffectInstance(ModEffects.RADAWAY.get(), 50, 19));
            case MED_BAG -> {
                player.setHealth(player.getMaxHealth());
                player.removeEffect(MobEffects.BLINDNESS);
                player.removeEffect(MobEffects.CONFUSION);
                player.removeEffect(MobEffects.DIG_SLOWDOWN);
                player.removeEffect(MobEffects.HUNGER);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(ModEffects.RADIATION.get());
            }
        }
    }

    private static InteractionResultHolder<ItemStack> syringeResult(Level level, Player player,
                                                                   ItemStack stack) {
        ItemStack result = stack;
        if (stack.getCount() <= 1) {
            result = new ItemStack(ModItems.SYRINGE_METAL_EMPTY.get());
        } else {
            stack.shrink(1);
            ItemStack empty = new ItemStack(ModItems.SYRINGE_METAL_EMPTY.get());
            if (!player.getInventory().add(empty)) player.drop(empty, false);
        }
        return InteractionResultHolder.success(result);
    }
}
