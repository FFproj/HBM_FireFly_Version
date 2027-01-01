package org.ffp.hbm1201machine.client.network;

import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import org.ffp.hbm1201machine.common.network.SatPanelPacket;

import java.util.Set;

/** Client-side mirror of the satellite linked to the held interface item. */
public final class SatClientData {

    private static ResourceLocation typeId;
    private static int freq = -1;
    private static SatelliteInterface iface = SatelliteInterface.NONE;
    private static Set<SatelliteAction> actions = Set.of();

    private SatClientData() {
    }

    public static void update(SatPanelPacket packet) {
        typeId = packet.typeId();
        freq = packet.freq();
        iface = packet.iface();
        actions = packet.actions();
    }

    public static ResourceLocation typeId() {
        return typeId;
    }

    public static int freq() {
        return freq;
    }

    public static SatelliteInterface iface() {
        return iface;
    }

    public static Set<SatelliteAction> actions() {
        return actions;
    }

    public static boolean has(SatelliteAction action) {
        return actions.contains(action);
    }
}
