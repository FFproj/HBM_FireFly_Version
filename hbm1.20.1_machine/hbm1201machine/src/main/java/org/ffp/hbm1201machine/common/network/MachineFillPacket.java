package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client asks the server to fill a machine's input slots with the items of one recipe. */
public record MachineFillPacket(int containerId, ResourceLocation recipeId, int module) {

    public static void encode(MachineFillPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeResourceLocation(msg.recipeId);
        buf.writeVarInt(msg.module);
    }

    public static MachineFillPacket decode(FriendlyByteBuf buf) {
        return new MachineFillPacket(buf.readVarInt(), buf.readResourceLocation(),
            buf.readVarInt());
    }

    public static void handle(MachineFillPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> MachineFillServerHandler.handleFill(context.getSender(), msg));
        context.setPacketHandled(true);
    }
}
