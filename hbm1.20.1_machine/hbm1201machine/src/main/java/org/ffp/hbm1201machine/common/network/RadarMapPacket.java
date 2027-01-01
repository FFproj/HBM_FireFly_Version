package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.client.radar.RadarMapClientData;

import java.util.function.Supplier;

/**
 * S→C terrain-map slice, old {@code TileEntityMachineRadarNT#serialize}: 100 map cells (half a
 * row of the 200x200 map) per tick, cycling through 400 rows; a {@code clear} packet resets the
 * client buffer. Only sent while the player has the radar menu open (see the viewer set in
 * {@code RadarBehavior}).
 */
public record RadarMapPacket(BlockPos pos, boolean clear, int row, byte[] data) {

    public RadarMapPacket {
        data = data == null ? new byte[0] : data;
    }

    public static void encode(RadarMapPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.clear);
        buf.writeVarInt(msg.row);
        buf.writeByteArray(msg.data);
    }

    public static RadarMapPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean clear = buf.readBoolean();
        int row = buf.readVarInt();
        byte[] data = buf.readByteArray();
        return new RadarMapPacket(pos, clear, row, data);
    }

    public static void handle(RadarMapPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> RadarMapClientData.accept(msg)));
        context.setPacketHandled(true);
    }
}
