package com.fireflytech.core.client.radar;

import net.minecraft.core.BlockPos;
import com.fireflytech.core.api.radar.RadarTarget;
import com.fireflytech.core.common.network.RadarDataPacket;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side cache of the last radar list received for each display. Addon screens and controllers
 * read it through {@link #get(BlockPos)}; the first-party {@code RadarScreenController} uses the same
 * snapshot shape.
 */
public final class RadarClientData {

    public record Snapshot(boolean linked, int refX, int refY, int refZ, int range,
                           List<RadarTarget> targets) {
        public static final Snapshot EMPTY = new Snapshot(false, 0, 0, 0, 0, List.of());
    }

    private static final Map<BlockPos, Snapshot> DATA = new ConcurrentHashMap<>();

    private RadarClientData() {}

    public static void put(RadarDataPacket packet) {
        DATA.put(packet.pos().immutable(), new Snapshot(packet.linked(), packet.refX(),
            packet.refY(), packet.refZ(), packet.range(), packet.targets()));
    }

    public static Snapshot get(BlockPos pos) {
        return DATA.getOrDefault(pos, Snapshot.EMPTY);
    }

    public static void clear() {
        DATA.clear();
    }

    public static int size() {
        return DATA.size();
    }
}
