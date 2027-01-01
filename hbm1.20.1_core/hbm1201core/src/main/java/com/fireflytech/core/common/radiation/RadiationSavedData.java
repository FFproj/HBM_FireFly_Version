package com.fireflytech.core.common.radiation;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Per-dimension chunk radiation field, the 1.20.1 counterpart of the old
 * {@code ChunkRadiationHandlerSimple} (the 1.0.27 default; PRISM was opt-in).
 *
 * <p>One value per 16×16 column, in RAD/s. Every second {@link #spreadTick(Predicate)} runs the
 * old algorithm verbatim:</p>
 * <ul>
 *   <li>each non-zero chunk contributes to its 3×3 neighbourhood: itself {@code 0.6}, orthogonal
 *       neighbours {@code 0.075}, diagonals {@code 0.025} (weights sum to 1, conservative);</li>
 *   <li>a contribution received by a chunk that already had radiation is decayed with
 *       {@code value × 0.99 − 0.05} and clamped to {@code 0..100000};</li>
 *   <li>a brand-new frontier chunk receives the raw {@code value × percent} (old behaviour).</li>
 * </ul>
 *
 * <p><b>Loaded chunks only.</b> Values are persisted in the chunk NBT by
 * {@code ChunkRadiationEvents}; chunks enter this map when they load, and the loaded predicate
 * drops them once their chunk unloads (after the chunk save), so an unloaded area keeps its
 * radiation frozen in NBT instead of decaying forever (old {@code receiveChunkUnload}).</p>
 *
 * <p><b>Threading.</b> The server thread mutates the map; chunk save/load events may run on the
 * chunk IO thread. The map is therefore a volatile immutable-snapshot reference (swapped at the
 * end of {@link #spreadTick(Predicate)}) and readers only ever see a complete map. The
 * per-dimension instance itself is cached in a concurrent map because
 * {@code DimensionDataStorage} is not thread-safe.</p>
 *
 * <p>The saved-data name stays {@code hbm1201nuclear_radiation} so existing worlds keep their
 * fields after the move into core.</p>
 */
public final class RadiationSavedData extends SavedData {

    public static final String NAME = "hbm1201nuclear_radiation";

    /** Old {@code ChunkRadiationHandlerSimple.maxRad}. */
    public static final double MAX_VALUE = 100_000.0D;
    /** Old {@code newRad * 0.99F - 0.05F}. */
    public static final double DECAY_MULTIPLIER = 0.99D;
    public static final double DECAY_FLOOR = 0.05D;

    private static final Map<ResourceKey<Level>, RadiationSavedData> INSTANCES =
        new ConcurrentHashMap<>();

    /** Loaded chunks (plus frontier entries); replaced as a whole at the end of each pass. */
    private volatile Map<ChunkPos, Double> field = new ConcurrentHashMap<>();

    private RadiationSavedData() {}

    public static RadiationSavedData get(ServerLevel level) {
        return INSTANCES.computeIfAbsent(level.dimension(), key -> level.getDataStorage()
            .computeIfAbsent(RadiationSavedData::load, RadiationSavedData::new, NAME));
    }

    /** Non-creating lookup for per-second drivers. */
    public static RadiationSavedData peek(ServerLevel level) {
        RadiationSavedData cached = INSTANCES.get(level.dimension());
        if (cached != null) return cached;
        return level.getDataStorage().get(RadiationSavedData::load, NAME);
    }

    /** Drops the cached instance when a dimension unloads; the data itself is persisted. */
    public static void forget(ServerLevel level) {
        INSTANCES.remove(level.dimension());
    }

    /** Old {@code getRadiation}: the value of the chunk containing {@code pos}, in RAD/s. */
    public double doseAt(BlockPos pos) {
        return field.getOrDefault(new ChunkPos(pos), 0.0D);
    }

    public double doseAtChunk(ChunkPos chunk) {
        return field.getOrDefault(chunk, 0.0D);
    }

    /** Old {@code incrementRad}: adds contamination to the chunk containing {@code pos}. */
    public void add(BlockPos pos, double amount) {
        if (amount <= 0.0D) return;
        field.merge(new ChunkPos(pos), amount, (a, b) -> Math.min(MAX_VALUE, a + b));
        setDirty();
    }

    /** Old {@code setRadiation} for a whole chunk. */
    public void set(ChunkPos chunk, double value) {
        double clamped = Math.max(0.0D, Math.min(MAX_VALUE, value));
        if (clamped <= 0.0D) {
            if (field.remove(chunk) != null) setDirty();
        } else {
            field.put(chunk, clamped);
            setDirty();
        }
    }

    /** Old {@code receiveChunkUnload}: the value is already in the chunk NBT when this runs. */
    public void remove(ChunkPos chunk) {
        if (field.remove(chunk) != null) setDirty();
    }

    /** Old {@code clearSystem}. */
    public void clear() {
        if (!field.isEmpty()) {
            field.clear();
            setDirty();
        }
    }

    /**
     * The old {@code updateSystem()} pass: 3×3 diffusion plus the {@code ×0.99−0.05} decay.
     *
     * @param loaded tells whether a chunk is currently loaded. Unloaded origins are dropped from
     *               memory (their value is already in the chunk NBT by the time the next pass
     *               runs), which restores the old "unloaded areas freeze" behaviour and keeps the
     *               per-pass work bounded by loaded chunks.
     */
    public void spreadTick(Predicate<ChunkPos> loaded) {
        Map<ChunkPos, Double> buff = new HashMap<>(field);
        if (buff.isEmpty()) return;

        Map<ChunkPos, Double> next = new ConcurrentHashMap<>();
        for (Map.Entry<ChunkPos, Double> entry : buff.entrySet()) {
            double value = entry.getValue();
            if (value == 0.0D) continue;
            ChunkPos origin = entry.getKey();
            if (!loaded.test(origin)) continue;

            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    int type = Math.abs(i) + Math.abs(j);
                    double percent = type == 0 ? 0.6D : type == 1 ? 0.075D : 0.025D;
                    ChunkPos target = new ChunkPos(origin.x + i, origin.z + j);

                    double result;
                    if (buff.containsKey(target)) {
                        // A chunk that already had radiation: accumulate, then decay and clamp.
                        double existing = next.getOrDefault(target, 0.0D);
                        result = existing + value * percent;
                        result = Math.max(0.0D,
                            Math.min(MAX_VALUE, result * DECAY_MULTIPLIER - DECAY_FLOOR));
                    } else {
                        // A new frontier chunk: raw share, no decay (old code path).
                        result = value * percent;
                    }

                    // Old code stored explicit zeros; dropping them produces the same behaviour
                    // (zero entries neither spread nor read as radiation) without the growth.
                    if (result > 0.0D) {
                        next.put(target, result);
                    }
                }
            }
        }

        // Single volatile swap: an off-thread chunk save always sees a complete map.
        field = next;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<ChunkPos, Double> entry : field.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putInt("x", entry.getKey().x);
            t.putInt("z", entry.getKey().z);
            t.putDouble("d", entry.getValue());
            list.add(t);
        }
        tag.put("chunks", list);
        return tag;
    }

    public static RadiationSavedData load(CompoundTag tag) {
        RadiationSavedData data = new RadiationSavedData();
        Map<ChunkPos, Double> loaded = new HashMap<>();
        // New chunk format.
        ListTag chunks = tag.getList("chunks", Tag.TAG_COMPOUND);
        for (int i = 0; i < chunks.size(); i++) {
            CompoundTag t = chunks.getCompound(i);
            loaded.put(new ChunkPos(t.getInt("x"), t.getInt("z")), t.getDouble("d"));
        }
        // Migration from the first per-block format: collapse each chunk to its maximum block.
        ListTag blocks = tag.getList("field", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag t = blocks.getCompound(i);
            ChunkPos chunk = new ChunkPos(t.getInt("x") >> 4, t.getInt("z") >> 4);
            double value = t.getDouble("d");
            if (value > loaded.getOrDefault(chunk, 0.0D)) {
                loaded.put(chunk, Math.min(MAX_VALUE, value));
            }
        }
        data.field = new ConcurrentHashMap<>(loaded);
        return data;
    }

    /** Number of contaminated chunks; debug/commands. */
    public int size() {
        return field.size();
    }

    /** Chunks at or above {@code threshold} (old {@code handleWorldDestruction} input). */
    public List<ChunkPos> hotChunks(double threshold) {
        List<ChunkPos> hot = new ArrayList<>();
        for (Map.Entry<ChunkPos, Double> entry : field.entrySet()) {
            if (entry.getValue() >= threshold) hot.add(entry.getKey());
        }
        return hot;
    }
}
