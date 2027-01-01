package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.entity.EntityMissileCustom;

/**
 * Old {@code RenderMissileCustom}: the actual stacked part models, oriented by the entity's
 * yaw/pitch. The old renderer used (yaw - 90) around +Y, pitch around Z, then (yaw - 90) around
 * -Y; that keeps the model's +Y axis aligned with the flight direction.
 */
public class MissileCustomRenderer extends EntityRenderer<EntityMissileCustom> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201machine", "textures/item/missile_custom.png");

    public MissileCustomRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.6F;
    }

    @Override
    public void render(EntityMissileCustom entity, float entityYaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int packedLight) {
        float yaw = net.minecraft.util.Mth.rotLerp(partialTick, entity.yRotO,
            entity.getYRot());
        float pitch = net.minecraft.util.Mth.lerp(partialTick, entity.xRotO,
            entity.getXRot());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(pitch));
        pose.mulPose(Axis.YN.rotationDegrees(yaw - 90.0F));
        MissilePreviewRenderer.render(entity.visualStack(), pose, buffers, packedLight,
            OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityMissileCustom entity) {
        return TEXTURE;
    }
}
