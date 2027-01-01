package org.ffp.hbm1201resource.common.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.world.BedrockOilFeature;
import org.ffp.hbm1201resource.common.world.ChlorineGeyserFeature;
import org.ffp.hbm1201resource.common.world.NetherGeyserFeature;

/** Resource-module worldgen feature types that need code (old MapGen* ports). */
public final class ModFeatures {

    public static final DeferredRegister<Feature<?>> FEATURES =
        DeferredRegister.create(Registries.FEATURE, Hbm1201resource.MODID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BEDROCK_OIL =
        FEATURES.register("bedrock_oil", BedrockOilFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CHLORINE_GEYSER =
        FEATURES.register("chlorine_geyser", ChlorineGeyserFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> NETHER_GEYSER =
        FEATURES.register("nether_geyser", NetherGeyserFeature::new);

    private ModFeatures() {}

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
    }
}
