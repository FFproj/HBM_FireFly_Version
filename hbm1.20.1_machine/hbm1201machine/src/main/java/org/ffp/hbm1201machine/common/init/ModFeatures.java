package org.ffp.hbm1201machine.common.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.world.MeteorImpactFeature;
import org.ffp.hbm1201machine.common.world.NmlSurfaceFeature;
import org.ffp.hbm1201machine.common.world.SellafieldSpotFeature;

/** Machine-module worldgen feature types that need code. */
public final class ModFeatures {

    public static final DeferredRegister<Feature<?>> FEATURES =
        DeferredRegister.create(Registries.FEATURE, Hbm1201machine.MODID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> METEOR_IMPACT =
        FEATURES.register("meteor_impact", MeteorImpactFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> NML_SURFACE =
        FEATURES.register("nml_surface", NmlSurfaceFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SELLAFIELD_SPOT =
        FEATURES.register("sellafield_spot", SellafieldSpotFeature::new);

    private ModFeatures() {}

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
    }
}
