package org.ffp.hbm1201machine.common.event;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.radio.RttySystem;

/**
 * Publishes the RTTY message queue once per server tick in the START phase, before block entities
 * tick — the same position the old PRE-phase {@code updateBroadcastQueue} occupied, so a receiver
 * sees the test channel and same-tick messages with a matching stamp.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RadioTickEvents {

    private RadioTickEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        RttySystem.publish(event.getServer());
    }
}
