package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-level list of running Blue Rinse blasts. The old {@code EntityNukeExplosionMK3} was a saved
 * entity, so the spiral and cloud lifetime must also survive a server restart.
 */
public final class SoliniumBlastSavedData extends SavedData {

    public static final String NAME = "hbm1201nuclear_solinium_blasts";

    private final List<SoliniumBlast> blasts = new ArrayList<>();

    public static SoliniumBlastSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            SoliniumBlastSavedData::load, SoliniumBlastSavedData::new, NAME);
    }

    /** Non-creating lookup for the per-tick driver: no pending data means no file is written. */
    public static SoliniumBlastSavedData peek(ServerLevel level) {
        return level.getDataStorage().get(SoliniumBlastSavedData::load, NAME);
    }

    public static SoliniumBlastSavedData load(CompoundTag tag) {
        SoliniumBlastSavedData data = new SoliniumBlastSavedData();
        ListTag list = tag.getList("blasts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            data.blasts.add(SoliniumBlast.load(list.getCompound(i)));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (SoliniumBlast blast : blasts) {
            list.add(blast.save());
        }
        tag.put("blasts", list);
        return tag;
    }

    public void add(SoliniumBlast blast) {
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
