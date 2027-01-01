package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.rbmk.RbmkGraphBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkGraphUnit;

import java.util.function.Supplier;

/** Client-to-server config for the two-channel graph panel. */
public record RbmkGraphConfigPacket(
    BlockPos pos,
    int activeMask,
    int pollingMask,
    String[] labels,
    String[] channels,
    int minBoundMask,
    long[] mins,
    int maxBoundMask,
    long[] maxs
) {

    private static final int COUNT = RbmkGraphBlockEntity.UNIT_COUNT;

    public RbmkGraphConfigPacket {
        labels = fixed(labels);
        channels = fixed(channels);
        mins = fixed(mins);
        maxs = fixed(maxs);
    }

    private static String[] fixed(String[] values) {
        String[] result = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            result[i] = values != null && i < values.length && values[i] != null
                ? values[i] : "";
        }
        return result;
    }

    private static long[] fixed(long[] values) {
        long[] result = new long[COUNT];
        if (values != null) System.arraycopy(values, 0, result, 0,
            Math.min(COUNT, values.length));
        return result;
    }

    public static void encode(RbmkGraphConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.activeMask);
        buf.writeVarInt(msg.pollingMask);
        for (int i = 0; i < COUNT; i++) {
            buf.writeUtf(msg.labels[i], 64);
            buf.writeUtf(msg.channels[i], 64);
        }
        buf.writeVarInt(msg.minBoundMask);
        for (int i = 0; i < COUNT; i++) buf.writeLong(msg.mins[i]);
        buf.writeVarInt(msg.maxBoundMask);
        for (int i = 0; i < COUNT; i++) buf.writeLong(msg.maxs[i]);
    }

    public static RbmkGraphConfigPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int active = buf.readVarInt();
        int polling = buf.readVarInt();
        String[] labels = new String[COUNT];
        String[] channels = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            labels[i] = buf.readUtf(64);
            channels[i] = buf.readUtf(64);
        }
        int minBound = buf.readVarInt();
        long[] mins = new long[COUNT];
        for (int i = 0; i < COUNT; i++) mins[i] = buf.readLong();
        int maxBound = buf.readVarInt();
        long[] maxs = new long[COUNT];
        for (int i = 0; i < COUNT; i++) maxs[i] = buf.readLong();
        return new RbmkGraphConfigPacket(pos, active, polling, labels, channels,
            minBound, mins, maxBound, maxs);
    }

    public static void handle(RbmkGraphConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RbmkGraphBlockEntity graph)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            graph.applyConfig(msg.activeMask, msg.pollingMask, msg.labels,
                msg.channels, msg.minBoundMask, msg.mins, msg.maxBoundMask, msg.maxs);
        });
        context.setPacketHandled(true);
    }
}
