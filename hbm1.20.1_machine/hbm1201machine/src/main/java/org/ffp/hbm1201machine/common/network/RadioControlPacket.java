package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.behavior.RadioRecBehavior;

import java.util.function.Supplier;

/**
 * Old {@code NBTControlPacket} for {@code TileEntityRadioRec}: client sends the frequency text
 * and/or the new on/off state. The server keeps the old 16-block permission check and syncs the
 * changed behaviour NBT back through a block update.
 */
public record RadioControlPacket(BlockPos pos, String channel, boolean on) {

    public static void encode(RadioControlPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.channel, RadioRecBehavior.MAX_CHANNEL_LENGTH);
        buf.writeBoolean(msg.on);
    }

    public static RadioControlPacket decode(FriendlyByteBuf buf) {
        return new RadioControlPacket(buf.readBlockPos(),
            buf.readUtf(RadioRecBehavior.MAX_CHANNEL_LENGTH), buf.readBoolean());
    }

    public static void handle(RadioControlPacket msg, Supplier<NetworkEvent.Context> ctx) {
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
            if (!(level.getBlockEntity(msg.pos) instanceof MachineBlockEntity be)) return;
            if (!(be.behavior() instanceof RadioRecBehavior radio)) return;
            if (!radio.applyControl(msg.channel, msg.on)) return;
            be.setChanged();
            BlockState state = level.getBlockState(msg.pos);
            level.sendBlockUpdated(msg.pos, state, state, Block.UPDATE_CLIENTS);
        });
        context.setPacketHandled(true);
    }
}
