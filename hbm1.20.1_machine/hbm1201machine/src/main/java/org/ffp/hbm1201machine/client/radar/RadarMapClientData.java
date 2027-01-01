package org.ffp.hbm1201machine.client.radar;

import net.minecraft.core.BlockPos;
import org.ffp.hbm1201machine.common.network.RadarMapPacket;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client mirror of the radar terrain map (old {@code TileEntityMachineRadarNT#map}, 40,000 bytes
 * clamped to 50..128). Slices arrive 100 bytes per tick; a version counter tells the renderer when
 * to rebuild its texture.
 */
public final class RadarMapClientData {

    public static final int SIZE = 200;
    public static final int CELLS = SIZE * SIZE;

    private static final Map<BlockPos, byte[]> MAPS = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Integer> VERSIONS = new ConcurrentHashMap<>();

    private RadarMapClientData() {
    }

    public static void accept(RadarMapPacket packet) {
        BlockPos pos = packet.pos().immutable();
        byte[] map = MAPS.computeIfAbsent(pos, key -> new byte[CELLS]);
        if (packet.clear()) {
            Arrays.fill(map, (byte) 0);
        } else {
            int start = packet.row() * 100;
            if (start < 0 || start >= CELLS) {
                return;
            }
            int length = Math.min(packet.data().length, CELLS - start);
            System.arraycopy(packet.data(), 0, map, start, length);
        }
        VERSIONS.merge(pos, 1, Integer::sum);
    }

    public static byte[] get(BlockPos pos) {
        return MAPS.get(pos);
    }

    /** Monotonic per-position version; the texture rebuilds when it changes. */
    public static int version(BlockPos pos) {
        Integer version = VERSIONS.get(pos);
        return version == null ? 0 : version;
    }

    public static void clear() {
        MAPS.clear();
        VERSIONS.clear();
    }
}
