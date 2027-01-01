package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.behavior.AnnihilatorBehavior;

import java.util.function.Supplier;

/** Client-to-server pool-name update for the annihilator (old NBT control packet). */
public record AnnihilatorPoolPacket(BlockPos pos, String pool) {

    public static void encode(AnnihilatorPoolPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.pool == null ? "" : msg.pool, 20);
    }

    public static AnnihilatorPoolPacket decode(FriendlyByteBuf buf) {
        return new AnnihilatorPoolPacket(buf.readBlockPos(), buf.readUtf(20));
    }

    public static void handle(AnnihilatorPoolPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof MachineBlockEntity machine)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            if (machine.behavior() instanceof AnnihilatorBehavior annihilator) {
                annihilator.setPool(msg.pool);
                machine.setChanged();
            }
        });
        context.setPacketHandled(true);
    }
}
