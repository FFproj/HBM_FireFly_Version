package com.fireflytech.core.common.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteRegistry;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Per-level satellite store (old {@code com.hbm.saveddata.SatelliteSavedData}): a frequency to
 * satellite map persisted with the level's data storage.
 *
 * <p>NBT layout: a {@code satellites} list of compounds, each with {@code type} (registered type id
 * string), {@code freq} (int) and {@code data} (type-specific compound). Unknown type ids are skipped
 * on load so worlds survive downgrades / removed addons.
 */
public final class SatelliteSavedData extends SavedData {

    /**
     * Data storage file name: {@code data/hbm1201core_satellites.dat}. The legacy name is kept
     * on purpose so existing worlds keep their satellites after the mod id rename; saved-data
     * names are not tied to the registry namespace.
     */
    public static final String DATA_NAME = "hbm1201core_satellites";

    private static final String TAG_SATELLITES = "satellites";
    private static final String TAG_TYPE = "type";
    private static final String TAG_FREQ = "freq";
    private static final String TAG_DATA = "data";

    private final Map<Integer, Satellite> satellites = new LinkedHashMap<>();

    public Map<Integer, Satellite> satellites() {
        return Collections.unmodifiableMap(satellites);
    }

    public int size() {
        return satellites.size();
    }

    public boolean isFreqTaken(int freq) {
        return satellites.containsKey(freq);
    }

    @Nullable
    public Satellite getSatFromFreq(int freq) {
        return satellites.get(freq);
    }

    /** Inserts or replaces the satellite on {@code freq} and marks the data dirty. */
    public void put(int freq, Satellite satellite) {
        satellites.put(freq, satellite);
        setDirty();
    }

    /** Old world-tick driver: advances every satellite (science/data production, timers). */
    public void tick(ServerLevel level) {
        if (satellites.isEmpty()) return;
        for (Satellite satellite : satellites.values()) {
            satellite.tick(level);
        }
        setDirty();
    }

    @Nullable
    public Satellite remove(int freq) {
        Satellite removed = satellites.remove(freq);
        if (removed != null) {
            setDirty();
        }
        return removed;
    }

    public void clear() {
        if (!satellites.isEmpty()) {
            satellites.clear();
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<Integer, Satellite> entry : satellites.entrySet()) {
            Satellite satellite = entry.getValue();
            CompoundTag row = new CompoundTag();
            row.putString(TAG_TYPE, satellite.type().id().toString());
            row.putInt(TAG_FREQ, entry.getKey());
            CompoundTag data = new CompoundTag();
            satellite.writeToNbt(data);
            row.put(TAG_DATA, data);
            list.add(row);
        }
        tag.put(TAG_SATELLITES, list);
        return tag;
    }

    public static SatelliteSavedData load(CompoundTag tag) {
        SatelliteSavedData data = new SatelliteSavedData();
        ListTag list = tag.getList(TAG_SATELLITES, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag row = list.getCompound(i);
            ResourceLocation typeId = ResourceLocation.tryParse(row.getString(TAG_TYPE));
            SatelliteType type = SatelliteRegistry.get(typeId);
            if (type == null) {
                continue;
            }
            Satellite satellite = type.create();
            satellite.readFromNbt(row.getCompound(TAG_DATA));
            data.satellites.put(row.getInt(TAG_FREQ), satellite);
        }
        return data;
    }

    /** Returns the level's store, creating an empty one on first access. */
    public static SatelliteSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            SatelliteSavedData::load, SatelliteSavedData::new, DATA_NAME);
    }
}
