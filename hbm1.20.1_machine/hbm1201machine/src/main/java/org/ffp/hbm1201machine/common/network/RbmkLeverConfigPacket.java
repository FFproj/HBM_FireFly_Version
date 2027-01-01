package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.rbmk.RbmkLeverBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkLeverUnit;

import java.util.function.Supplier;

/** Client-to-server config for the two-lever RTTY panel. */
public record RbmkLeverConfigPacket(
    BlockPos pos,
    int activeMask,
    int pollingMask,
    String[] labels,
    String[] channels,
    String[] commandsOn,
    String[] commandsOff
) {

    private static final int COUNT = RbmkLeverBlockEntity.UNIT_COUNT;

    public RbmkLeverConfigPacket {
        labels = fixedStrings(labels, 15);
        channels = fixedStrings(channels, RbmkLeverUnit.CHANNEL_LENGTH);
        commandsOn = fixedStrings(commandsOn, RbmkLeverUnit.COMMAND_LENGTH);
        commandsOff = fixedStrings(commandsOff, RbmkLeverUnit.COMMAND_LENGTH);
    }

    private static String[] fixedStrings(String[] values, int maxLength) {
        String[] result = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            String value = values != null && i < values.length && values[i] != null
                ? values[i] : "";
            result[i] = value.substring(0, Math.min(maxLength, value.length()));
        }
        return result;
    }

    public static void encode(RbmkLeverConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.activeMask);
        buf.writeVarInt(msg.pollingMask);
        for (int i = 0; i < COUNT; i++) {
            buf.writeUtf(msg.labels[i], 64);
            buf.writeUtf(msg.channels[i], 64);
            buf.writeUtf(msg.commandsOn[i], 64);
            buf.writeUtf(msg.commandsOff[i], 64);
        }
    }

    public static RbmkLeverConfigPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int active = buf.readVarInt();
        int polling = buf.readVarInt();
        String[] labels = new String[COUNT];
        String[] channels = new String[COUNT];
        String[] commandsOn = new String[COUNT];
        String[] commandsOff = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            labels[i] = buf.readUtf(64);
            channels[i] = buf.readUtf(64);
            commandsOn[i] = buf.readUtf(64);
            commandsOff[i] = buf.readUtf(64);
        }
        return new RbmkLeverConfigPacket(pos, active, polling, labels, channels,
            commandsOn, commandsOff);
    }

    public static void handle(RbmkLeverConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RbmkLeverBlockEntity lever)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            lever.applyConfig(msg.activeMask, msg.pollingMask, msg.labels,
                msg.channels, msg.commandsOn, msg.commandsOff);
        });
        context.setPacketHandled(true);
    }
}
