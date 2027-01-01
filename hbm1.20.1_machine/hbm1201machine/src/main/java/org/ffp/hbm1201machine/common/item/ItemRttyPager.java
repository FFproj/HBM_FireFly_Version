package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemRTTYPager}: shows every fresh signal on the bound channel as an action-bar
 * message; {@code selfdestruct} explodes the carrier and consumes the pager.
 */
public class ItemRttyPager extends Item {

    public static final String KEY_CHANNEL = "chan";

    public ItemRttyPager(Properties properties) {
        super(properties.stacksTo(1));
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
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot,
                              boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        String channel = channel(stack);
        if (channel.isEmpty()) return;
        RttySystem.Channel signal = RttySystem.listen(level, channel);
        if (signal == null || signal.stamp() < RttySystem.currentTick() - 1L) return;

        String message = String.valueOf(signal.signal());
        if ("selfdestruct".equals(message)) {
            stack.shrink(1);
            level.explode(null, player.getX(), player.getY() + player.getBbHeight() / 2.0D,
                player.getZ(), 5.0F, Level.ExplosionInteraction.TNT);
            return;
        }
        int alive = player.tickCount % 1000;
        player.displayClientMessage(Component.literal(
            "[ " + channel + " (" + alive + ") ] " + message), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player,
                                                  InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            int slot = hand == InteractionHand.MAIN_HAND
                ? player.getInventory().selected : 40;
            String channel = channel(stack);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> org.ffp.hbm1201machine.client.RttyItemScreenOpener.open(
                    slot, channel));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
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
