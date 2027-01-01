package org.ffp.hbm1201machine.common.saveddata;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * Global annihilator pools, ported from {@code AnnihilatorSavedData}.
 *
 * <p>Old counters were {@code BigInteger}; the port uses saturating {@code long}s, which are far
 * beyond any reachable play session. Keys are namespaced strings:
 * {@code item:<id>}, {@code tag:<id>} and {@code fluid:<id>}.
 */
public final class AnnihilatorSavedData extends SavedData {

    public static final String NAME = "hbm1201machine_annihilator";

    private final Map<String, Map<String, Long>> pools = new HashMap<>();

    public static AnnihilatorSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            AnnihilatorSavedData::load, AnnihilatorSavedData::new, NAME);
    }

    public static AnnihilatorSavedData load(CompoundTag tag) {
        AnnihilatorSavedData data = new AnnihilatorSavedData();
        ListTag poolList = tag.getList("pools", Tag.TAG_COMPOUND);
        for (int i = 0; i < poolList.size(); i++) {
            CompoundTag poolTag = poolList.getCompound(i);
            String name = poolTag.getString("name");
            Map<String, Long> entries = new HashMap<>();
            ListTag entryList = poolTag.getList("entries", Tag.TAG_COMPOUND);
            for (int j = 0; j < entryList.size(); j++) {
                CompoundTag entry = entryList.getCompound(j);
                entries.put(entry.getString("key"), entry.getLong("count"));
            }
            data.pools.put(name, entries);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag poolList = new ListTag();
        for (Map.Entry<String, Map<String, Long>> pool : pools.entrySet()) {
            CompoundTag poolTag = new CompoundTag();
            poolTag.putString("name", pool.getKey());
            ListTag entries = new ListTag();
            for (Map.Entry<String, Long> entry : pool.getValue().entrySet()) {
                CompoundTag entryTag = new CompoundTag();
                entryTag.putString("key", entry.getKey());
                entryTag.putLong("count", entry.getValue());
                entries.add(entryTag);
            }
            poolTag.put("entries", entries);
            poolList.add(poolTag);
        }
        tag.put("pools", poolList);
        return tag;
    }

    public long increment(String pool, String key, long amount) {
        Map<String, Long> entries = pools.computeIfAbsent(pool, name -> new HashMap<>());
        long current = entries.getOrDefault(key, 0L);
        long updated = amount > 0 && current > Long.MAX_VALUE - amount
            ? Long.MAX_VALUE : current + amount;
        entries.put(key, updated);
        setDirty();
        return updated;
    }

    public long get(String pool, String key) {
        Map<String, Long> entries = pools.get(pool);
        return entries == null ? 0L : entries.getOrDefault(key, 0L);
    }
}
