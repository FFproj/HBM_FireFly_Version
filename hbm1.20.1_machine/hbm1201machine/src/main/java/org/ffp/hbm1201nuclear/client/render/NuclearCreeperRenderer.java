package org.ffp.hbm1201nuclear.client.render;

import net.minecraft.client.model.CreeperModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201nuclear.common.entity.NuclearCreeper;

/**
 * Old {@code RenderCreeperUniversal} for {@code EntityCreeperNuclear}: the vanilla creeper model
 * with the old nuclear creeper texture.
 */
public class NuclearCreeperRenderer
    extends MobRenderer<NuclearCreeper, CreeperModel<NuclearCreeper>> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201nuclear:textures/entity/creeper.png");

    public NuclearCreeperRenderer(EntityRendererProvider.Context context) {
        super(context, model(context), 0.5F);
    }

    /** Extracted so the super() argument holds no inline new (devmonitor verifier trap). */
    private static CreeperModel<NuclearCreeper> model(EntityRendererProvider.Context context) {
        return new CreeperModel<>(context.bakeLayer(ModelLayers.CREEPER));
    }

    @Override
    public ResourceLocation getTextureLocation(NuclearCreeper entity) {
        return TEXTURE;
    }
}
