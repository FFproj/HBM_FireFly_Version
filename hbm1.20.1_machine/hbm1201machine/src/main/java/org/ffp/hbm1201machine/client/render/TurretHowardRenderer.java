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
import org.ffp.hbm1201machine.common.blockentity.TurretHowardBlockEntity;

/**
 * Old {@code RenderTurretHoward}: Chekhov base, Howard carriage/body and the two counter-rotating
 * barrel drums (pivots y=2.5 and y=2.0), pitching around y=2.25.
 */
public class TurretHowardRenderer implements BlockEntityRenderer<TurretHowardBlockEntity> {

    private static final ResourceLocation FRAME = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_chekhov.obj");
    private static final ResourceLocation HOWARD = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_howard.obj");
    private static final ResourceLocation BASE = tex("base");
    private static final ResourceLocation CARRIAGE = tex("carriage_ciws");
    private static final ResourceLocation BODY = tex("howard");
    private static final ResourceLocation BARRELS = tex("howard_barrels");
    private static final float PIVOT_Y = 2.25F;

    public TurretHowardRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/turrets/" + name + ".png");
    }

    @Override
    public void render(TurretHowardBlockEntity turret, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj frame = PanelObj.get(FRAME);
        PanelObj howard = PanelObj.get(HOWARD);
        if (frame.isEmpty() || howard.isEmpty()) return;

        int light = turret.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(turret.getLevel(), turret.getBlockPos().above());
        float yaw = Mth.rotLerp(partialTick, turret.prevYaw, turret.yaw);
        float pitch = Mth.lerp(partialTick, turret.prevPitch, turret.pitch);
        float spin = Mth.lerp(partialTick, turret.prevSpin, turret.spin);

        pose.pushPose();
        pose.translate(1.0D, 0.0D, 1.0D);
        renderGroup(frame, "Base", BASE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        renderGroup(howard, "Carriage", CARRIAGE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, PIVOT_Y, 0.0D);
        pose.mulPose(Axis.ZP.rotationDegrees(pitch));
        pose.translate(0.0D, -PIVOT_Y, 0.0D);
        renderGroup(howard, "Body", BODY, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, 2.5D, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(-spin));
        pose.translate(0.0D, -2.5D, 0.0D);
        renderGroup(howard, "BarrelsTop", BARRELS, pose, buffers, light, packedOverlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0.0D, 2.0D, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(spin));
        pose.translate(0.0D, -2.0D, 0.0D);
        renderGroup(howard, "BarrelsBottom", BARRELS, pose, buffers, light, packedOverlay);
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
