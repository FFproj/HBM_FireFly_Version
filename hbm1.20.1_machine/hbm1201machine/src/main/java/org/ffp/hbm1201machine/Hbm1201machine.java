package org.ffp.hbm1201machine;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.ffp.hbm1201machine.common.init.ModBiomeModifiers;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModCreativeTabs;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModFeatures;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModLootModifiers;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.slf4j.Logger;

/**
 * hbm1201machine (hbm_machine) — the single content mod.
 *
 * <p>2026-11-12: the former {@code hbm1201resource} and {@code hbm1201nuclear} modules were
 * merged into this mod. Their registry namespaces are unchanged (so worlds, recipes and tags keep
 * resolving); only the mod id and event bus moved.
 */
@Mod(Hbm1201machine.MODID)
public final class Hbm1201machine {

    public static final String MODID = "hbm1201machine";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Hbm1201machine() {
        IEventBus modEventBus = FMLJavaModLoadingContext .get().getModEventBus();

        // Radiation/hazard tuning (old RadiationConfig). Server-authoritative, so SERVER type.
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER,
            org.ffp.hbm1201nuclear.common.config.NuclearConfig.SPEC);

        // Modpack feature gates (分析/1030). A second SERVER file so the nuclear tuning file keeps
        // its name; behaviour/recipe/worldgen switches only, never registration (config loads
        // after the registry events).
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER,
            org.ffp.hbm1201machine.common.config.FeatureConfig.SPEC,
            "hbm1201machine-features.toml");

        // World generation gates (分析/1032). COMMON: available from common setup, which is
        // where the TerraBlender region is registered; per-world SERVER configs do not exist yet.
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,
            org.ffp.hbm1201machine.common.config.WorldgenConfig.SPEC,
            "hbm1201machine-worldgen.toml");

        // Client rendering budget (RBMK distance / rod detail / Cherenkov).
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT,
            org.ffp.hbm1201machine.common.config.RbmkClientConfig.SPEC);

        // Merged content modules register on the same bus; namespaces stay per-module.
        org.ffp.hbm1201resource.Hbm1201resource.init(modEventBus);
        org.ffp.hbm1201nuclear.Hbm1201nuclear.init(modEventBus);

        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModEntities.register(modEventBus);
        ModRecipeTypes.register(modEventBus);
        ModParticles.register(modEventBus);
        ModFeatures.register(modEventBus);
        ModBiomeModifiers.register(modEventBus);
        ModLootModifiers.register(modEventBus);
        ModSounds.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        // Custom-missile parts and pre-assembled missiles (M1a/M1b): inert until assembly/flight.
        org.ffp.hbm1201machine.common.missile.MissileParts.register(modEventBus);
        org.ffp.hbm1201machine.common.missile.MissileItems.register(modEventBus);

        // TerraBlender: inject the generated No Man's Land biome into the overworld.
        org.ffp.hbm1201machine.common.world.NmlBiomeSetup.register(modEventBus);
    }
}
