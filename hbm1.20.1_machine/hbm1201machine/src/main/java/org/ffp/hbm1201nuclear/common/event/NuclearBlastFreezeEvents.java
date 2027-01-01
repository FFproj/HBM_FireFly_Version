package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import com.fireflytech.core.common.explosion.NuclearBlastFreeze;

/**
 * Cancels block updates inside an active nuclear blast box (old large explosions effectively
 * suppressed neighbour cascades while the crater was being written). Without this, the column
 * engine's flag-2 air writes still leave water free to be notified by the evaporation pass and by
 * neighbouring blocks, and the ocean refills the crater during a multi-minute Tsar carve.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NuclearBlastFreezeEvents {

    private NuclearBlastFreezeEvents() {}

    @SubscribeEvent
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() instanceof ServerLevel level
            && NuclearBlastFreeze.isFrozen(level, event.getPos())) {
            event.setCanceled(true);
        }
    }
}
