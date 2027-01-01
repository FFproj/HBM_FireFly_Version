package org.ffp.hbm1201resource.common.fluid;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.client.fluid.ResourceFluidClientTextures;

import java.util.function.Consumer;

/**
 * Generic Forge fluid type for the ported legacy fluids. Server-side it only carries density/
 * viscosity/temperature; the still/flowing textures are installed client-side via
 * {@link ResourceFluidClientTextures} (DistExecutor keeps the client class off dedicated servers).
 */
public class ResourceFluidType extends FluidType {

    private final String id;
    private final int color;

    public ResourceFluidType(FluidInfo info) {
        super(FluidType.Properties.create()
            .descriptionId("fluid.hbm1201resource." + info.id())
            // Forge density is signed: negative = lighter than air.
            .density(info.has(FluidInfo.GASEOUS) || info.has(FluidInfo.GASEOUS_ART) ? -1_000 : 1_000)
            .viscosity(info.has(FluidInfo.VISCOUS) ? 3_000 : 1_000)
            .temperature(info.temperatureK())
            .canConvertToSource(false));
        this.id = info.id();
        this.color = info.color();
    }

    public String fluidId() {
        return id;
    }

    public int color() {
        return color;
    }

    /**
     * Empty vanilla buckets must be able to take ported fluids out of tanks. The fluid's own
     * {@code getBucket()} is AIR because {@code ModFluids} does not set ForgeFlowingFluid's bucket
     * property, so resolve the legacy {@code <id>_bucket} item registered by {@code ModItems}.
     */
    @Override
    public ItemStack getBucket(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;
        String fluidId = ResourceFluids.idOf(stack.getFluid());
        if (fluidId == null) return ItemStack.EMPTY;
        Item bucket = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation(Hbm1201resource.MODID, fluidId + "_bucket"));
        if (bucket == null || bucket == Items.AIR) return ItemStack.EMPTY;
        return new ItemStack(bucket);
    }

    @Override
    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
        // FluidType's constructor calls initializeClient() before our `id` field is assigned.
        // Derive the id from the already-initialized description id instead.
        String descriptionId = getDescriptionId();
        String fluidId = descriptionId.substring("fluid.hbm1201resource.".length());
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> ResourceFluidClientTextures.apply(fluidId, consumer));
    }
}

