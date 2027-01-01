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

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Splits a baked static model into multiple chunk RenderTypes by quad sprite. The descriptor's
 * material render_type wins over the model JSON fallback, so glass/emissive/translucent materials
 * can coexist in one machine without a per-model OBJ patch.
 */
public final class MaterialRenderTypeBakedModel implements BakedModel, IForgeBakedModel {

    private final BakedModel delegate;
    private final Map<TextureAtlasSprite, RenderType> spriteTypes;
    private final RenderType fallback;
    private final ChunkRenderTypeSet renderTypes;

    MaterialRenderTypeBakedModel(BakedModel delegate, Map<TextureAtlasSprite, RenderType> spriteTypes,
                                 RenderType fallback) {
        this.delegate = delegate;
        this.spriteTypes = Map.copyOf(spriteTypes);
        this.fallback = fallback;
        Collection<RenderType> types = new LinkedHashSet<>(spriteTypes.values());
        types.add(fallback);
        this.renderTypes = ChunkRenderTypeSet.of(types);
    }

    private RenderType typeFor(@Nullable TextureAtlasSprite sprite) {
        if (sprite == null) return fallback;
        return spriteTypes.getOrDefault(sprite, fallback);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand,
                                             @NotNull ModelData data) {
        return renderTypes;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                    @NotNull RandomSource rand) {
        return delegate.getQuads(state, side, rand);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                    @NotNull RandomSource rand, @NotNull ModelData data,
                                    @Nullable RenderType renderType) {
        List<BakedQuad> all = delegate.getQuads(state, side, rand, data, renderType);
        if (renderType == null) return all;
        List<BakedQuad> out = new ArrayList<>(all.size());
        for (BakedQuad quad : all) {
            if (renderType.equals(typeFor(quad.getSprite()))) out.add(quad);
        }
        return out;
    }

    @Override public boolean useAmbientOcclusion() { return delegate.useAmbientOcclusion(); }
    @Override public boolean isGui3d() { return delegate.isGui3d(); }
    @Override public boolean usesBlockLight() { return delegate.usesBlockLight(); }
    @Override public boolean isCustomRenderer() { return delegate.isCustomRenderer(); }
    @Override public TextureAtlasSprite getParticleIcon() { return delegate.getParticleIcon(); }
    @Override public ItemTransforms getTransforms() { return delegate.getTransforms(); }
    @Override public ItemOverrides getOverrides() { return delegate.getOverrides(); }
}
