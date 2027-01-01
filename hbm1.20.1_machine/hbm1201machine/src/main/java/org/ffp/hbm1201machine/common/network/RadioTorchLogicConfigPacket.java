package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.ror.RadioTorchLogicBlockEntity;

import java.util.function.Supplier;

/** Client-to-server save payload for the logic torch. */
public record RadioTorchLogicConfigPacket(
    BlockPos pos,
    String channel,
    boolean polling,
    boolean descending,
    String[] mapping,
    int[] conditions
) {

    private static final int COUNT = RadioTorchLogicBlockEntity.ROW_COUNT;

    public RadioTorchLogicConfigPacket {
        mapping = fixed(mapping);
        conditions = fixed(conditions);
    }

    private static String[] fixed(String[] values) {
        String[] result = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            result[i] = values != null && i < values.length && values[i] != null
                ? values[i] : "";
        }
        return result;
    }

    private static int[] fixed(int[] values) {
        int[] result = new int[COUNT];
        if (values != null) System.arraycopy(values, 0, result, 0,
            Math.min(COUNT, values.length));
        return result;
    }

    public static void encode(RadioTorchLogicConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.channel == null ? "" : msg.channel, 64);
        buf.writeBoolean(msg.polling);
        buf.writeBoolean(msg.descending);
        for (int i = 0; i < COUNT; i++) {
            buf.writeUtf(msg.mapping[i], 64);
            buf.writeByte(msg.conditions[i]);
        }
    }

    public static RadioTorchLogicConfigPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String channel = buf.readUtf(64);
        boolean polling = buf.readBoolean();
        boolean descending = buf.readBoolean();
        String[] mapping = new String[COUNT];
        int[] conditions = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            mapping[i] = buf.readUtf(64);
            conditions[i] = buf.readByte();
        }
        return new RadioTorchLogicConfigPacket(pos, channel, polling, descending, mapping,
            conditions);
    }

    public static void handle(RadioTorchLogicConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RadioTorchLogicBlockEntity logic)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            logic.applyConfig(msg.channel, msg.polling, msg.descending, msg.mapping,
                msg.conditions);
        });
        context.setPacketHandled(true);
    }
}
