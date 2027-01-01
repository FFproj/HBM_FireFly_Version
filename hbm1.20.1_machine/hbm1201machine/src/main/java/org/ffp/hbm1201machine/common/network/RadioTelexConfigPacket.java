package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.ror.RadioTelexBlockEntity;

import java.util.function.Supplier;

/** Client-to-server save/command payload for the RTTY telex. */
public record RadioTelexConfigPacket(
    BlockPos pos,
    String txChannel,
    String rxChannel,
    String[] txBuffer,
    String command
) {

    private static final int COUNT = RadioTelexBlockEntity.LINE_COUNT;

    public RadioTelexConfigPacket {
        txBuffer = fixed(txBuffer);
    }

    private static String[] fixed(String[] values) {
        String[] result = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            result[i] = values != null && i < values.length && values[i] != null
                ? values[i] : "";
        }
        return result;
    }

    public static void encode(RadioTelexConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.txChannel == null ? "" : msg.txChannel, 64);
        buf.writeUtf(msg.rxChannel == null ? "" : msg.rxChannel, 64);
        buf.writeUtf(msg.command == null ? "" : msg.command, 16);
        for (int i = 0; i < COUNT; i++) buf.writeUtf(msg.txBuffer[i], 128);
    }

    public static RadioTelexConfigPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String tx = buf.readUtf(64);
        String rx = buf.readUtf(64);
        String command = buf.readUtf(16);
        String[] txBuffer = new String[COUNT];
        for (int i = 0; i < COUNT; i++) txBuffer[i] = buf.readUtf(128);
        return new RadioTelexConfigPacket(pos, tx, rx, txBuffer, command);
    }

    public static void handle(RadioTelexConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RadioTelexBlockEntity telex)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            telex.applyConfig(msg.txChannel, msg.rxChannel, msg.txBuffer);
            if (!msg.command.isEmpty()) telex.command(msg.command);
        });
        context.setPacketHandled(true);
    }
}
