package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.ror.RadioTorchControllerBlockEntity;

import java.util.function.Supplier;

/** Client-to-server save payload for the single-channel RTTY controller. */
public record RadioTorchControllerConfigPacket(
    BlockPos pos,
    boolean polling,
    String channel
) {

    public static void encode(RadioTorchControllerConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.polling);
        buf.writeUtf(msg.channel == null ? "" : msg.channel, 64);
    }

    public static RadioTorchControllerConfigPacket decode(FriendlyByteBuf buf) {
        return new RadioTorchControllerConfigPacket(buf.readBlockPos(), buf.readBoolean(),
            buf.readUtf(64));
    }

    public static void handle(RadioTorchControllerConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RadioTorchControllerBlockEntity controller)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            controller.applyConfig(msg.polling, msg.channel);
        });
        context.setPacketHandled(true);
    }
}
