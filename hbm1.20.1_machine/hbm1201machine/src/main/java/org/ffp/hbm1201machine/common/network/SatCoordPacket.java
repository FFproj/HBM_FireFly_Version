package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.common.satellite.SatelliteManager;

import java.util.function.Supplier;

/** C→S: coordinate action from the satellite interface/coordinate screen. */
public record SatCoordPacket(int x, int y, int z, int freq) {

    public static void encode(SatCoordPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.x);
        buf.writeVarInt(msg.y);
        buf.writeVarInt(msg.z);
        buf.writeVarInt(msg.freq);
    }

    public static SatCoordPacket decode(FriendlyByteBuf buf) {
        return new SatCoordPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
            buf.readVarInt());
    }

    public static void handle(SatCoordPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !holdsChip(player, msg.freq)) {
                return;
            }
            Satellite satellite = SatelliteManager.get(player.serverLevel(), msg.freq);
            if (satellite != null && satellite.interfaceType() == SatelliteInterface.COORD) {
                satellite.onCoordAction(player.serverLevel(), player, msg.x, msg.y, msg.z);
            }
        });
        context.setPacketHandled(true);
    }

    static boolean holdsChip(ServerPlayer player, int freq) {
        return chipFreq(player.getMainHandItem()) == freq || chipFreq(player.getOffhandItem()) == freq;
    }

    private static int chipFreq(ItemStack stack) {
        return stack.getItem() instanceof ISatChip ? ISatChip.getFreqS(stack) : -1;
    }
}
