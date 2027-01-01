package org.ffp.hbm1201resource.common.event;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import com.fireflytech.core.api.material.MaterialItems;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.fluid.FluidPollutionData;
import org.ffp.hbm1201resource.common.init.ModMaterials;
import org.ffp.hbm1201resource.common.material.MoltenRegistration;
import org.ffp.hbm1201resource.common.material.ResourceMaterialItems;

/** Loading-time (MOD bus) setup for the resource module, kept out of the @Mod main class. */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CommonSetupEvents {

    private CommonSetupEvents() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModMaterials.registerDefaults();
            MoltenRegistration.registerDefaults();
            MaterialItems.setProvider(ResourceMaterialItems.INSTANCE);
            FluidPollutionData.register();
        });
    }
}
