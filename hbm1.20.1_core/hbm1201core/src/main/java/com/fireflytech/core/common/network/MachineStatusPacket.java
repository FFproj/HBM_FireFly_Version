package com.fireflytech.core.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-bound look-overlay snapshot for machines (old HBM {@code ILookOverlay} style, moved to
 * core in 分析/242 §1.1). The server owns the state; the client only renders the strings.
 */
public record MachineStatusPacket(BlockPos pos, String title, List<String> lines) {

    private static final int MAX_LINES = 16;
    private static final int MAX_LENGTH = 256;

    public static void encode(MachineStatusPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(clip(msg.title, 128));
        buf.writeVarInt(msg.lines.size());
        for (String line : msg.lines) buf.writeUtf(clip(line, MAX_LENGTH));
    }

    public static MachineStatusPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String title = buf.readUtf(128);
        int count = Math.min(buf.readVarInt(), MAX_LINES);
        List<String> lines = new ArrayList<>(count);
        for (int i = 0; i < count; i++) lines.add(buf.readUtf(MAX_LENGTH));
        return new MachineStatusPacket(pos, title, List.copyOf(lines));
    }

    public static void handle(MachineStatusPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> com.fireflytech.core.client.network.MachineStatusClientHandler.show(
                msg.pos, msg.title, msg.lines)));
        context.setPacketHandled(true);
    }

    private static String clip(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
