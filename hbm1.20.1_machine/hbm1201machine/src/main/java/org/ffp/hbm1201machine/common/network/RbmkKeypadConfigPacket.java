package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.rbmk.RbmkKeypadBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkKeypadUnit;

import java.util.function.Supplier;

/** Client-to-server config for the four-key RTTY keypad. */
public record RbmkKeypadConfigPacket(
    BlockPos pos,
    int activeMask,
    int pollingMask,
    int[] colors,
    String[] labels,
    String[] channels,
    String[] commands
) {

    private static final int COUNT = RbmkKeypadBlockEntity.UNIT_COUNT;

    public RbmkKeypadConfigPacket {
        colors = fixed(colors);
        labels = fixedStrings(labels, 15);
        channels = fixedStrings(channels, RbmkKeypadUnit.CHANNEL_LENGTH);
        commands = fixedStrings(commands, RbmkKeypadUnit.COMMAND_LENGTH);
    }

    private static int[] fixed(int[] values) {
        int[] result = new int[COUNT];
        if (values != null) System.arraycopy(values, 0, result, 0,
            Math.min(COUNT, values.length));
        return result;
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

    public static void encode(RbmkKeypadConfigPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.activeMask);
        buf.writeVarInt(msg.pollingMask);
        for (int i = 0; i < COUNT; i++) {
            buf.writeInt(msg.colors[i]);
            buf.writeUtf(msg.labels[i], 64);
            buf.writeUtf(msg.channels[i], 64);
            buf.writeUtf(msg.commands[i], 64);
        }
    }

    public static RbmkKeypadConfigPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int active = buf.readVarInt();
        int polling = buf.readVarInt();
        int[] colors = new int[COUNT];
        String[] labels = new String[COUNT];
        String[] channels = new String[COUNT];
        String[] commands = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            colors[i] = buf.readInt();
            labels[i] = buf.readUtf(64);
            channels[i] = buf.readUtf(64);
            commands[i] = buf.readUtf(64);
        }
        return new RbmkKeypadConfigPacket(pos, active, polling, colors, labels,
            channels, commands);
    }

    public static void handle(RbmkKeypadConfigPacket msg,
                              Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.level().isClientSide) return;
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof RbmkKeypadBlockEntity keypad)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > 20.0D * 20.0D) return;
            keypad.applyConfig(msg.activeMask, msg.pollingMask, msg.colors,
                msg.labels, msg.channels, msg.commands);
        });
        context.setPacketHandled(true);
    }
}
