package org.ffp.hbm1201resource.client.fluid;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import org.ffp.hbm1201resource.Hbm1201resource;

import java.util.function.Consumer;

/** Client-only texture binding for {@link org.ffp.hbm1201resource.common.fluid.ResourceFluidType}. */
public final class ResourceFluidClientTextures {

    private ResourceFluidClientTextures() {
    }

    public static void apply(String id, Consumer<IClientFluidTypeExtensions> consumer) {
        ResourceLocation still = new ResourceLocation(Hbm1201resource.MODID, "block/fluid_" + id + "_still");
        consumer.accept(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return still;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return still;
            }

            @Override
            public int getTintColor() {
                return 0xFFFFFFFF;
            }
        });
    }
}
