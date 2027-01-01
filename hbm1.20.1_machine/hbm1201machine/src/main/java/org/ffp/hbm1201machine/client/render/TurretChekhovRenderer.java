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
import org.ffp.hbm1201machine.common.blockentity.TurretChekhovBlockEntity;

/**
 * Old {@code RenderTurretChekhov}: base static, carriage yaws, body pitches around y=1.5 and the
 * barrels spin around the same pivot. Transforms transcribed from {@code RenderTurretBase.mount}.
 */
public class TurretChekhovRenderer implements BlockEntityRenderer<TurretChekhovBlockEntity> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_chekhov.obj");
    private static final ResourceLocation BASE = tex("base");
    private static final ResourceLocation CARRIAGE = tex("carriage");
    private static final ResourceLocation BODY = tex("chekhov");
    private static final ResourceLocation BARRELS = tex("chekhov_barrels");
    private static final float PIVOT_Y = 1.5F;

    public TurretChekhovRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/turrets/" + name + ".png");
    }

    @Override
    public void render(TurretChekhovBlockEntity turret, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;

        int light = turret.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(turret.getLevel(), turret.getBlockPos().above());
        float yaw = Mth.rotLerp(partialTick, turret.prevYaw, turret.yaw);
        float pitch = Mth.lerp(partialTick, turret.prevPitch, turret.pitch);
        float spin = Mth.lerp(partialTick, turret.prevSpin, turret.spin);

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        renderGroup(model, "Base", BASE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        renderGroup(model, "Carriage", CARRIAGE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, PIVOT_Y, 0.0D);
        pose.mulPose(Axis.ZP.rotationDegrees(pitch));
        pose.translate(0.0D, -PIVOT_Y, 0.0D);
        renderGroup(model, "Body", BODY, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, PIVOT_Y, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(-spin));
        pose.translate(0.0D, -PIVOT_Y, 0.0D);
        renderGroup(model, "Barrels", BARRELS, pose, buffers, light, packedOverlay);
        pose.popPose();

        pose.popPose();
        pose.popPose();
        pose.popPose();
    }

    private static void renderGroup(PanelObj model, String group, ResourceLocation texture,
                                    PoseStack pose, MultiBufferSource buffers, int light,
                                    int overlay) {
        model.renderShaded(group, pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay,
            1.0F, 1.0F, 1.0F);
    }
}
