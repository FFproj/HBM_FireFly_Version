package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.behavior.ResearchReactorBehavior;

import java.util.function.Supplier;

/** Old {@code receiveControl("level")}: sets the research reactor control-rod target. */
public record ResearchReactorControlPacket(BlockPos pos, double level) {

    public static void encode(ResearchReactorControlPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeDouble(msg.level);
    }

    public static ResearchReactorControlPacket decode(FriendlyByteBuf buf) {
        return new ResearchReactorControlPacket(buf.readBlockPos(), buf.readDouble());
    }

    public static void handle(ResearchReactorControlPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof MachineBlockEntity machine)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 40.0D * 40.0D) return;
            if (machine.behavior() instanceof ResearchReactorBehavior reactor) {
                reactor.setTarget(msg.level);
                machine.setChanged();
            }
        });
        context.setPacketHandled(true);
    }
}
