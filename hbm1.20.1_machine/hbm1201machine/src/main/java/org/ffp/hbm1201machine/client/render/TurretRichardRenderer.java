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
import org.ffp.hbm1201machine.common.blockentity.TurretRichardBlockEntity;

/**
 * Old {@code RenderTurretRichard}: Chekhov base/carriage, the Richard launcher and one
 * {@code MissileLoaded} copy per rocket in the magazine (17 slots, laid out in four rows).
 */
public class TurretRichardRenderer implements BlockEntityRenderer<TurretRichardBlockEntity> {

    private static final ResourceLocation FRAME = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_chekhov.obj");
    private static final ResourceLocation LAUNCHER = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_richard.obj");
    private static final ResourceLocation BASE = tex("base");
    private static final ResourceLocation CARRIAGE = tex("carriage");
    private static final ResourceLocation RICHARD = tex("richard");
    private static final float PIVOT_Y = 1.5F;

    public TurretRichardRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/turrets/" + name + ".png");
    }

    @Override
    public void render(TurretRichardBlockEntity turret, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj frame = PanelObj.get(FRAME);
        PanelObj launcher = PanelObj.get(LAUNCHER);
        if (frame.isEmpty() || launcher.isEmpty()) return;

        int light = turret.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(turret.getLevel(), turret.getBlockPos().above());
        float yaw = Mth.rotLerp(partialTick, turret.prevYaw, turret.yaw);
        float pitch = Mth.lerp(partialTick, turret.prevPitch, turret.pitch);

        pose.pushPose();
        pose.translate(1.0D, 0.0D, 1.0D);
        renderGroup(frame, "Base", BASE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        renderGroup(frame, "Carriage", CARRIAGE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, PIVOT_Y, 0.0D);
        pose.mulPose(Axis.ZP.rotationDegrees(pitch));
        pose.translate(0.0D, -PIVOT_Y, 0.0D);
        renderGroup(launcher, "Launcher", RICHARD, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, 0.375D, 0.1875D);
        int loaded = Math.min(TurretRichardBlockEntity.MAGAZINE, turret.loaded);
        for (int i = 0; i < loaded; i++) {
            renderGroup(launcher, "MissileLoaded", RICHARD, pose, buffers, light, packedOverlay);
            if (i == 2 || i == 6 || i == 9 || i == 13) {
                pose.translate(0.0D, -0.1875D, 0.46875D);
            } else {
                pose.translate(0.0D, 0.0D, -0.1875D);
            }
        }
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
