package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Drives the two content-specific blast styles every tick. The generic paced crater
 * ({@code NukeExplosionScheduler}) and the blast freeze are core-owned and ticked by core.
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NukeTickEvents {

    private NukeTickEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        boolean pruneBursts = event.getServer().getTickCount() % 20 == 0;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            // The Blue Rinse is a vegetation-only MK3-style pass, not a scheduled crater.
            org.ffp.hbm1201nuclear.common.explosion.SoliniumScheduler.tick(level);
            // F.L.E.I.J.A. is the MK3 perfect-sphere pass.
            org.ffp.hbm1201nuclear.common.explosion.FleijaScheduler.tick(level);
            // Multi purpose bomb: cluster submunitions and the chlorine gas cloud.
            org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler.tick(level);
            // Old ModEventHandler#updateSystem pruned the detector's bursts every tick; once a
            // second is enough for a UI list and keeps the idle cost negligible.
            if (pruneBursts) {
                com.fireflytech.core.common.satellite.SatelliteDetection.prune(level);
            }
        }
    }
}
