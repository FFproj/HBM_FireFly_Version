package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Registry lookups for the RBMK thermal columns (all first-party fluids live in hbm1201resource). */
final class RbmkFluids {

    private RbmkFluids() {}

    static @Nullable Fluid of(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }
}
