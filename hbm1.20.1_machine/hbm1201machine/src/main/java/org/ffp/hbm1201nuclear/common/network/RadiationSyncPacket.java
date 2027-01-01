package org.ffp.hbm1201nuclear.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201nuclear.client.radiation.RadiationClientHandler;

import java.util.function.Supplier;

/**
 * S→C: the player's radiation state once per second (dose, ambient field at the player, hazmat
 * protection). Drives the HUD bar and the geiger click; the server stays authoritative.
 */
public record RadiationSyncPacket(float dose, float ambient, float protection) {

    public static void encode(RadiationSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.dose);
        buf.writeFloat(msg.ambient);
        buf.writeFloat(msg.protection);
    }

    public static RadiationSyncPacket decode(FriendlyByteBuf buf) {
        return new RadiationSyncPacket(buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(RadiationSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> RadiationClientHandler.handleSync(msg)));
        context.setPacketHandled(true);
    }
}
