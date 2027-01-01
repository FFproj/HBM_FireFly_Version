package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.ffp.hbm1201machine.common.blockentity.TurretSentryBlockEntity;

/**
 * Old {@code RenderTurretSentry}: static Base, yawing Pivot, pitching Body+Drum at y=1.25 and the
 * two barrels sliding back along the local Z axis as they fire. Transforms transcribed from
 * {@code RenderTurretSentry#renderTileEntityAt}.
 */
public class TurretSentryRenderer implements BlockEntityRenderer<TurretSentryBlockEntity> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_sentry.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/turrets/sentry.png");
    private static final float PIVOT_Y = 1.25F;

    public TurretSentryRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TurretSentryBlockEntity turret, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;

        int light = turret.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(turret.getLevel(), turret.getBlockPos().above());
        float yaw = Mth.rotLerp(partialTick, turret.prevYaw, turret.yaw);
        float pitch = Mth.lerp(partialTick, turret.prevPitch, turret.pitch);
        float left = (float) Mth.lerp(partialTick, turret.lastBarrelLeftPos, turret.barrelLeftPos);
        float right = (float) Mth.lerp(partialTick, turret.lastBarrelRightPos,
            turret.barrelRightPos);

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        renderGroup(model, "Base", pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        renderGroup(model, "Pivot", pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, PIVOT_Y, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.translate(0.0D, -PIVOT_Y, 0.0D);
        renderGroup(model, "Body", pose, buffers, light, packedOverlay);
        renderGroup(model, "Drum", pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, 0.0D, left * -0.5D);
        renderGroup(model, "BarrelL", pose, buffers, light, packedOverlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0.0D, 0.0D, right * -0.5D);
        renderGroup(model, "BarrelR", pose, buffers, light, packedOverlay);
        pose.popPose();

        pose.popPose();
        pose.popPose();
        pose.popPose();
    }

    private static void renderGroup(PanelObj model, String group, PoseStack pose,
                                    MultiBufferSource buffers, int light, int overlay) {
        model.renderShaded(group, pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay,
            1.0F, 1.0F, 1.0F);
    }
}
