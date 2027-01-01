package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.behavior.ReactorControlBehavior;

import java.util.function.Supplier;

/** Old {@code receiveControl}: function selection or the four curve parameters. */
public record ReactorControlPacket(BlockPos pos, int function, double levelUpper,
                                   double levelLower, double heatUpper, double heatLower) {

    public static void encode(ReactorControlPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeByte(msg.function);
        buf.writeDouble(msg.levelUpper);
        buf.writeDouble(msg.levelLower);
        buf.writeDouble(msg.heatUpper);
        buf.writeDouble(msg.heatLower);
    }

    public static ReactorControlPacket decode(FriendlyByteBuf buf) {
        return new ReactorControlPacket(buf.readBlockPos(), buf.readByte(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(ReactorControlPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof MachineBlockEntity machine)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 40.0D * 40.0D) return;
            if (machine.behavior() instanceof ReactorControlBehavior control) {
                if (msg.function >= 0) control.setFunction(msg.function);
                else control.setParams(msg.levelUpper, msg.levelLower,
                    msg.heatUpper, msg.heatLower);
                machine.setChanged();
            }
        });
        context.setPacketHandled(true);
    }
}
