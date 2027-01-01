package org.ffp.hbm1201nuclear.client;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.client.armor.MaskArmorLayers;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.NuclearFluids;

/** Client-only render layers for the translucent fallout blocks. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT)
public final class NuclearClientSetup {

    private NuclearClientSetup() {}

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        MaskArmorLayers.register(event);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        MaskArmorLayers.bake(event.getEntityModels());
        for (String skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer =
                event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new org.ffp.hbm1201nuclear.client.player.ManlyPlayerLayer(
                    renderer));
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterKeys(net.minecraftforge.client.event.RegisterKeyMappingsEvent
                                          event) {
        org.ffp.hbm1201nuclear.client.player.ArmorKeybinds.register(event);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(
                ModBlocks.TRINITITE_GLASS.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(
                NuclearFluids.CORIUM.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(
                NuclearFluids.CORIUM_FLOWING.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(
                ModBlocks.IRRADIATED_BAMBOO.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(
                ModBlocks.IRRADIATED_KELP.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(
                ModBlocks.IRRADIATED_KELP_PLANT.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(
                ModBlocks.SA_FLAME.get(), RenderType.cutout());
            // Cross/flat plant models need cutout; without it the transparent background
            // renders as a black/yellow billboard.
            for (net.minecraft.world.level.block.Block plant : new net.minecraft.world.level.block.Block[]{
                ModBlocks.PLANT_DEAD.get(), ModBlocks.PLANT_FLOWER.get(),
                ModBlocks.PLANT_TALL.get(), ModBlocks.PLANT_REEDS.get(),
                ModBlocks.IRRADIATED_SCULK_VEIN.get()}) {
                ItemBlockRenderTypes.setRenderLayer(plant, RenderType.cutout());
            }
        });
    }
}
