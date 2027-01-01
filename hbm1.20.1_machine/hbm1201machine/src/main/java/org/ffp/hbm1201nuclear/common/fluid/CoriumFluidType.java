package org.ffp.hbm1201nuclear.common.fluid;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;

import java.util.function.Consumer;

/** Old {@code CoriumFluid}: dense, very viscous and hot. */
public class CoriumFluidType extends FluidType {

    public CoriumFluidType() {
        super(FluidType.Properties.create()
            .descriptionId("fluid.hbm1201nuclear.corium")
            .density(600_000)
            .viscosity(12_000)
            .temperature(1_500)
            .canConvertToSource(false));
    }

    @Override
    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
        consumer.accept(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return new ResourceLocation("hbm1201nuclear", "block/corium_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return new ResourceLocation("hbm1201nuclear", "block/corium_flowing");
            }

            @Override
            public int getTintColor() {
                return 0xFFFFFFFF;
            }
        });
    }
}
