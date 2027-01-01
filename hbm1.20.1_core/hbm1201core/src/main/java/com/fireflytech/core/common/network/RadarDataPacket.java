package com.fireflytech.core.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.api.radar.RadarTarget;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server -> client target list for one radar display. Core-owned since CMD-303 so addon screens and
 * first-party screens share the same packet and client cache.
 */
public record RadarDataPacket(
    BlockPos pos,
    boolean linked,
    int refX,
    int refY,
    int refZ,
    int range,
    List<RadarTarget> targets
) {

    public RadarDataPacket {
        targets = targets == null ? List.of() : List.copyOf(targets);
    }

    public static void encode(RadarDataPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.linked);
        buf.writeVarInt(msg.refX);
        buf.writeVarInt(msg.refY);
        buf.writeVarInt(msg.refZ);
        buf.writeVarInt(msg.range);
        buf.writeVarInt(msg.targets.size());
        for (RadarTarget target : msg.targets) target.write(buf);
    }

    public static RadarDataPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean linked = buf.readBoolean();
        int refX = buf.readVarInt();
        int refY = buf.readVarInt();
        int refZ = buf.readVarInt();
        int range = buf.readVarInt();
        int count = Math.min(128, buf.readVarInt());
        List<RadarTarget> targets = new ArrayList<>(count);
        for (int i = 0; i < count; i++) targets.add(RadarTarget.read(buf));
        return new RadarDataPacket(pos, linked, refX, refY, refZ, range, targets);
    }

    public static void handle(RadarDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> com.fireflytech.core.client.radar.RadarClientData.put(msg)));
        context.setPacketHandled(true);
    }
}
