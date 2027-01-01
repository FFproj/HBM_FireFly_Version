package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.entity.EntityTurretShell;

/**
 * Old {@code RenderArtilleryShell}: the {@code Grenade} part of {@code projectiles.obj} with the
 * grenade sheet, scaled (2.5, 5, 2.5) and aligned to the shell's velocity.
 */
public class TurretShellRenderer extends EntityRenderer<EntityTurretShell> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/projectiles/projectiles.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/projectiles/grenade.png");

    public TurretShellRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.2F;
    }

    @Override
    public void render(EntityTurretShell entity, float entityYaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int packedLight) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;
        Vec3 motion = entity.getDeltaMovement();
        float yaw = (float) Math.toDegrees(Math.atan2(motion.x, motion.z));
        float pitch = (float) Math.toDegrees(Math.atan2(motion.y,
            Math.sqrt(motion.x * motion.x + motion.z * motion.z)));

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(pitch - 90.0F));
        pose.scale(2.5F, 5.0F, 2.5F);
        model.renderShaded("Grenade", pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
            net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
            1.0F, 1.0F, 1.0F);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityTurretShell entity) {
        return TEXTURE;
    }
}
