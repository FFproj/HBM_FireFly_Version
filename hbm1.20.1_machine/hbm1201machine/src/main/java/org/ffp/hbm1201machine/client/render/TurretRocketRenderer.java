package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.entity.EntityTurretRocket;

import java.util.Random;

/**
 * Old {@code RenderBullet} with {@code STYLE_ROCKET}: the {@code Rocket} part of
 * {@code projectiles.obj}, the base bullet rotations and scale plus the style's own 90/90
 * rotations. The old renderer also gave every bullet a random roll about its travel axis.
 */
public class TurretRocketRenderer extends EntityRenderer<EntityTurretRocket> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/projectiles/projectiles.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/projectiles/rocket.png");

    public TurretRocketRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.15F;
    }

    @Override
    public void render(EntityTurretRocket entity, float entityYaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int packedLight) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;
        Vec3 motion = entity.getDeltaMovement();
        float yaw = (float) Math.toDegrees(Math.atan2(motion.x, motion.z));
        float pitch = (float) Math.toDegrees(Math.atan2(motion.y,
            Math.sqrt(motion.x * motion.x + motion.z * motion.z)));

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(pitch + 180.0F));
        pose.scale(1.5F, 1.5F, 1.5F);
        pose.mulPose(Axis.XP.rotationDegrees(new Random(entity.getId()).nextInt(90) - 45.0F));
        pose.scale(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        model.renderShaded("Rocket", pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
            OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityTurretRocket entity) {
        return TEXTURE;
    }
}
