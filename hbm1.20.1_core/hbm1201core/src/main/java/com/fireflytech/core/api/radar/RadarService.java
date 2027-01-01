package com.fireflytech.core.api.radar;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.radiation.RadiationSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared radar scan/broadcast service (CMD-303). First-party radars and addon machines use the same
 * entry points, so an addon only needs this core API:
 *
 * <ul>
 *   <li>entities implement {@link IRadarDetectable} to become visible to every radar;</li>
 *   <li>machines call {@link #scan}, {@link #redstoneLevel} and {@link #broadcast};</li>
 *   <li>screens implement {@link RadarDisplay} and register themselves.</li>
 * </ul>
 *
 * <p>The per-level detectable-entity list is refreshed every {@value #CACHE_TICKS} ticks and shared
 * by every radar in that level, so N radars do not perform N entity scans.
 */
public final class RadarService {

    /** Default proximity range between a radar and its screens (old linker-replacement policy). */
    public static final int DEFAULT_DISPLAY_RANGE = 16;
    /** Old allocation cap; also bounds the screen packet. */
    public static final int MAX_TARGETS = 64;

    private static final int CACHE_TICKS = 10;

    private record Entry(RadarTarget target, IRadarDetectable.Category category, boolean player,
                         boolean radarVisible, boolean ascending) {}

    private record Cache(Level level, long tick, List<Entry> entries) {}

    private static final Map<ResourceKey<Level>, Cache> CACHE = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Map<BlockPos, RadarDisplay>> DISPLAYS =
        new ConcurrentHashMap<>();

    private RadarService() {}

    // ------------------------------------------------------------------ scan

    /**
     * Targets inside the old square range, above the radar by at least {@code buffer} blocks, and
     * matching {@code params}. Returns an immutable list capped at {@link #MAX_TARGETS}.
     */
    public static List<RadarTarget> scan(Level level, BlockPos radarPos, int range, int buffer,
                                         RadarScanParams params) {
        if (level.isClientSide) return List.of();
        List<Entry> all = detectable(level);
        double centerX = radarPos.getX() + 0.5D;
        double centerZ = radarPos.getZ() + 0.5D;
        List<RadarTarget> out = new ArrayList<>();
        for (Entry entry : all) {
            if (out.size() >= MAX_TARGETS) break;
            if (!entry.radarVisible()) continue;
            RadarTarget target = entry.target();
            if (Math.abs(target.x() - centerX) > range) continue;
            if (Math.abs(target.z() - centerZ) > range) continue;
            if (target.y() - radarPos.getY() <= buffer) continue;
            if (!matches(entry, params)) continue;
            // Old EntityMissileBaseNT.suppliesRedstone: with smart mode an ascending missile is
            // shown but does not drive the redstone output.
            if (params.smartMode() && entry.ascending() && target.redstone()
                && entry.category() == IRadarDetectable.Category.MISSILE) {
                target = new RadarTarget(target.name(), target.nameKey(),
                    target.blipLevel(), target.x(), target.y(), target.z(), target.dim(),
                    target.entityId(), false);
            }
            out.add(target);
        }
        return List.copyOf(out);
    }

    /**
     * Old {@code allocateTargets} jam check: any living entity inside the square scan area and
     * above the altitude buffer that carries enough digamma blinds the radar. The port has no
     * per-entity digamma, so the ambient radiation field at the entity is used as the equivalent
     * (threshold 0.001, like the old check).
     */
    public static boolean isJammed(Level level, BlockPos radarPos, int range, int buffer) {
        if (level.isClientSide) return false;
        double centerX = radarPos.getX() + 0.5D;
        double centerZ = radarPos.getZ() + 0.5D;
        for (Entry entry : detectable(level)) {
            RadarTarget target = entry.target();
            if (Math.abs(target.x() - centerX) > range) continue;
            if (Math.abs(target.z() - centerZ) > range) continue;
            if (target.y() - radarPos.getY() <= buffer) continue;
            Entity entity = level.getEntity(target.entityId());
            if (!(entity instanceof LivingEntity living)) continue;
            if (RadiationSystem.doseRate(level, living.blockPosition()) > 0.001D) {
                return true;
            }
        }
        return false;
    }

    private static boolean matches(Entry entry, RadarScanParams params) {
        if (entry.player()) return params.scanPlayers();
        return switch (entry.category()) {
            case MISSILE -> params.scanMissiles();
            case SHELL -> params.scanShells();
            case OTHER -> true;
        };
    }

    /**
     * Old {@code TileEntityMachineRadarNT.matchingEntities}: every radar-detectable entity (players
     * included) in this level, refreshed every {@value #CACHE_TICKS} ticks. Unlike {@link #scan} it
     * is not filtered by a radar position or range, so satellites can query the level list directly;
     * no placed radar is required.
     */
    public static List<RadarTarget> detectableTargets(Level level) {
        if (level.isClientSide) return List.of();
        List<Entry> entries = detectable(level);
        List<RadarTarget> out = new ArrayList<>(entries.size());
        for (Entry entry : entries) {
            out.add(entry.target());
        }
        return List.copyOf(out);
    }

    private static List<Entry> detectable(Level level) {
        ResourceKey<Level> key = level.dimension();
        long now = level.getGameTime();
        Cache cache = CACHE.get(key);
        if (cache != null && cache.level() == level && now - cache.tick() < CACHE_TICKS) {
            return cache.entries();
        }
        if (!(level instanceof ServerLevel server)) return List.of();
        int dim = key.location().hashCode();
        List<Entry> entries = new ArrayList<>();
        for (Entity entity : server.getAllEntities()) {
            // No output cap here: the cache is the raw old matchingEntities list. scan() still
            // caps its per-radar output at MAX_TARGETS.
            if (entity instanceof Player player) {
                entries.add(new Entry(new RadarTarget(player.getGameProfile().getName(),
                    RadarTarget.PLAYER, (int) Math.floor(player.getX()),
                    (int) Math.floor(player.getY()), (int) Math.floor(player.getZ()), dim,
                    player.getId(), true), IRadarDetectable.Category.OTHER, true, true,
                    player.getDeltaMovement().y >= 0.0D));
            } else if (entity instanceof IRadarDetectable detectable) {
                entries.add(new Entry(new RadarTarget(detectable.radarName(),
                    detectable.radarNameKey(), detectable.blipLevel(),
                    (int) Math.floor(entity.getX()),
                    (int) Math.floor(entity.getY()), (int) Math.floor(entity.getZ()), dim,
                    entity.getId(), detectable.suppliesRedstone()),
                    detectable.category(), false, detectable.canBeSeenByRadar(),
                    entity.getDeltaMovement().y >= 0.0D));
            }
        }
        List<Entry> immutable = List.copyOf(entries);
        CACHE.put(key, new Cache(level, now, immutable));
        return immutable;
    }

    // ------------------------------------------------------- redstone output

    /**
     * Old {@code getRedPower()}: proximity mode maps distance to 1..15, tier mode uses
     * {@code blipLevel + 1}.
     */
    public static int redstoneLevel(List<RadarTarget> targets, BlockPos radarPos, int range,
                                    boolean proximityMode) {
        if (targets.isEmpty()) return 0;
        int power = 0;
        if (proximityMode) {
            double maxRange = range * Math.sqrt(2.0D);
            for (RadarTarget target : targets) {
                if (!target.redstone()) continue;
                double dx = target.x() - radarPos.getX();
                double dz = target.z() - radarPos.getZ();
                int level = 15 - (int) Math.floor(Math.sqrt(dx * dx + dz * dz) / maxRange * 15.0D);
                if (level > power) power = level;
            }
        } else {
            for (RadarTarget target : targets) {
                if (!target.redstone()) continue;
                if (target.blipLevel() + 1 > power) power = target.blipLevel() + 1;
            }
        }
        return Math.max(0, power);
    }

    // --------------------------------------------------------------- displays

    public static void registerDisplay(Level level, BlockPos pos, RadarDisplay display) {
        if (level.isClientSide) return;
        DISPLAYS.computeIfAbsent(level.dimension(), key -> new ConcurrentHashMap<>())
            .put(pos.immutable(), display);
    }

    public static void unregisterDisplay(Level level, BlockPos pos) {
        Map<BlockPos, RadarDisplay> displays = DISPLAYS.get(level.dimension());
        if (displays == null) return;
        displays.remove(pos);
        if (displays.isEmpty()) DISPLAYS.remove(level.dimension());
    }

    /** Pushes a target list to every registered display within {@code displayRange} blocks. */
    public static void broadcast(Level level, BlockPos radarPos, int radarRange, int displayRange,
                                 List<RadarTarget> targets) {
        if (level.isClientSide) return;
        Map<BlockPos, RadarDisplay> displays = DISPLAYS.get(level.dimension());
        if (displays == null || displays.isEmpty()) return;
        long limit = (long) displayRange * displayRange;
        for (Map.Entry<BlockPos, RadarDisplay> entry : displays.entrySet()) {
            if (entry.getKey().distSqr(radarPos) > limit) continue;
            entry.getValue().acceptRadarData(level, radarPos, targets, radarRange);
        }
    }

    /** Drops cached scan data for a level (server stop / world switch). */
    public static void clearLevel(Level level) {
        CACHE.remove(level.dimension());
    }
}
