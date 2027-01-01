package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.PartSize;

import java.util.function.Supplier;

/** Client → server: select the launch table's pad size (old AuxButtonPacket with PartSize). */
public record LaunchTableConfigPacket(BlockPos pos, int padSizeOrdinal) {

    public static void encode(LaunchTableConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeByte(msg.padSizeOrdinal);
    }

    public static LaunchTableConfigPacket decode(FriendlyByteBuf buf) {
        return new LaunchTableConfigPacket(buf.readBlockPos(), buf.readUnsignedByte());
    }

    public static void handle(LaunchTableConfigPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer player = context.getSender();
        context.enqueueWork(() -> {
            if (player == null) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 64.0D * 64.0D) {
                return;
            }
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (be instanceof LaunchTableBlockEntity table
                && msg.padSizeOrdinal >= 0
                && msg.padSizeOrdinal < PartSize.values().length) {
                table.setPadSize(PartSize.values()[msg.padSizeOrdinal]);
            }
        });
        context.setPacketHandled(true);
    }
}
