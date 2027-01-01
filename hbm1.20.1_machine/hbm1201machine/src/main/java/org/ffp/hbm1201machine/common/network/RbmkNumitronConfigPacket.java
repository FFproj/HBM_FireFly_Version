package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.rbmk.RbmkNumitronBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkNumitronUnit;

import java.util.function.Supplier;

/** Client-to-server config for the two-line numitron panel. */
public record RbmkNumitronConfigPacket(
    BlockPos pos,
    int activeMask,
    int pollingMask,
    int shortenMask,
    int leadingZeroMask,
    String[] labels,
    String[] channels
) {

    private static final int COUNT = RbmkNumitronBlockEntity.UNIT_COUNT;

    public RbmkNumitronConfigPacket {
        labels = fixed(labels);
        channels = fixed(channels);
    }

    private static String[] fixed(String[] values) {
        String[] result = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            result[i] = values != null && i < values.length && values[i] != null
                ? values[i] : "";
        }
        return result;
    }

    public static void encode(RbmkNumitronConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.activeMask);
        buf.writeVarInt(msg.pollingMask);
        buf.writeVarInt(msg.shortenMask);
        buf.writeVarInt(msg.leadingZeroMask);
        for (int i = 0; i < COUNT; i++) {
            buf.writeUtf(msg.labels[i], 64);
            buf.writeUtf(msg.channels[i], 64);
        }
    }

    public static RbmkNumitronConfigPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int active = buf.readVarInt();
        int polling = buf.readVarInt();
        int shorten = buf.readVarInt();
        int leading = buf.readVarInt();
        String[] labels = new String[COUNT];
        String[] channels = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            labels[i] = buf.readUtf(64);
            channels[i] = buf.readUtf(64);
        }
        return new RbmkNumitronConfigPacket(pos, active, polling, shorten, leading,
            labels, channels);
    }

    public static void handle(RbmkNumitronConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RbmkNumitronBlockEntity display)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            display.applyConfig(msg.activeMask, msg.pollingMask, msg.shortenMask,
                msg.leadingZeroMask, msg.labels, msg.channels);
        });
        context.setPacketHandled(true);
    }
}
