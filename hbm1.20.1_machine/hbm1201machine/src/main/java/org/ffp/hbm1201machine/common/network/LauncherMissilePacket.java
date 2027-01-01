package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server → client: the pre-built missile a launcher currently draws. The old dev client does not
 * reliably deliver vanilla block-entity data packets to already-tracked players (see
 * {@link MissileVisualPacket}), so the pad renderers keep their own copy instead of reading the
 * synced inventory. An empty id means the launcher is empty.
 */
public record LauncherMissilePacket(BlockPos pos, String itemId) {

    public static void encode(LauncherMissilePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.itemId);
    }

    public static LauncherMissilePacket decode(FriendlyByteBuf buf) {
        return new LauncherMissilePacket(buf.readBlockPos(), buf.readUtf());
    }

    public static void handle(LauncherMissilePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> org.ffp.hbm1201machine.client.LauncherMissileClient.apply(msg)));
        context.setPacketHandled(true);
    }
}
