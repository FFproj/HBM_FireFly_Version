package org.ffp.hbm1201machine.common.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.common.satellite.SatelliteSavedData;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.config.FeatureConfig;

/**
 * Old satellite {@code onUpdateTick} driver. Port satellites had no tick path; this advances them
 * once per second (science/data production, timers) without creating the saved-data file when no
 * satellite exists.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SatelliteTickEvents {

    private SatelliteTickEvents() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        // Feature gate (分析/1030): satellites are dormant, not deleted, when disabled.
        if (!FeatureConfig.satellitesEnabled()) return;
        if (!(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % 20L != 0L) return;
        SatelliteSavedData data = level.getDataStorage().get(
            SatelliteSavedData::load, SatelliteSavedData.DATA_NAME);
        if (data != null) data.tick(level);
    }
}
