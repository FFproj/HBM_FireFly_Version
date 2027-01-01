package org.ffp.hbm1201resource.common.fluid;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201resource.Hbm1201resource;

/**
 * Maps legacy fluid ids (as used by {@link FluidData}) to Forge {@link Fluid} instances and back.
 * Water/lava are vanilla; every other legacy fluid is registered by {@code ModFluids}.
 */
public final class ResourceFluids {

    /** @return the source fluid for a legacy id, or {@code null} if the id is unknown. */
    public static Fluid byId(String id) {
        if (id == null) return null;
        if (id.equals("water")) return Fluids.WATER;
        if (id.equals("lava")) return Fluids.LAVA;
        Fluid fluid = ForgeRegistries.FLUIDS.getValue(new ResourceLocation(Hbm1201resource.MODID, id));
        return fluid != null && FluidTraits.get(id) != null ? fluid : null;
    }

    /** @return the legacy id for a source or flowing fluid, or {@code null} for foreign fluids. */
    public static String idOf(Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) return null;
        if (fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER) return "water";
        if (fluid == Fluids.LAVA || fluid == Fluids.FLOWING_LAVA) return "lava";
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        if (key == null || !key.getNamespace().equals(Hbm1201resource.MODID)) return null;
        String path = key.getPath();
        if (path.endsWith("_flowing")) path = path.substring(0, path.length() - "_flowing".length());
        return FluidTraits.get(path) != null ? path : null;
    }

    private ResourceFluids() {}
}
