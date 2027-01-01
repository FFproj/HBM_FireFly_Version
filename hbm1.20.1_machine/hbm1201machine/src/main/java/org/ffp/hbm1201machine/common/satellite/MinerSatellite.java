package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteType;

/**
 * Old {@code SatelliteMiner}: a satellite that produces cargo. The sat dock reads {@link #lastOp}
 * to enforce its 600,000 ms launch cooldown.
 */
public class MinerSatellite extends Satellite {

    public static final ResourceLocation TYPE_ID =
        new ResourceLocation("hbm1201machine", "miner");

    /** Unix millis of the last launched cargo run (old NBT key {@code lastOp}). */
    public long lastOp;

    /** Cargo pool key rolled by the sat dock (old {@code SatelliteMiner.getCargo}). */
    public String cargoPool() {
        return MinerCargo.MINER;
    }

    @Override
    public SatelliteType type() {
        return MinerSatelliteType.INSTANCE;
    }

    @Override
    public void writeToNbt(CompoundTag tag) {
        super.writeToNbt(tag);
        tag.putLong("lastOp", lastOp);
    }

    @Override
    public void readFromNbt(CompoundTag tag) {
        super.readFromNbt(tag);
        lastOp = tag.getLong("lastOp");
    }
}
