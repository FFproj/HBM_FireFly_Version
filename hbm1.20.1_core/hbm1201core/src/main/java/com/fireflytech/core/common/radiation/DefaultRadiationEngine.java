package com.fireflytech.core.common.radiation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.radiation.RadiationSystem;
import com.fireflytech.core.common.config.Config;

import java.util.List;

/**
 * The core's working {@link RadiationSystem.Engine}: the per-dimension chunk field
 * ({@link RadiationSavedData}) and the per-entity dose ({@link EntityRadiation}).
 *
 * <p>Installed by {@code CoreEngines.installDefaults()}. A content module may replace it through
 * {@link RadiationSystem#install}, but the default is complete and is what the old nuclear module
 * used.</p>
 */
public final class DefaultRadiationEngine implements RadiationSystem.Engine {

    private DefaultRadiationEngine() {}

    public static void install() {
        RadiationSystem.install(new DefaultRadiationEngine());
    }

    @Override
    public double doseRate(Level level, BlockPos pos) {
        // Old ChunkRadiationManager never runs (and never loads chunk data) when the chunk
        // radiation system is off, so the field reads as zero everywhere.
        if (!Config.radiationEnabled || !Config.radiationChunkField) return 0.0D;
        if (!(level instanceof ServerLevel serverLevel)) return 0.0D;
        return RadiationSavedData.get(serverLevel).doseAt(pos);
    }

    @Override
    public void pulse(Level level, BlockPos pos, double amount) {
        if (!(level instanceof ServerLevel serverLevel) || amount <= 0.0D) return;
        RadiationSavedData.get(serverLevel).add(pos, amount);
    }

    @Override
    public void pulseArea(Level level, BlockPos pos, double amount, double radius) {
        if (!(level instanceof ServerLevel serverLevel) || amount <= 0.0D || radius <= 0.0D) return;
        RadiationSavedData data = RadiationSavedData.get(serverLevel);
        int chunkRadius = (int) Math.ceil(radius / 16.0D);
        ChunkPos centre = new ChunkPos(pos);
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                ChunkPos chunk = new ChunkPos(centre.x + dx, centre.z + dz);
                double cx = chunk.getMinBlockX() + 8.5D;
                double cz = chunk.getMinBlockZ() + 8.5D;
                double distance = Math.sqrt((cx - pos.getX()) * (cx - pos.getX())
                    + (cz - pos.getZ()) * (cz - pos.getZ()));
                if (distance > radius) continue;
                double share = amount * (1.0D - distance / radius);
                if (share <= 0.0D) continue;
                data.add(new BlockPos(chunk.getMinBlockX() + 8, pos.getY(),
                    chunk.getMinBlockZ() + 8), share);
            }
        }
    }

    @Override
    public double field(Level level, ChunkPos chunk) {
        if (!Config.radiationEnabled || !(level instanceof ServerLevel serverLevel)) return 0.0D;
        RadiationSavedData data = RadiationSavedData.peek(serverLevel);
        return data == null ? 0.0D : data.doseAtChunk(chunk);
    }

    @Override
    public void setField(Level level, ChunkPos chunk, double value) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        RadiationSavedData.get(serverLevel).set(chunk, value);
    }

    @Override
    public List<ChunkPos> hotChunks(Level level, double threshold) {
        if (!Config.radiationEnabled || !(level instanceof ServerLevel serverLevel)) return List.of();
        RadiationSavedData data = RadiationSavedData.peek(serverLevel);
        return data == null ? List.of() : data.hotChunks(threshold);
    }

    @Override
    public void clear(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        RadiationSavedData data = RadiationSavedData.peek(serverLevel);
        if (data != null) data.clear();
    }

    @Override
    public double dose(LivingEntity entity) {
        // Old HbmLivingProps.getRadiation returned 0 while contamination was disabled, and the
        // stored value was left untouched so re-enabling restores it.
        if (!Config.contaminationEnabled) return 0.0D;
        return EntityRadiation.get(entity);
    }

    @Override
    public void addDose(LivingEntity entity, double amount) {
        if (!Config.contaminationEnabled) return;
        if (entity.level().isClientSide) return;
        EntityRadiation.add(entity, amount);
    }

    @Override
    public void setDose(LivingEntity entity, double dose) {
        if (!Config.contaminationEnabled) return;
        if (entity.level().isClientSide) return;
        EntityRadiation.set(entity, dose);
    }
}
