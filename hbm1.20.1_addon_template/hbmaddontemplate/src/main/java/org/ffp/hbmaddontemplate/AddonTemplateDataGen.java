package org.ffp.hbmaddontemplate;

import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.common.datagen.MachineDataProvider;

/**
 * Datagen entry point (分析/241 P5): {@code ./gradlew runData} writes blockstate, block/item model,
 * render descriptor JSON and {@code en_us.json} for every spec into {@code src/generated/resources}.
 */
@Mod.EventBusSubscriber(modid = AddonTemplate.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AddonTemplateDataGen {

    private AddonTemplateDataGen() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(event.includeClient(),
            new MachineDataProvider(event.getGenerator().getPackOutput(),
                AddonTemplate.MODID, AddonTemplate.KIT.specs()));
        event.getGenerator().addProvider(event.includeServer(),
            new AddonRecipeProvider(event.getGenerator().getPackOutput()));
    }
}
