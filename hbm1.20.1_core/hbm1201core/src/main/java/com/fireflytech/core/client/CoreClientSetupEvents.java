package com.fireflytech.core.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.client.machine.MultiblockSliceLoader;
import com.fireflytech.core.client.machine.SliceBakeQueue;
import com.fireflytech.core.client.machine.StaticMachineLoader;
import com.fireflytech.core.client.render.descriptor.RenderDescriptorReloadListener;

/** Client-only setup for the core render framework. */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT)
public final class CoreClientSetupEvents {

    private CoreClientSetupEvents() {
    }

    @SubscribeEvent
    public static void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register("slice", MultiblockSliceLoader.INSTANCE);
        event.register("static_machine", StaticMachineLoader.INSTANCE);
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(RenderDescriptorReloadListener.INSTANCE);
    }

    @SubscribeEvent
    public static void onBakingCompleted(ModelEvent.BakingCompleted event) {
        // Old MultiblockSliceBakedModel instances are discarded on reload; drop their queued bakes.
        SliceBakeQueue.clear();
    }
}
