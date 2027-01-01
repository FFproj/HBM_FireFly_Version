package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.NotNull;

/** Old {@code SatelliteLunarMiner}: miner variant; MVP shares the miner cargo pool. */
public final class LunarMinerSatellite extends MinerSatellite {

    public static final ResourceLocation ID = new ResourceLocation("hbm1201machine", "lunar_miner");

    public static final SatelliteType TYPE = new SatelliteType() {
        @Override
        public @NotNull ResourceLocation id() {
            return ID;
        }

        @Override
        public @NotNull Satellite create() {
            return new LunarMinerSatellite();
        }

        @Override
        public Item item() {
            return ModItems.SAT_LUNAR_MINER.get();
        }
    };

    @Override
    public SatelliteType type() {
        return TYPE;
    }

    @Override
    public String cargoPool() {
        return MinerCargo.LUNAR;
    }
}
