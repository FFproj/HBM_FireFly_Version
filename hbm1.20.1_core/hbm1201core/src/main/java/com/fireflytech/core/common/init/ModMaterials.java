package com.fireflytech.core.common.init;

import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.api.material.Material;
import com.fireflytech.core.api.material.MaterialProps;

/**
 * Seed entries for the material registry. Materials are plain (non-vanilla) registry
 * entries, so they are registered eagerly rather than through a {@code DeferredRegister}.
 * Content modules replace/extend these with their real material definitions.
 */
public final class ModMaterials {

    private ModMaterials() {}

    public static void registerDefaults() {
        Material.register(new ResourceLocation(FireFlyTechCore.MODID, "iron"),
            MaterialProps.of(7.87, 1538.0, 80.4, 0.0));
        Material.register(new ResourceLocation(FireFlyTechCore.MODID, "uranium"),
            MaterialProps.of(19.1, 1132.0, 27.5, 1.0));
    }
}
