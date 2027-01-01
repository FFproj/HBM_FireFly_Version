package com.fireflytech.core.client.machine;

import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import net.minecraftforge.client.model.obj.ObjModel;

import java.util.Map;
import java.util.function.Function;

/**
 * Unbaked geometry for the generic slice loader. Holds per-cell sub-OBJ settings and defers OBJ
 * parsing/quad baking to {@link MultiblockSliceBakedModel}, so large machines pay only for cells
 * that are actually rendered.
 */
public final class MultiblockSliceGeometry implements IUnbakedGeometry<MultiblockSliceGeometry> {

    private final Map<BlockPos, ObjModel.ModelSettings> slices;

    MultiblockSliceGeometry(Map<BlockPos, ObjModel.ModelSettings> slices) {
        this.slices = slices;
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                           Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState,
                           ItemOverrides overrides, ResourceLocation modelLocation) {
        TextureAtlasSprite particle = spriteGetter.apply(context.getMaterial("particle"));
        MultiblockSliceBakedModel model = new MultiblockSliceBakedModel(slices, particle, context,
            baker, spriteGetter, modelState, overrides, modelLocation,
            context.useAmbientOcclusion(), context.useBlockLight(), context.isGui3d(),
            context.getTransforms());
        // The master block renders the origin cell and has no world-position ModelData to mark a
        // section dirty, so warm it during the model-bake phase.
        model.warm(BlockPos.ZERO);
        return model;
    }
}
