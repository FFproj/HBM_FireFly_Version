package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code ItemPill} iodine branch: cures the symptoms of radiation sickness and removes the
 * custom radiation potion (the accumulated dose is not cleared).
 */
public class IodinePillItem extends Item {

    public IodinePillItem() {
        super(properties());
    }

    /** Extracted so the constructor's super() argument holds no inline new (devmonitor trap). */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(16);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        player.removeEffect(MobEffects.BLINDNESS);
        player.removeEffect(MobEffects.CONFUSION);
        player.removeEffect(MobEffects.DIG_SLOWDOWN);
        player.removeEffect(MobEffects.HUNGER);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.WITHER);
        player.removeEffect(ModEffects.RADIATION.get());

        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
