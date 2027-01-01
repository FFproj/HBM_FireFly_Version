package org.ffp.hbm1201nuclear.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.event.PlayerPropsEvents;

import java.util.function.Supplier;

/**
 * C→S: old {@code KeybindPacket}. Sent only when a tracked key changes state; the server keeps the
 * authoritative key mask for jetpack thrust and dash.
 */
public record PlayerKeyPacket(int key, boolean pressed) {

    public static void encode(PlayerKeyPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.key);
        buf.writeBoolean(msg.pressed);
    }

    public static PlayerKeyPacket decode(FriendlyByteBuf buf) {
        return new PlayerKeyPacket(buf.readUnsignedByte(), buf.readBoolean());
    }

    public static void handle(PlayerKeyPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            HbmPlayerProps.Key[] keys = HbmPlayerProps.Key.values();
            if (player == null || msg.key < 0 || msg.key >= keys.length) return;
            PlayerPropsEvents.handleKey(player, keys[msg.key], msg.pressed);
        });
        context.setPacketHandled(true);
    }
}
