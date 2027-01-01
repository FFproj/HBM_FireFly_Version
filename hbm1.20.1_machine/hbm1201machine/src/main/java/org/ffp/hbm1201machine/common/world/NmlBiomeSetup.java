package org.ffp.hbm1201machine.common.world;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.ffp.hbm1201machine.common.config.WorldgenConfig;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;
import terrablender.api.Regions;
import terrablender.api.SurfaceRuleManager;

/**
 * TerraBlender wiring for the generated No Man's Land biome. Called from the mod constructor;
 * registration itself runs in common setup, before any level is created.
 */
public final class NmlBiomeSetup {

    private NmlBiomeSetup() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NmlBiomeSetup::commonSetup);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // Feature gate (分析/1032): leave the biome datapack registered but unreachable.
            if (!WorldgenConfig.nmlBiomeEnabled()) return;
            Regions.register(new NuclearWastelandRegion());
            SurfaceRuleManager.addSurfaceRules(
                SurfaceRuleManager.RuleCategory.OVERWORLD,
                Hbm1201nuclear.MODID,
                NmlSurfaceRules.makeRules());
        });
    }
}
