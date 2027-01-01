package com.fireflytech.core.client.machine;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.extensions.IForgeBakedModel;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Chunk-baked block model for the static groups plus separately baked models for the animated
 * groups. The BER obtains this model through the block renderer and asks for one group at a time;
 * the static model never contains the animated groups, so there is no double rendering.
 */
public final class GroupedBakedModel implements BakedModel, IForgeBakedModel, GroupModelProvider {

    private final BakedModel staticModel;
    private final Map<String, BakedModel> groups;
    private final TextureAtlasSprite particle;
    private final boolean ao;
    private final boolean blockLight;
    private final boolean gui3d;
    private final ItemTransforms transforms;
    private final ItemOverrides overrides;
    private final ChunkRenderTypeSet renderTypes;

    GroupedBakedModel(@Nullable BakedModel staticModel, Map<String, BakedModel> groups,
                      TextureAtlasSprite particle, boolean ao, boolean blockLight, boolean gui3d,
                      ItemTransforms transforms, ItemOverrides overrides,
                      ChunkRenderTypeSet renderTypes) {
        this.staticModel = staticModel;
        this.groups = Map.copyOf(groups);
        this.particle = staticModel != null ? staticModel.getParticleIcon() : particle;
        this.ao = ao;
        this.blockLight = blockLight;
        this.gui3d = gui3d;
        this.transforms = transforms;
        this.overrides = overrides;
        this.renderTypes = renderTypes;
    }

    @Nullable
    @Override
    public BakedModel groupModel(String group) {
        return groups.get(group);
    }

    public Map<String, BakedModel> groups() {
        return groups;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand,
                                             @NotNull ModelData data) {
        return renderTypes;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                    @NotNull RandomSource rand) {
        return staticModel == null ? List.of() : staticModel.getQuads(state, side, rand);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                    @NotNull RandomSource rand, @NotNull ModelData data,
                                    @Nullable RenderType renderType) {
        return staticModel == null ? List.of()
            : staticModel.getQuads(state, side, rand, data, renderType);
    }

    @Override public boolean useAmbientOcclusion() { return staticModel != null ? staticModel.useAmbientOcclusion() : ao; }
    @Override public boolean isGui3d() { return staticModel != null ? staticModel.isGui3d() : gui3d; }
    @Override public boolean usesBlockLight() { return staticModel != null ? staticModel.usesBlockLight() : blockLight; }
    @Override public boolean isCustomRenderer() { return false; }
    @Override public TextureAtlasSprite getParticleIcon() { return particle; }
    @Override public ItemTransforms getTransforms() { return transforms; }
    @Override public ItemOverrides getOverrides() { return overrides; }
}
