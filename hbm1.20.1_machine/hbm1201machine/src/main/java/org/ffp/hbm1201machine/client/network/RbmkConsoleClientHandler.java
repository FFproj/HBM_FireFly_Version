package org.ffp.hbm1201machine.client.network;

import org.ffp.hbm1201machine.common.network.RbmkConsolePacket;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Latest console picture, keyed by container id, consumed by {@code RbmkConsoleScreen}. */
public final class RbmkConsoleClientHandler {

    private static final Map<Integer, RbmkConsolePacket> DATA = new ConcurrentHashMap<>();

    private RbmkConsoleClientHandler() {}

    public static void handle(RbmkConsolePacket packet) {
        DATA.put(packet.containerId(), packet);
    }

    public static RbmkConsolePacket get(int containerId) {
        return DATA.get(containerId);
    }

    public static void clear(int containerId) {
        DATA.remove(containerId);
    }
}
