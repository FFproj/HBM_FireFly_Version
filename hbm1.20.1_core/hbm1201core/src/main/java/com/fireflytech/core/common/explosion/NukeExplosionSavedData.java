package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import com.fireflytech.core.api.explosion.BlastJob;
import com.fireflytech.core.api.explosion.BlastShape;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-level list of paced blasts, so a blast that outlives the current tick also outlives a
 * server save/restart.
 *
 * <p>Each entry stores the shape id, the spec and the job's own state tag. Jobs are created
 * lazily on the first tick after loading, because {@link SavedData#load(CompoundTag)} has no
 * level to pass to {@link BlastShape#create}. The ray cache is intentionally not saved: like the
 * old entity, a reloaded blast rebuilds it against the current terrain.</p>
 *
 * <p>The saved-data name stays {@code hbm1201nuclear_nuke_blasts}; flat tags written before the
 * shape registry are migrated through {@link ScheduledNukeExplosion#fromTag}.</p>
 */
public final class NukeExplosionSavedData extends SavedData {

    public static final String NAME = "hbm1201nuclear_nuke_blasts";

    private static final class Pending {
        final ResourceLocation shape;
        final BlockPos center;
        final ExplosionSpec spec;
        CompoundTag jobTag;
        BlastJob job;

        Pending(ResourceLocation shape, BlockPos center, ExplosionSpec spec,
                CompoundTag jobTag, BlastJob job) {
            this.shape = shape;
            this.center = center;
            this.spec = spec;
            this.jobTag = jobTag;
            this.job = job;
        }
    }

    private final List<Pending> pending = new ArrayList<>();

    public static NukeExplosionSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            NukeExplosionSavedData::load, NukeExplosionSavedData::new, NAME);
    }

    /** Non-creating lookup for the per-tick driver: no pending data means no file is written. */
    public static NukeExplosionSavedData peek(ServerLevel level) {
        return level.getDataStorage().get(NukeExplosionSavedData::load, NAME);
    }

    public static NukeExplosionSavedData load(CompoundTag tag) {
        NukeExplosionSavedData data = new NukeExplosionSavedData();
        ListTag list = tag.getList("blasts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (entry.contains("shape") && entry.contains("spec")) {
                ResourceLocation shape = ResourceLocation.tryParse(entry.getString("shape"));
                if (shape == null) continue;
                BlockPos center = new BlockPos(entry.getInt("x"), entry.getInt("y"),
                    entry.getInt("z"));
                ExplosionSpec spec = ExplosionSpec.load(entry.getCompound("spec"));
                CompoundTag jobTag = entry.contains("job")
                    ? entry.getCompound("job") : new CompoundTag();
                data.pending.add(new Pending(shape, center, spec, jobTag, null));
            } else {
                // Pre-shape-registry format: a flat ScheduledNukeExplosion tag.
                ScheduledNukeExplosion blast = ScheduledNukeExplosion.fromTag(entry);
                if (blast.isDone()) continue;
                data.pending.add(new Pending(legacyShape(blast), blast.center(), blast.spec(),
                    blast.save(), blast));
            }
        }
        return data;
    }

    private static ResourceLocation legacyShape(ScheduledNukeExplosion blast) {
        if (blast.isSpherical()) return ExplosionEngine.SHAPE_SPHERE;
        if (blast.spec().type() == ExplosionType.NUKE
            || blast.spec().type() == ExplosionType.BALEFIRE) {
            return ExplosionEngine.SHAPE_COLUMN;
        }
        return ExplosionEngine.SHAPE_RAYS;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Pending entry : pending) {
            CompoundTag out = new CompoundTag();
            out.putInt("x", entry.center.getX());
            out.putInt("y", entry.center.getY());
            out.putInt("z", entry.center.getZ());
            out.putString("shape", entry.shape.toString());
            out.put("spec", entry.spec.save());
            CompoundTag job = entry.job != null ? entry.job.save() : entry.jobTag;
            if (job != null) out.put("job", job);
            list.add(out);
        }
        tag.put("blasts", list);
        return tag;
    }

    public void add(ResourceLocation shape, BlockPos center, ExplosionSpec spec, BlastJob job) {
        pending.add(new Pending(shape, center, spec, null, job));
        setDirty();
    }

    public int size() {
        return pending.size();
    }

    public boolean isEmpty() {
        return pending.isEmpty();
    }

    /** Runs every pending blast for one tick and drops the finished ones. */
    public void tick(ServerLevel level) {
        if (pending.isEmpty()) return;
        for (int i = pending.size() - 1; i >= 0; i--) {
            Pending entry = pending.get(i);
            if (entry.job == null) {
                BlastShape shape = ExplosionEngine.shape(entry.shape);
                if (shape == null) {
                    pending.remove(i);
                    continue;
                }
                entry.job = shape.create(level, entry.center, entry.spec);
                if (entry.jobTag != null) entry.job.load(entry.jobTag);
                entry.jobTag = null;
            }
            if (entry.job.tick(level)) {
                entry.job.finish(level);
                pending.remove(i);
            }
        }
        setDirty();
    }

    /** Cancels every pending blast (debug clear). */
    public void cancelAll(ServerLevel level) {
        for (Pending entry : pending) {
            if (entry.job != null) entry.job.cancel(level);
        }
        pending.clear();
        setDirty();
    }
}
