package org.ffp.hbm1201nuclear.client.render;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Renderer for the server-only fallout logic entities ({@code fallout_underground},
 * {@code fallout_drying}).
 *
 * <p>They are tracked to nearby clients so the client knows they exist, but have no visual. Without
 * a registered renderer {@code EntityRenderDispatcher.shouldRender} dereferences a null renderer and
 * crashes the client as soon as the entity is in view.</p>
 */
public class InvisibleEntityRenderer<T extends Entity> extends EntityRenderer<T> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("minecraft", "textures/misc/white.png");

    public InvisibleEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        return false;
    }
}
