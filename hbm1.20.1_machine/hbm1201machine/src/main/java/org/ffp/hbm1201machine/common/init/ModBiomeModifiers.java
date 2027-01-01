package org.ffp.hbm1201machine.common.init;

import com.mojang.serialization.Codec;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.world.GatedAddFeaturesBiomeModifier;

/**
 * Biome-modifier serializer registry (分析/1032). JSON files use
 * {@code "type": "hbm1201machine:gated_add_features"}.
 */
public final class ModBiomeModifiers {

    public static final DeferredRegister<Codec<? extends BiomeModifier>> SERIALIZERS =
        DeferredRegister.create(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS,
            Hbm1201machine.MODID);

    public static final RegistryObject<Codec<? extends BiomeModifier>> GATED_ADD_FEATURES =
        SERIALIZERS.register("gated_add_features", () -> GatedAddFeaturesBiomeModifier.CODEC);

    private ModBiomeModifiers() {
    }

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }
}
