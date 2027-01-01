package org.ffp.hbm1201nuclear.client.render;

import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201nuclear.common.entity.GlowingOneEntity;

/**
 * Old {@code RenderGlowingOne}: the vanilla zombie model with the community edition
 * {@code glowingone.png}, plus an emissive eye layer ({@code glowingone_e.png}).
 */
public class GlowingOneRenderer
    extends MobRenderer<GlowingOneEntity, ZombieModel<GlowingOneEntity>> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201nuclear:textures/entity/glowing_one.png");
    private static final ResourceLocation EYES =
        new ResourceLocation("hbm1201nuclear:textures/entity/glowing_one_e.png");

    public GlowingOneRenderer(EntityRendererProvider.Context context) {
        super(context, model(context), 0.5F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return RenderType.eyes(EYES);
            }
        });
    }

    private static ZombieModel<GlowingOneEntity> model(EntityRendererProvider.Context context) {
        return new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE));
    }

    @Override
    public ResourceLocation getTextureLocation(GlowingOneEntity entity) {
        return TEXTURE;
    }
}
