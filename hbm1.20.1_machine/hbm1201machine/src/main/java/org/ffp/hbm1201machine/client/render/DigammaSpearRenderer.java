package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.entity.DigammaSpearEntity;

/** Old {@code RenderSpear}: the lance OBJ, translated up 15 and flipped. */
public final class DigammaSpearRenderer extends EntityRenderer<DigammaSpearEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm1201machine",
        "textures/entity/lance.png");
    private static PanelObj model;

    public DigammaSpearRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    private static PanelObj model() {
        if (model == null) {
            model = PanelObj.get(new ResourceLocation("hbm1201machine",
                "models/projectiles/lance.obj"));
        }
        return model;
    }

    @Override
    public void render(DigammaSpearEntity entity, float entityYaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int packedLight) {
        PanelObj lance = model();
        if (lance.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.0D, 15.0D, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(180.0F));
        pose.scale(2.0F, 2.0F, 2.0F);
        lance.renderAll(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
            packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(DigammaSpearEntity entity) {
        return TEXTURE;
    }
}
