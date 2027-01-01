package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.client.network.NetworkAnalyzerClientHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-bound highlight for the network analyzer. The server collects node positions and a
 * colour; the client spawns particles. Common code only touches {@link DistExecutor} so dedicated
 * servers never load the client handler.
 */
public record NetworkAnalyzerPacket(List<BlockPos> positions, int color) {

    public static void encode(NetworkAnalyzerPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.positions.size());
        for (BlockPos pos : msg.positions) buf.writeBlockPos(pos);
        buf.writeInt(msg.color);
    }

    public static NetworkAnalyzerPacket decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<BlockPos> positions = new ArrayList<>(count);
        for (int i = 0; i < count; i++) positions.add(buf.readBlockPos());
        return new NetworkAnalyzerPacket(List.copyOf(positions), buf.readInt());
    }

    public static void handle(NetworkAnalyzerPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> NetworkAnalyzerClientHandler.highlight(msg.positions, msg.color)));
        context.setPacketHandled(true);
    }
}
