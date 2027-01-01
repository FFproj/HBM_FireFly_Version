package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server → client: the 9x9 erector's pose. Sent every tick while the lift or arm moves and once
 * per second while idle. The client interpolates {@code prev → current} with the render partial
 * tick, so a 1-tick packet cadence is enough for a smooth animation.
 */
public record LaunchPadLargePacket(BlockPos pos, int formFactor, float lift, float erector,
                                   boolean erected, boolean readyToLoad, int state) {

    public static void encode(LaunchPadLargePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeByte(msg.formFactor);
        buf.writeFloat(msg.lift);
        buf.writeFloat(msg.erector);
        buf.writeBoolean(msg.erected);
        buf.writeBoolean(msg.readyToLoad);
        buf.writeVarInt(msg.state);
    }

    public static LaunchPadLargePacket decode(FriendlyByteBuf buf) {
        return new LaunchPadLargePacket(buf.readBlockPos(), buf.readByte(), buf.readFloat(),
            buf.readFloat(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt());
    }

    public static void handle(LaunchPadLargePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> org.ffp.hbm1201machine.client.LaunchPadLargeClient.apply(msg)));
        context.setPacketHandled(true);
    }
}
