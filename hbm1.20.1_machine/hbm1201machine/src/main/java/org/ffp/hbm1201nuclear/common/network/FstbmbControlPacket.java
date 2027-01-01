package org.ffp.hbm1201nuclear.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201nuclear.common.blockentity.NukeFstbmbBlockEntity;

import java.util.function.Supplier;

/**
 * Old {@code AuxButtonPacket} for {@code TileEntityNukeBalefire}: action 0 starts the countdown,
 * action 1 sets the timer in seconds (the GUI text field, 1-999).
 *
 * <p>The server keeps the old 16-block permission check so a client cannot arm a bomb it is not
 * standing next to.</p>
 */
public record FstbmbControlPacket(BlockPos pos, int action, int value) {

    public static final int START = 0;
    public static final int SET_TIMER = 1;

    public static void encode(FstbmbControlPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeByte(msg.action);
        buf.writeVarInt(msg.value);
    }

    public static FstbmbControlPacket decode(FriendlyByteBuf buf) {
        return new FstbmbControlPacket(buf.readBlockPos(), buf.readByte(), buf.readVarInt());
    }

    public static void handle(FstbmbControlPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            ServerLevel level = player.serverLevel();
            if (!level.isLoaded(msg.pos)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 256.0D) {
                return; // old hasPermission: < 16 blocks
            }
            BlockEntity be = level.getBlockEntity(msg.pos);
            if (!(be instanceof NukeFstbmbBlockEntity bomb)) return;
            if (msg.action == START) {
                bomb.start();
            } else if (msg.action == SET_TIMER) {
                bomb.setTimerSeconds(msg.value);
            }
        });
        context.setPacketHandled(true);
    }
}
