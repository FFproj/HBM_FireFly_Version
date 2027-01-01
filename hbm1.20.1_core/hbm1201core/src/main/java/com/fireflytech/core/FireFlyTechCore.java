package com.fireflytech.core;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import com.fireflytech.core.api.rbmk.RbmkRules;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.config.RbmkConfig;
import com.fireflytech.core.common.init.ModBlockEntities;
import com.fireflytech.core.common.init.ModBlocks;
import com.fireflytech.core.common.init.ModCreativeTabs;
import com.fireflytech.core.common.init.ModItems;
import com.fireflytech.core.common.init.ModRecipeTypes;
import org.slf4j.Logger;

/**
 * FireFlyTechCore (mod id {@code fireflytechcore}) — engine library for the HBM Nuclear Tech
 * 1.20.1 remake.
 * No gameplay content; provides the shared infrastructure the content modules build on:
 * registration helpers, native FE, node networks, material registry, radiation/explosion
 * engine contracts, networking, GUI bases and config.
 */
@Mod(FireFlyTechCore.MODID)
public final class FireFlyTechCore {

    public static final String MODID = "fireflytechcore";
    /**
     * Stable addon API version (D24). Bump when an extension-facing signature/contract breaks;
     * additive changes keep the same value. Addons should pin the core mod version range and
     * check this at load if they need a hard guarantee.
     */
    public static final int API_VERSION = 2;
    public static final Logger LOGGER = LogUtils.getLogger();

    public FireFlyTechCore() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModRecipeTypes.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, RbmkConfig.SPEC,
            "hbm_rbmk.toml");
        RbmkRules.installSource(RbmkConfig::current);
    }
}
