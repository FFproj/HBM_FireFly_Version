package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.ror.RadioTorchReceiverBlockEntity;

import java.util.function.Supplier;

/** Client-to-server save payload for the receiver torch. */
public record RadioTorchReceiverConfigPacket(
    BlockPos pos,
    String channel,
    boolean polling,
    boolean customMap,
    String[] mapping
) {

    private static final int COUNT = RadioTorchReceiverBlockEntity.MAPPING_COUNT;

    public RadioTorchReceiverConfigPacket {
        mapping = fixed(mapping);
    }

    private static String[] fixed(String[] values) {
        String[] result = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            result[i] = values != null && i < values.length && values[i] != null
                ? values[i] : "";
        }
        return result;
    }

    public static void encode(RadioTorchReceiverConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.channel == null ? "" : msg.channel, 64);
        buf.writeBoolean(msg.polling);
        buf.writeBoolean(msg.customMap);
        for (int i = 0; i < COUNT; i++) buf.writeUtf(msg.mapping[i], 64);
    }

    public static RadioTorchReceiverConfigPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String channel = buf.readUtf(64);
        boolean polling = buf.readBoolean();
        boolean customMap = buf.readBoolean();
        String[] mapping = new String[COUNT];
        for (int i = 0; i < COUNT; i++) mapping[i] = buf.readUtf(64);
        return new RadioTorchReceiverConfigPacket(pos, channel, polling, customMap, mapping);
    }

    public static void handle(RadioTorchReceiverConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RadioTorchReceiverBlockEntity receiver)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            receiver.applyConfig(msg.channel, msg.polling, msg.customMap, msg.mapping);
        });
        context.setPacketHandled(true);
    }
}
