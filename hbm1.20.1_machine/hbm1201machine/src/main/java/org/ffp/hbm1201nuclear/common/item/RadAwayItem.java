package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code ItemSimpleConsumable#doRadaway}: gives the {@code radaway} potion for 140 / 350 /
 * 500 ticks, which removes 1 rad per tick (the effect is now a real {@code MobEffect}, so re-use
 * stacks the duration the same way the old potion did).
 */
public class RadAwayItem extends Item {

    private final int durationTicks;

    public RadAwayItem(int durationTicks) {
        super(properties());
        this.durationTicks = durationTicks;
    }

    /** Extracted so the constructor's super() argument holds no inline new (devmonitor trap). */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(16);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        ModEffects.giveRadAway(player, durationTicks);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
