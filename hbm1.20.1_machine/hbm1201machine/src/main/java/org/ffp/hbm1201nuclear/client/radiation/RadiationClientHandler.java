package org.ffp.hbm1201nuclear.client.radiation;

import org.ffp.hbm1201nuclear.common.network.RadiationSyncPacket;

/** Client packet entry point; only ever called through {@code DistExecutor} on the client. */
public final class RadiationClientHandler {

    private RadiationClientHandler() {}

    public static void handleSync(RadiationSyncPacket msg) {
        RadiationClientData.set(msg.dose(), msg.ambient(), msg.protection());
    }
}
