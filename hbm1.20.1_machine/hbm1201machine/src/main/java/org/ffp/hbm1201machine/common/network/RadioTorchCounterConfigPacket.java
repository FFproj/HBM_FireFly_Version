package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.ror.RadioTorchCounterBlockEntity;

import java.util.function.Supplier;

/** Client-to-server save payload for the counter torch. */
public record RadioTorchCounterConfigPacket(
    BlockPos pos,
    boolean polling,
    String[] channels
) {

    private static final int COUNT = RadioTorchCounterBlockEntity.CHANNEL_COUNT;

    public RadioTorchCounterConfigPacket {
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

    public static void encode(RadioTorchCounterConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.polling);
        for (int i = 0; i < COUNT; i++) buf.writeUtf(msg.channels[i], 64);
    }

    public static RadioTorchCounterConfigPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean polling = buf.readBoolean();
        String[] channels = new String[COUNT];
        for (int i = 0; i < COUNT; i++) channels[i] = buf.readUtf(64);
        return new RadioTorchCounterConfigPacket(pos, polling, channels);
    }

    public static void handle(RadioTorchCounterConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RadioTorchCounterBlockEntity counter)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            counter.applyConfig(msg.channels, msg.polling);
        });
        context.setPacketHandled(true);
    }
}
