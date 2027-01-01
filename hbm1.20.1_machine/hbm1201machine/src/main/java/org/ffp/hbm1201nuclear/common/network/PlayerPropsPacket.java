package org.ffp.hbm1201nuclear.common.network;

import com.fireflytech.core.common.network.Network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;

import java.util.function.Supplier;

/**
 * S→C: the toggle half of old {@code ExtPropPacket}. Sent after a toggle, on login and on respawn so
 * the client mirror always matches the server's authoritative props.
 */
public record PlayerPropsPacket(boolean hud, boolean backpack, boolean magnet) {

    public static PlayerPropsPacket of(HbmPlayerProps props) {
        return new PlayerPropsPacket(props.hudEnabled(), props.backpackEnabled(),
            props.magnetEnabled());
    }

    public static void send(ServerPlayer player) {
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props != null) {
            Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), of(props));
        }
    }

    public static void encode(PlayerPropsPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.hud);
        buf.writeBoolean(msg.backpack);
        buf.writeBoolean(msg.magnet);
    }

    public static PlayerPropsPacket decode(FriendlyByteBuf buf) {
        return new PlayerPropsPacket(buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(PlayerPropsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> org.ffp.hbm1201nuclear.client.player.PlayerPropsClientData.apply(msg)));
        context.setPacketHandled(true);
    }
}
