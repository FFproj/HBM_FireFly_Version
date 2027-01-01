package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.NotNull;

/** Registered type for {@link MinerSatellite}; launched by {@code sat_miner}. */
public final class MinerSatelliteType implements SatelliteType {

    public static final MinerSatelliteType INSTANCE = new MinerSatelliteType();

    private MinerSatelliteType() {
    }

    @Override
    public @NotNull ResourceLocation id() {
        return MinerSatellite.TYPE_ID;
    }

    @Override
    public @NotNull Satellite create() {
        return new MinerSatellite();
    }

    @Override
    public Item item() {
        return ModItems.SAT_MINER.get();
    }
}
