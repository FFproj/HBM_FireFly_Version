package org.ffp.hbm1201machine.common.network;

import com.fireflytech.core.common.network.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;

import java.util.function.Supplier;

/** Client → server: set the launch table's target column and optionally fire. */
public record LaunchTablePacket(BlockPos pos, int targetX, int targetZ, boolean launch) {

    public static void encode(LaunchTablePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.targetX);
        buf.writeVarInt(msg.targetZ);
        buf.writeBoolean(msg.launch);
    }

    public static LaunchTablePacket decode(FriendlyByteBuf buf) {
        return new LaunchTablePacket(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(),
            buf.readBoolean());
    }

    public static void handle(LaunchTablePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer player = context.getSender();
        context.enqueueWork(() -> {
            if (player == null) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 64.0D * 64.0D) {
                return;
            }
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (be instanceof LaunchTableBlockEntity table) {
                table.setTarget(msg.targetX, msg.targetZ);
                if (msg.launch) table.launch();
            }
        });
        context.setPacketHandled(true);
    }
}
