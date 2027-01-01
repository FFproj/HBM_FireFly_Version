package org.ffp.hbm1201resource.common.item;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201resource.common.init.ModItems;

/**
 * Old {@code ItemRag} (rag):
 * <ul>
 *   <li>right-click converts one cloth into {@code rag_piss};</li>
 *   <li>in the old game a dropped rag turned into {@code rag_damp} in water. The port keeps the
 *       same result but triggers it on right-click while standing in water / clicking water,
 *       avoiding a per-item-entity tick hook.</li>
 * </ul>
 */
public class RagItem extends Item {

    public RagItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.getFluidState(context.getClickedPos()).is(FluidTags.WATER)) {
            transform(context.getPlayer(), context.getHand(), "rag_damp");
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        transform(player, hand, player.isInWater() ? "rag_damp" : "rag_piss");
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    private static void transform(Player player, InteractionHand hand, String resultId) {
        if (player == null || player.level().isClientSide) return;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) return;
        var resultObject = ModItems.LEGACY_M5_ITEMS.get(resultId);
        if (resultObject == null) return;
        Item resultItem = resultObject.get();
        if (resultItem == null) return;
        stack.shrink(1);
        ItemStack result = new ItemStack(resultItem);
        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
    }
}
