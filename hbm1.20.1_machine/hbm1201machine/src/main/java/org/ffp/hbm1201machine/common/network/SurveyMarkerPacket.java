package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.client.render.SurveyMarkerRenderer;

import java.util.function.Supplier;

/**
 * Old {@code AuxParticlePacketNT} marker type used by the survey scanner (and later other
 * detectors): a block position, colour, lifetime in milliseconds, maximum visible distance and a
 * floating label. The client keeps the latest marker per position and renders it through walls.
 */
public record SurveyMarkerPacket(BlockPos pos, int color, int expiresMillis, double maxDist,
                                 String label) {

    public static void encode(SurveyMarkerPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeInt(msg.color);
        buf.writeInt(msg.expiresMillis);
        buf.writeDouble(msg.maxDist);
        buf.writeUtf(msg.label == null ? "" : msg.label, 256);
    }

    public static SurveyMarkerPacket decode(FriendlyByteBuf buf) {
        return new SurveyMarkerPacket(buf.readBlockPos(), buf.readInt(), buf.readInt(),
            buf.readDouble(), buf.readUtf(256));
    }

    public static void handle(SurveyMarkerPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> SurveyMarkerRenderer.receive(msg)));
        context.setPacketHandled(true);
    }
}
