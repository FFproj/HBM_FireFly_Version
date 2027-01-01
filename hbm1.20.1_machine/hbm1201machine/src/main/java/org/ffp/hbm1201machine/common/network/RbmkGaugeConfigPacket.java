package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.rbmk.RbmkGaugeBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkGaugeUnit;

import java.util.function.Supplier;

/** Client-to-server save payload for the four-channel RBMK gauge panel. */
public record RbmkGaugeConfigPacket(
    BlockPos pos,
    int activeMask,
    int pollingMask,
    int[] colors,
    String[] labels,
    String[] channels,
    long[] mins,
    long[] maxs
) {

    private static final int COUNT = RbmkGaugeBlockEntity.UNIT_COUNT;

    public RbmkGaugeConfigPacket {
        colors = fixed(colors, COUNT);
        labels = fixed(labels, COUNT);
        channels = fixed(channels, COUNT);
        mins = fixed(mins, COUNT);
        maxs = fixed(maxs, COUNT);
    }

    private static int[] fixed(int[] values, int count) {
        int[] result = new int[count];
        if (values != null) System.arraycopy(values, 0, result, 0,
            Math.min(count, values.length));
        return result;
    }

    private static long[] fixed(long[] values, int count) {
        long[] result = new long[count];
        if (values != null) System.arraycopy(values, 0, result, 0,
            Math.min(count, values.length));
        return result;
    }

    private static String[] fixed(String[] values, int count) {
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = values != null && i < values.length && values[i] != null
                ? values[i] : "";
        }
        return result;
    }

    public static void encode(RbmkGaugeConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.activeMask);
        buf.writeVarInt(msg.pollingMask);
        for (int i = 0; i < COUNT; i++) {
            buf.writeInt(msg.colors[i]);
            buf.writeUtf(msg.labels[i], 64);
            buf.writeUtf(msg.channels[i], 64);
            buf.writeLong(msg.mins[i]);
            buf.writeLong(msg.maxs[i]);
        }
    }

    public static RbmkGaugeConfigPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int active = buf.readVarInt();
        int polling = buf.readVarInt();
        int[] colors = new int[COUNT];
        String[] labels = new String[COUNT];
        String[] channels = new String[COUNT];
        long[] mins = new long[COUNT];
        long[] maxs = new long[COUNT];
        for (int i = 0; i < COUNT; i++) {
            colors[i] = buf.readInt();
            labels[i] = buf.readUtf(64);
            channels[i] = buf.readUtf(64);
            mins[i] = buf.readLong();
            maxs[i] = buf.readLong();
        }
        return new RbmkGaugeConfigPacket(pos, active, polling, colors, labels,
            channels, mins, maxs);
    }

    public static void handle(RbmkGaugeConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RbmkGaugeBlockEntity gauge)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            gauge.applyConfig(msg.activeMask, msg.pollingMask, msg.colors,
                msg.labels, msg.channels, msg.mins, msg.maxs);
        });
        context.setPacketHandled(true);
    }
}
