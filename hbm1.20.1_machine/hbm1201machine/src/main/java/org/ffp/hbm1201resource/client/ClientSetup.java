package org.ffp.hbm1201resource.client;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.client.color.FluidContainerColors;
import org.ffp.hbm1201resource.common.fluid.FluidData;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.ffp.hbm1201resource.common.init.ModFluids;
import org.ffp.hbm1201resource.common.init.ModItems;

import java.util.Map;

/** Client-only registration (item color handlers). */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(FluidContainerColors::color,
            ModItems.CANISTER_FULL.get(),
            ModItems.GAS_FULL.get(),
            ModItems.FLUID_TANK_FULL.get(),
            ModItems.FLUID_TANK_LEAD_FULL.get());

        for (Map.Entry<String, ?> entry : ModItems.FLUID_BUCKETS.entrySet()) {
            String bucketId = entry.getKey();
            String fluidId = bucketId.substring(0, bucketId.length() - "_bucket".length());
            FluidInfo info = FluidTraits.get(fluidId);
            int tint = info == null ? 0xFFFFFFFF : info.color();
            event.register((stack, tintIndex) -> tintIndex == 1 ? tint : -1,
                ModItems.FLUID_BUCKETS.get(bucketId).get());
        }
    }

    /**
     * Modded fluids default to the solid chunk layer; legacy fluids are translucent, so register
     * both source and flowing fluids explicitly.
     */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (FluidInfo info : FluidData.ALL) {
                if (info.id().equals("water") || info.id().equals("lava")) continue;
                if (!ModFluids.SOURCE.containsKey(info.id())) continue;
                ItemBlockRenderTypes.setRenderLayer(ModFluids.SOURCE.get(info.id()).get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING.get(info.id()).get(), RenderType.translucent());
            }
        });
    }

    private ClientSetup() {}
}
