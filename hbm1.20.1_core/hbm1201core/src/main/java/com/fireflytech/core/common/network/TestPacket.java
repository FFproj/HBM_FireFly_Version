package com.fireflytech.core.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.FireFlyTechCore;

import java.util.function.Supplier;

/** Ping packet used to verify the network channel end-to-end. */
public final class TestPacket {

    private final String message;

    public TestPacket(String message) {
        this.message = message;
    }

    public static void encode(TestPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.message);
    }

    public static TestPacket decode(FriendlyByteBuf buf) {
        return new TestPacket(buf.readUtf());
    }

    public static void handle(TestPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            FireFlyTechCore.LOGGER.info("[fireflytechcore] received test packet: {}", msg.message);
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                sender.displayClientMessage(Component.literal("[fireflytechcore] " + msg.message), false);
            }
        });
        context.setPacketHandled(true);
    }
}
