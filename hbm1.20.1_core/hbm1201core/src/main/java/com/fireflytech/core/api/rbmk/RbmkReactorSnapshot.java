package com.fireflytech.core.api.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable, serialisable picture of a reactor. Produced every few ticks (or on demand by a
 * console), sent to clients, and safe to store in item NBT / disk.
 */
public record RbmkReactorSnapshot(
    BlockPos min,
    BlockPos max,
    List<RbmkColumnSnapshot> columns,
    double totalFlux,
    double totalHeat,
    double maxHeat,
    int rodCount,
    double periodTicks,
    RbmkReactorStatus status
) {

    public RbmkReactorSnapshot {
        columns = columns == null ? List.of() : List.copyOf(columns);
        if (status == null) status = RbmkReactorStatus.OFFLINE;
        if (!Double.isFinite(totalFlux) || totalFlux < 0.0D) totalFlux = 0.0D;
        if (!Double.isFinite(totalHeat) || totalHeat < 0.0D) totalHeat = 0.0D;
        if (!Double.isFinite(maxHeat) || maxHeat < 0.0D) maxHeat = 0.0D;
        if (!Double.isFinite(periodTicks)) periodTicks = 0.0D;
        rodCount = Math.max(0, rodCount);
    }

    public int columnCount() {
        return columns.size();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (min != null) tag.putLong("min", min.asLong());
        if (max != null) tag.putLong("max", max.asLong());
        tag.putDouble("totalFlux", totalFlux);
        tag.putDouble("totalHeat", totalHeat);
        tag.putDouble("maxHeat", maxHeat);
        tag.putInt("rods", rodCount);
        tag.putDouble("period", periodTicks);
        tag.putString("status", status.name());
        ListTag list = new ListTag();
        for (RbmkColumnSnapshot column : columns) {
            list.add(column.save());
        }
        tag.put("columns", list);
        return tag;
    }

    public static RbmkReactorSnapshot load(CompoundTag tag) {
        BlockPos min = tag.contains("min") ? BlockPos.of(tag.getLong("min")) : BlockPos.ZERO;
        BlockPos max = tag.contains("max") ? BlockPos.of(tag.getLong("max")) : BlockPos.ZERO;
        List<RbmkColumnSnapshot> columns = new ArrayList<>();
        ListTag list = tag.getList("columns", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            columns.add(RbmkColumnSnapshot.load(list.getCompound(i)));
        }
        RbmkReactorStatus status;
        try {
            status = RbmkReactorStatus.valueOf(tag.getString("status"));
        } catch (IllegalArgumentException ex) {
            status = RbmkReactorStatus.OFFLINE;
        }
        return new RbmkReactorSnapshot(min, max, Collections.unmodifiableList(columns),
            tag.getDouble("totalFlux"), tag.getDouble("totalHeat"), tag.getDouble("maxHeat"),
            tag.getInt("rods"), tag.getDouble("period"), status);
    }
}
