package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.rbmk.RbmkTerminalBlockEntity;

import java.util.function.Supplier;

/** One command line submitted from the RBMK terminal GUI. */
public record RbmkTerminalCommandPacket(BlockPos pos, String command) {

    public static void encode(RbmkTerminalCommandPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.command == null ? "" : msg.command, 128);
    }

    public static RbmkTerminalCommandPacket decode(FriendlyByteBuf buf) {
        return new RbmkTerminalCommandPacket(buf.readBlockPos(), buf.readUtf(128));
    }

    public static void handle(RbmkTerminalCommandPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RbmkTerminalBlockEntity terminal)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            terminal.eval(player.level(), msg.command);
        });
        context.setPacketHandled(true);
    }
}
