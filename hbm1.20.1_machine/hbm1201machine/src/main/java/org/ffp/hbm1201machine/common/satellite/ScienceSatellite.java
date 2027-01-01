package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteType;

/**
 * Science probe, ported from {@code SatelliteScience}'s drive-data half. Every
 * {@link #COOLDOWN} ticks it queues an empty disk -> raw flight data; the drive enclosure can then
 * swap an empty disk for the queued data disk.
 *
 * <p>The old sensor-relay (100 in-game hours -> orbit data) and space-assembler halves are not
 * ported; this port's scanner/mapper satellites remain map-only.
 */
public final class ScienceSatellite extends Satellite {

    /** Old {@code 15 * 60 * 20}. */
    public static final long COOLDOWN = 18_000L;

    private final ScienceSatelliteType type;
    private long lastScience;

    ScienceSatellite(ScienceSatelliteType type) {
        this.type = type;
    }

    @Override
    public SatelliteType type() {
        return type;
    }

    @Override
    public void tick(Level level) {
        // Feature gate (分析/1030): keep the satellite but stop producing data disks.
        if (!org.ffp.hbm1201machine.common.config.FeatureConfig.scienceEnabled()) return;
        if (level.getGameTime() < lastScience + COOLDOWN) return;
        produceData("disk_empty", "disk_flightdata");
        lastScience = level.getGameTime();
    }

    @Override
    public void writeToNbt(CompoundTag tag) {
        super.writeToNbt(tag);
        tag.putLong("lastScience", lastScience);
    }

    @Override
    public void readFromNbt(CompoundTag tag) {
        super.readFromNbt(tag);
        lastScience = tag.getLong("lastScience");
    }
}
