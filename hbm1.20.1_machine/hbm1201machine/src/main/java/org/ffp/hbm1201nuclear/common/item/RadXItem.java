package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code ItemPill} radx branch: gives the {@code radx} potion for 3 minutes, which the old
 * {@code HazmatRegistry#getResistance} turned into a flat +0.2 radiation resistance.
 *
 * <p>The resistance is supplied through {@code HazmatRegistry.installBonusProvider}, which checks
 * for the {@link ModEffects#RADX} effect.</p>
 */
public class RadXItem extends Item {

    /** Old potion duration: 3 minutes. */
    public static final int DURATION = 3 * 60 * 20;
    /** Old {@code HazmatRegistry}: {@code res += 0.2F} while radx is active. */
    public static final double RESISTANCE = 0.2D;

    public RadXItem() {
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

        ModEffects.giveRadX(player, DURATION);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
