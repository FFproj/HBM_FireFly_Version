package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity;

import java.util.function.Supplier;

/**
 * Client to server console action: set the selected control rods' extraction level, assign a
 * colour group, cycle/assign a status screen, SCRAM, or cycle a selected boiler's compressor.
 */
public record RbmkConsoleControlPacket(
    BlockPos pos,
    int action,
    double level,
    int color,
    int screen,
    long[] selection
) {

    public RbmkConsoleControlPacket {
        if (selection == null) {
            selection = new long[RbmkConsoleBlockEntity.WORDS];
        } else {
            selection = selection.clone();
        }
    }

    public static void encode(RbmkConsoleControlPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.action);
        buf.writeDouble(msg.level);
        buf.writeByte(msg.color);
        buf.writeByte(msg.screen);
        buf.writeVarInt(msg.selection.length);
        for (long word : msg.selection) buf.writeLong(word);
    }

    public static RbmkConsoleControlPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int action = buf.readVarInt();
        double level = buf.readDouble();
        int color = buf.readByte();
        int screen = buf.readByte();
        int length = Math.min(16, buf.readVarInt());
        long[] selection = new long[length];
        for (int i = 0; i < length; i++) selection[i] = buf.readLong();
        return new RbmkConsoleControlPacket(pos, action, level, color, screen, selection);
    }

    public static void handle(RbmkConsoleControlPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RbmkConsoleBlockEntity console)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            console.applyControl(msg.action, msg.level, msg.color, msg.screen,
                msg.selection);
        });
        context.setPacketHandled(true);
    }
}
