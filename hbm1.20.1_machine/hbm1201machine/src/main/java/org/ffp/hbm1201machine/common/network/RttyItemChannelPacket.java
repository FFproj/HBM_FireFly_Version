package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.item.ItemRttyDesignator;
import org.ffp.hbm1201machine.common.item.ItemRttyPager;

import java.util.function.Supplier;

/** Stores the RTTY channel on a pager/designator stack in the player's inventory. */
public record RttyItemChannelPacket(int slot, String channel) {

    public static void encode(RttyItemChannelPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slot);
        buf.writeUtf(msg.channel == null ? "" : msg.channel, 64);
    }

    public static RttyItemChannelPacket decode(FriendlyByteBuf buf) {
        return new RttyItemChannelPacket(buf.readVarInt(), buf.readUtf(64));
    }

    public static void handle(RttyItemChannelPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            if (msg.slot < 0 || msg.slot > 40) return;
            ItemStack stack = player.getInventory().getItem(msg.slot);
            String channel = msg.channel == null ? "" : msg.channel;
            if (stack.getItem() instanceof ItemRttyDesignator) {
                ItemRttyDesignator.setChannel(stack, channel);
            } else if (stack.getItem() instanceof ItemRttyPager) {
                ItemRttyPager.setChannel(stack, channel);
            } else {
                return;
            }
            player.getInventory().setChanged();
        });
        context.setPacketHandled(true);
    }
}
