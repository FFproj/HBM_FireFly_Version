package org.ffp.hbm1201machine.client.network;

import net.minecraft.client.Minecraft;
import org.ffp.hbm1201machine.client.screen.SatRefreshable;
import org.ffp.hbm1201machine.common.network.SatPanelPacket;

/** Client packet handler: refresh the open satellite screen with the linked satellite data. */
public final class SatClientHandler {

    private SatClientHandler() {
    }

    public static void handlePanel(SatPanelPacket packet) {
        SatClientData.update(packet);
        if (Minecraft.getInstance().screen instanceof SatRefreshable screen) {
            screen.refreshSatellite();
        }
    }
}
