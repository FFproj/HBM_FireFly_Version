package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-level list of running F.L.E.I.J.A. spheres. The old {@code EntityNukeExplosionMK3} was a
 * saved entity, so the spiral position and speed must survive a server restart.
 */
public final class FleijaBlastSavedData extends SavedData {

    public static final String NAME = "hbm1201nuclear_fleija_blasts";

    private final List<FleijaBlast> blasts = new ArrayList<>();

    public static FleijaBlastSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            FleijaBlastSavedData::load, FleijaBlastSavedData::new, NAME);
    }

    /** Non-creating lookup for the per-tick driver: no pending data means no file is written. */
    public static FleijaBlastSavedData peek(ServerLevel level) {
        return level.getDataStorage().get(FleijaBlastSavedData::load, NAME);
    }

    public static FleijaBlastSavedData load(CompoundTag tag) {
        FleijaBlastSavedData data = new FleijaBlastSavedData();
        ListTag list = tag.getList("blasts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            data.blasts.add(FleijaBlast.load(list.getCompound(i)));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (FleijaBlast blast : blasts) {
            list.add(blast.save());
        }
        tag.put("blasts", list);
        return tag;
    }

    public void add(FleijaBlast blast) {
        blasts.add(blast);
        setDirty();
    }

    public int size() {
        return blasts.size();
    }

    public boolean isEmpty() {
        return blasts.isEmpty();
    }

    public void tick(ServerLevel level) {
        if (blasts.isEmpty()) return;
        for (int i = blasts.size() - 1; i >= 0; i--) {
            if (blasts.get(i).tick(level)) {
                blasts.remove(i);
            }
        }
        setDirty();
    }

    public void clear() {
        blasts.clear();
        setDirty();
    }
}
