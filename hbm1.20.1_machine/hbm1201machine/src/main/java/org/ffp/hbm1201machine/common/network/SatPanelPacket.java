package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import org.ffp.hbm1201machine.client.network.SatClientHandler;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Supplier;

/** S→C: the satellite linked to the held interface/coordinate item. */
public record SatPanelPacket(ResourceLocation typeId, int freq, SatelliteInterface iface,
                             Set<SatelliteAction> actions) {

    public SatPanelPacket {
        actions = actions == null ? Set.of() : Set.copyOf(actions);
    }

    public static void encode(SatPanelPacket msg, FriendlyByteBuf buf) {
        // A null type id clears the panel ("ERROR: DEVICE NOT LINKED!"), like the old
        // ItemSatInterface.currentSat == null path when no satellite answers the frequency.
        buf.writeBoolean(msg.typeId != null);
        if (msg.typeId != null) {
            buf.writeResourceLocation(msg.typeId);
        }
        buf.writeVarInt(msg.freq);
        buf.writeVarInt(msg.iface.ordinal());
        int mask = 0;
        for (SatelliteAction action : msg.actions) {
            mask |= 1 << action.ordinal();
        }
        buf.writeVarInt(mask);
    }

    public static SatPanelPacket decode(FriendlyByteBuf buf) {
        boolean hasType = buf.readBoolean();
        ResourceLocation typeId = hasType ? buf.readResourceLocation() : null;
        int freq = buf.readVarInt();
        SatelliteInterface iface = SatelliteInterface.values()[buf.readVarInt()];
        int mask = buf.readVarInt();
        Set<SatelliteAction> actions = EnumSet.noneOf(SatelliteAction.class);
        for (SatelliteAction action : SatelliteAction.values()) {
            if ((mask & (1 << action.ordinal())) != 0) {
                actions.add(action);
            }
        }
        return new SatPanelPacket(typeId, freq, iface, actions);
    }

    public static void handle(SatPanelPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> SatClientHandler.handlePanel(msg)));
        context.setPacketHandled(true);
    }
}
