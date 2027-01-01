package com.fireflytech.core.client.machine;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.api.machine.MachineSpec;
import com.fireflytech.core.api.render.MachineRenderSpec;
import com.fireflytech.core.client.render.ber.MachineBerRenderer;
import com.fireflytech.core.client.render.descriptor.RenderDescriptorRegistry;

import java.util.List;

import org.slf4j.Logger;

/**
 * Client-only registration for a kit (分析/241 P4): code-authored descriptors go into the
 * programmatic registry immediately (before the first resource reload, so the static model loader
 * can read their group split), and the generic BER is attached to the kit's shared block entity.
 */
public final class CoreKitRenderers {

    private static final Logger LOGGER = LogUtils.getLogger();

    private CoreKitRenderers() {
    }

    public static void install(IEventBus modBus, String modid,
                               RegistryObject<BlockEntityType<?>> beType,
                               List<MachineSpec> specs) {
        int registered = 0;
        for (MachineSpec spec : specs) {
            MachineRenderSpec render = spec.render();
            if (render == null) continue;
            RenderDescriptorRegistry.register(
                render.toDescriptor(new ResourceLocation(modid, spec.id())));
            registered++;
        }
        LOGGER.info("Registered {} programmatic render descriptors for {} (total {})",
            registered, modid, RenderDescriptorRegistry.programmaticCount());
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(beType.get(), MachineBerRenderer::new);
            LOGGER.info("Registered MachineBerRenderer for {} kit block entities", modid);
        });
    }
}
