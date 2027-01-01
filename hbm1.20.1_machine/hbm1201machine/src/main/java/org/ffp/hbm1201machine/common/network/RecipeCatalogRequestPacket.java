package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client asks for the recipe catalog once when a machine screen opens. */
public record RecipeCatalogRequestPacket(int containerId) {

    public static void encode(RecipeCatalogRequestPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
    }

    public static RecipeCatalogRequestPacket decode(FriendlyByteBuf buf) {
        return new RecipeCatalogRequestPacket(buf.readVarInt());
    }

    public static void handle(RecipeCatalogRequestPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() ->
            RecipeCatalogServerHandler.handleRequest(context.getSender(), msg.containerId));
        context.setPacketHandled(true);
    }
}
