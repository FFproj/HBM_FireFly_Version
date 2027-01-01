package org.ffp.hbm1201nuclear.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * The old RenderTorex / ParticleMukeCloud GL state, expressed as render types:
 * {@code position_color_tex} (no lighting, fog, lightmap or overlay), no culling, no depth write.
 *
 * <p>Two blend modes: alpha for the cloud sprites, {@code SRC_ALPHA, ONE} (lightning/additive) for
 * the flare and shockwave quads.</p>
 */
public final class NukeCloudRenderTypes extends RenderType {

    private NukeCloudRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode,
                                 int size, boolean crumbling, boolean sorting,
                                 Runnable onEnable, Runnable onDisable) {
        super(name, format, mode, size, crumbling, sorting, onEnable, onDisable);
        throw new IllegalStateException("This class must not be instantiated");
    }

    public static RenderType cloud(ResourceLocation texture) {
        return create("hbm_cloud_" + suffix(texture), texture, TRANSLUCENT_TRANSPARENCY);
    }

    public static RenderType additive(ResourceLocation texture) {
        return create("hbm_cloud_additive_" + suffix(texture), texture, LIGHTNING_TRANSPARENCY);
    }

    /**
     * Textureless additive triangles, the old {@code RenderSmallNukeMK4#renderFlash} state
     * ({@code position_color}, {@code SRC_ALPHA, ONE}, no depth write, no culling).
     */
    public static RenderType additiveColor() {
        CompositeState state = CompositeState.builder()
            .setShaderState(new RenderStateShard.ShaderStateShard(
                net.minecraft.client.renderer.GameRenderer::getRendertypeLightningShader))
            .setTransparencyState(LIGHTNING_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false);
        return create("hbm_cloud_additive_color", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLES, 1536, true, false, state);
    }

    /**
     * Textureless alpha-blended triangles for the Blue Rinse core sphere: plain
     * {@code position_color}, {@code SRC_ALPHA, ONE_MINUS_SRC_ALPHA}, no depth write, no culling.
     */
    public static RenderType translucentColor() {
        CompositeState state = CompositeState.builder()
            .setShaderState(POSITION_COLOR_SHADER)
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false);
        return create("hbm_cloud_translucent_color", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLES, 1536, true, false, state);
    }

    private static RenderType create(String name, ResourceLocation texture,
                                     TransparencyStateShard transparency) {
        CompositeState state = CompositeState.builder()
            .setShaderState(POSITION_COLOR_TEX_SHADER)
            .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
            .setTransparencyState(transparency)
            .setCullState(NO_CULL)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false);
        return create(name, DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS, 1536, true, false, state);
    }

    private static String suffix(ResourceLocation texture) {
        return texture.getPath().replace('/', '_').replace('.', '_');
    }
}
