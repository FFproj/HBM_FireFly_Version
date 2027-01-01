package com.fireflytech.core.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;

/**
 * Block-atlas RenderTypes that vanilla does not expose. The firebox inner fire uses a back-face
 * visible cutout because the grille is viewed from outside while the fire quads face inward.
 */
public final class MachineRenderTypes {

    public static final RenderType CUTOUT_NO_CULL = RenderType.create(
        "hbm_machine_cutout_no_cull",
        DefaultVertexFormat.BLOCK,
        VertexFormat.Mode.QUADS,
        131072, true, false,
        RenderType.CompositeState.builder()
            .setShaderState(new RenderStateShard.ShaderStateShard(
                GameRenderer::getRendertypeCutoutShader))
            .setTextureState(new RenderStateShard.TextureStateShard(
                TextureAtlas.LOCATION_BLOCKS, false, false))
            .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                "no_transparency", () -> { }, () -> { }))
            .setCullState(new RenderStateShard.CullStateShard(false))
            .setLightmapState(new RenderStateShard.LightmapStateShard(true))
            .setOverlayState(new RenderStateShard.OverlayStateShard(true))
            .createCompositeState(true));

    /**
     * Translucent block-atlas type with back faces visible and no depth writes, matching the old
     * HBM glass pass ({@code glDisable(GL_CULL_FACE)} + {@code glDepthMask(false)} + alpha blend).
     */
    public static final RenderType TRANSLUCENT_NO_CULL = RenderType.create(
        "hbm_machine_translucent_no_cull",
        DefaultVertexFormat.BLOCK,
        VertexFormat.Mode.QUADS,
        262144, true, true,
        RenderType.CompositeState.builder()
            .setShaderState(new RenderStateShard.ShaderStateShard(
                GameRenderer::getRendertypeTranslucentShader))
            .setTextureState(new RenderStateShard.TextureStateShard(
                TextureAtlas.LOCATION_BLOCKS, false, true))
            .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                "translucent_transparency", () -> {
                    RenderSystem.enableBlend();
                    RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                        GlStateManager.SourceFactor.ONE,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                }, () -> {
                    RenderSystem.disableBlend();
                    RenderSystem.defaultBlendFunc();
                }))
            .setCullState(new RenderStateShard.CullStateShard(false))
            .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
            .setLightmapState(new RenderStateShard.LightmapStateShard(true))
            .setOverlayState(new RenderStateShard.OverlayStateShard(true))
            .createCompositeState(true));

    private MachineRenderTypes() {}

    public static RenderType cutoutNoCull() {
        return CUTOUT_NO_CULL;
    }

    public static RenderType translucentNoCull() {
        return TRANSLUCENT_NO_CULL;
    }
}
