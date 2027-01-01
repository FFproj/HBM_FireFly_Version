package org.ffp.hbm1201machine.client;

import net.minecraft.client.Minecraft;
import org.ffp.hbm1201machine.client.screen.RttyItemChannelScreen;

/** Client-only bridge so the common RTTY items never reference a client class directly. */
public final class RttyItemScreenOpener {

    private RttyItemScreenOpener() {}

    public static void open(int slot, String channel) {
        Minecraft.getInstance().setScreen(new RttyItemChannelScreen(slot, channel));
    }
}
