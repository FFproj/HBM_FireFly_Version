package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.rbmk.RbmkAutoControlRodBlockEntity;

import java.util.function.Supplier;

/** Old auto-control panel: four curve values plus the interpolation mode. */
public record RbmkAutoControlPacket(
    BlockPos pos,
    double levelUpper,
    double levelLower,
    double heatUpper,
    double heatLower,
    int function
) {

    public static void encode(RbmkAutoControlPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeDouble(msg.levelUpper);
        buf.writeDouble(msg.levelLower);
        buf.writeDouble(msg.heatUpper);
        buf.writeDouble(msg.heatLower);
        buf.writeVarInt(msg.function);
    }

    public static RbmkAutoControlPacket decode(FriendlyByteBuf buf) {
        return new RbmkAutoControlPacket(buf.readBlockPos(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt());
    }

    public static void handle(RbmkAutoControlPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RbmkAutoControlRodBlockEntity rod)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            rod.applyCurve(msg.levelUpper, msg.levelLower, msg.heatUpper,
                msg.heatLower, msg.function);
        });
        context.setPacketHandled(true);
    }
}
