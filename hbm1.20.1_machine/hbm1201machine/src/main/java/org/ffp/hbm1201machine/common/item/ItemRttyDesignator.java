package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemRTTYDesignator}: broadcasts the coordinates of the block face you are looking
 * at. Sneak-right-click edits the channel, right-click transmits {@code x:y:z}.
 */
public class ItemRttyDesignator extends Item {

    public static final String KEY_CHANNEL = "chan";

    public ItemRttyDesignator(Properties properties) {
        super(properties);
    }

    public static String channel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(KEY_CHANNEL);
    }

    public static void setChannel(ItemStack stack, String channel) {
        stack.getOrCreateTag().putString(KEY_CHANNEL,
            channel == null ? "" : channel.substring(0, Math.min(31, channel.length())));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player,
                                                  InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            if (player.isShiftKeyDown()) {
                openScreen(player, hand);
            }
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);

        String channel = channel(stack);
        if (channel.isEmpty()) return InteractionResultHolder.fail(stack);
        BlockHitResult hit = (BlockHitResult) player.pick(300.0D, 1.0F, false);
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        net.minecraft.core.BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
        RttySystem.broadcast(level, channel,
            pos.getX() + ":" + pos.getY() + ":" + pos.getZ());
        return InteractionResultHolder.success(stack);
    }

    private static void openScreen(Player player, InteractionHand hand) {
        int slot = hand == InteractionHand.MAIN_HAND
            ? player.getInventory().selected : 40;
        String channel = channel(player.getItemInHand(hand));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> org.ffp.hbm1201machine.client.RttyItemScreenOpener.open(slot, channel));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        String channel = channel(stack);
        tooltip.add(Component.literal(channel.isEmpty() ? "No channel set!"
            : "Channel: " + channel).withStyle(channel.isEmpty()
            ? ChatFormatting.RED : ChatFormatting.YELLOW));
    }
}
