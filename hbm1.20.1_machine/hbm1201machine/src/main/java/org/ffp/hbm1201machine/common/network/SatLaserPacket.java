package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.common.satellite.SatelliteManager;

import java.util.function.Supplier;

/** C→S: "fire at X/Z" click from the satellite interface panel. */
public record SatLaserPacket(int x, int z, int freq) {

    public static void encode(SatLaserPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.x);
        buf.writeVarInt(msg.z);
        buf.writeVarInt(msg.freq);
    }

    public static SatLaserPacket decode(FriendlyByteBuf buf) {
        return new SatLaserPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SatLaserPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !SatCoordPacket.holdsChip(player, msg.freq)) {
                return;
            }
            Satellite satellite = SatelliteManager.get(player.serverLevel(), msg.freq);
            if (satellite != null && satellite.interfaceType() == SatelliteInterface.PANEL) {
                satellite.onClick(player.serverLevel(), msg.x, msg.z);
            }
        });
        context.setPacketHandled(true);
    }
}
