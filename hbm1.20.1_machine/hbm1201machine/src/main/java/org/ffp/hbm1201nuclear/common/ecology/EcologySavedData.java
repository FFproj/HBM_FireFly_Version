package org.ffp.hbm1201nuclear.common.ecology;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-level ecology stage map, keyed by the same 64x64 pollution cell as
 * {@code PollutionSavedData}. The value is an {@link EcologyStage} ordinal.
 */
public final class EcologySavedData extends SavedData {

    public static final String NAME = "hbm1201nuclear_ecology";
    public static final int CELL_SHIFT = 6;

    private final Map<Long, Integer> cells = new HashMap<>();

    public static EcologySavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            EcologySavedData::load, EcologySavedData::new, NAME);
    }

    private static long key(int cellX, int cellZ) {
        return ((long) cellX << 32) | (cellZ & 0xFFFFFFFFL);
    }

    public int stage(int cellX, int cellZ) {
        return cells.getOrDefault(key(cellX, cellZ), 0);
    }

    public int stageAt(int blockX, int blockZ) {
        return stage(blockX >> CELL_SHIFT, blockZ >> CELL_SHIFT);
    }

    public void setStage(int cellX, int cellZ, int stage) {
        long key = key(cellX, cellZ);
        int clamped = Math.max(0, Math.min(EcologyStage.VALUES.length - 1, stage));
        if (clamped == 0) {
            if (cells.remove(key) != null) setDirty();
        } else if (!Integer.valueOf(clamped).equals(cells.put(key, clamped))) {
            setDirty();
        }
    }

    public void setStageAt(int blockX, int blockZ, int stage) {
        setStage(blockX >> CELL_SHIFT, blockZ >> CELL_SHIFT, stage);
    }

    public static EcologySavedData load(CompoundTag tag) {
        EcologySavedData data = new EcologySavedData();
        ListTag list = tag.getList("cells", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag cell = list.getCompound(i);
            data.cells.put(key(cell.getInt("x"), cell.getInt("z")), cell.getInt("stage"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, Integer> entry : cells.entrySet()) {
            CompoundTag cell = new CompoundTag();
            cell.putInt("x", (int) (entry.getKey() >> 32));
            cell.putInt("z", (int) (long) entry.getKey());
            cell.putInt("stage", entry.getValue());
            list.add(cell);
        }
        tag.put("cells", list);
        return tag;
    }
}
