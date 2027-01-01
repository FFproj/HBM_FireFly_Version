package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Block/fluid tick freeze for an active nuclear blast.
 *
 * <p>A full Tsar column carve runs for minutes. Without a freeze, water at the crater rim keeps
 * receiving neighbour notifications and scheduled fluid ticks, so the ocean flows back into the
 * crater while it is being dug and the evaporation pass cannot keep up. While a blast is active,
 * this registry:</p>
 * <ul>
 *   <li>cancels {@code NeighborNotifyEvent} inside the blast box (see
 *       {@code NuclearBlastFreezeEvents});</li>
 *   <li>clears scheduled block and fluid ticks inside the box once per tick, so water/sand/other
 *       ticking blocks cannot move into the fresh crater.</li>
 * </ul>
 *
 * <p>The box is larger than the evaporation pass ({@code radius + 48} vs {@code radius + 16}) so
 * water at the evaporation boundary cannot flow inward during the carve. Zones are in-memory and
 * keyed by blast id; {@link ScheduledNukeExplosion} registers and removes them, and a generous
 * safety expiry covers lost blasts.</p>
 */
public final class NuclearBlastFreeze {

    /** Extra blocks around the evaporation radius to keep boundary water from flowing in. */
    public static final int MARGIN = 48;

    /** Safety expiry, refreshed by {@link #freeze} every tick of the blast. */
    private static final int SAFETY_TICKS = 20 * 60 * 30;

    private record Zone(BoundingBox box, long expires) {
    }

    private static final Map<ResourceKey<Level>, Map<Long, Zone>> ZONES =
        new ConcurrentHashMap<>();

    /**
     * Fast path for the hot neighbour-notify handler and the per-tick upkeep: when no blast is
     * running this is a single volatile read instead of a map lookup.
     */
    private static volatile boolean active;

    private NuclearBlastFreeze() {
    }

    /** Registers/refreshes the freeze box for one blast. Idempotent; call every active tick. */
    public static void freeze(ServerLevel level, long id, BlockPos center, int radius) {
        int r = radius + MARGIN;
        BoundingBox box = new BoundingBox(
            center.getX() - r, level.getMinBuildHeight(), center.getZ() - r,
            center.getX() + r, level.getMaxBuildHeight() - 1, center.getZ() + r);
        ZONES.computeIfAbsent(level.dimension(), key -> new ConcurrentHashMap<>())
            .put(id, new Zone(box, level.getGameTime() + SAFETY_TICKS));
        active = true;
    }

    /** Releases one blast's freeze box. */
    public static void thaw(ServerLevel level, long id) {
        Map<Long, Zone> zones = ZONES.get(level.dimension());
        if (zones == null) return;
        zones.remove(id);
        if (zones.isEmpty()) {
            ZONES.remove(level.dimension());
        }
        if (ZONES.isEmpty()) {
            active = false;
        }
    }

    /** Whether the position is inside any active blast freeze box. */
    public static boolean isFrozen(Level level, BlockPos pos) {
        if (!active) return false;
        Map<Long, Zone> zones = ZONES.get(level.dimension());
        if (zones == null) return false;
        for (Zone zone : zones.values()) {
            if (zone.box().isInside(pos)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Per-tick upkeep: expire stale zones and clear scheduled block/fluid ticks inside the active
     * boxes. {@code LevelTicks#clearArea} only walks the scheduled ticks, not every block.
     */
    public static void tick(ServerLevel level) {
        if (!active) return;
        Map<Long, Zone> zones = ZONES.get(level.dimension());
        if (zones == null) return;
        long now = level.getGameTime();
        zones.entrySet().removeIf(entry -> now > entry.getValue().expires());
        if (zones.isEmpty()) {
            ZONES.remove(level.dimension());
        }
        if (zones.isEmpty() && ZONES.isEmpty()) {
            active = false;
            return;
        }
        for (Zone zone : zones.values()) {
            level.getFluidTicks().clearArea(zone.box());
            level.getBlockTicks().clearArea(zone.box());
        }
    }
}
