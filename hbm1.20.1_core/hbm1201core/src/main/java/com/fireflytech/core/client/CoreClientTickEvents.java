package com.fireflytech.core.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.client.machine.SliceBakeQueue;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;
import com.fireflytech.core.client.render.state.MachineRenderStateCache;

/**
 * Drains the budgeted slice-bake queue at the end of each client tick. Living on the FORGE bus
 * keeps the queue off both the chunk-build thread and the render thread.
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class CoreClientTickEvents {

    private CoreClientTickEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            SliceBakeQueue.drain();
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            MachineRenderStateCache.clear();
            MachineRenderAnimationCache.clear();
        }
    }
}
