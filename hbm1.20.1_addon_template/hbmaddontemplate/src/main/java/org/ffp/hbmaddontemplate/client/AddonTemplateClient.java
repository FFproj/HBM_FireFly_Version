package org.ffp.hbmaddontemplate.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import com.fireflytech.core.client.render.api.MachineRenderRegistry;
import org.ffp.hbmaddontemplate.AddonTemplate;
import org.ffp.hbmaddontemplate.DemoDroneEntity;
import org.ffp.hbmaddontemplate.DemoMachineMenu;

/** Client-only registration; the dedicated server never loads this class. */
@Mod.EventBusSubscriber(modid = AddonTemplate.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT)
public final class AddonTemplateClient {

    private AddonTemplateClient() {}

    /** CMD-303: the demo drone is a cursor-only entity (no visible model). */
    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer((EntityType<DemoDroneEntity>) AddonTemplate.DEMO_DRONE.get(),
            context -> new EntityRenderer<DemoDroneEntity>(context) {
                @Override
                public void render(DemoDroneEntity entity, float entityYaw, float partialTick,
                                   PoseStack pose, MultiBufferSource buffers, int packedLight) {
                    // Invisible by design; the radar is the only consumer.
                }

                @Override
                public ResourceLocation getTextureLocation(DemoDroneEntity entity) {
                    return new ResourceLocation("minecraft", "textures/block/stone.png");
                }
            });
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MachineRenderRegistry.registerController(
            new ResourceLocation(AddonTemplate.MODID, "demo_rotor"), DemoRotorController::new));
        // Custom menu escape hatch: the addon owns the screen for its own menu type.
        event.enqueueWork(() -> MenuScreens.register(
            AddonTemplate.DEMO_MACHINE.customMenuType(DemoMachineMenu.class),
            DemoMachineScreen::new));
    }
}
