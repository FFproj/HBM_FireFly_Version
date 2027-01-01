package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;

import java.util.function.Supplier;

/**
 * Client picker -> server: set (or clear) the fluid filter stored on the held filter item.
 * {@code spec} is {@code fluid:<id>} / {@code tag:<id>}, or empty to clear.
 */
public record SetFilterSpecPacket(int hand, String spec) {

    public static void encode(SetFilterSpecPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.hand);
        buf.writeUtf(msg.spec, 128);
    }

    public static SetFilterSpecPacket decode(FriendlyByteBuf buf) {
        return new SetFilterSpecPacket(buf.readVarInt(), buf.readUtf(128));
    }

    public static void handle(SetFilterSpecPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            InteractionHand hand = msg.hand == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof FluidIdentifierItem)) return;
            FluidIdentifierItem.setSpec(stack, msg.spec.isBlank() ? null : msg.spec);
            player.getInventory().setChanged();
        });
        context.setPacketHandled(true);
    }
}
