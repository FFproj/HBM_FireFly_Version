package org.ffp.hbm1201nuclear.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201nuclear.client.radiation.RadiationFxClient;

import java.util.function.Supplier;

/**
 * S→C: spawn one radiation-sickness particle burst on an entity; the 1.20.1 counterpart of the old
 * {@code AuxParticlePacketNT} types {@code vomit} and {@code sweat}.
 *
 * <p>The old packet carried only the entity id, the mode and a count — the client derives the eye
 * position, the look vector and the bounding box itself. The same split is kept here.</p>
 *
 * <p>Modes: {@code 1} blood vomit (redstone dust), {@code 2} sweat (redstone dust scattered over
 * the body). Mode {@code 0} (green normal vomit) is retired on request (2026-11-14); the server no
 * longer sends it and the client ignores it.</p>
 */
public record RadiationFxPacket(int entityId, int mode, int count) {

    public static final int VOMIT_BLOOD = 1;
    public static final int SWEAT = 2;

    public static void encode(RadiationFxPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeByte(msg.mode);
        buf.writeVarInt(msg.count);
    }

    public static RadiationFxPacket decode(FriendlyByteBuf buf) {
        return new RadiationFxPacket(buf.readVarInt(), buf.readByte(), buf.readVarInt());
    }

    public static void handle(RadiationFxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> RadiationFxClient.handle(msg)));
        context.setPacketHandled(true);
    }
}
