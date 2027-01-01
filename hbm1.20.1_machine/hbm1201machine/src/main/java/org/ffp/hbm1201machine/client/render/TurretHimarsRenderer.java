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
import org.ffp.hbm1201machine.common.blockentity.TurretHimarsBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;

/**
 * Old {@code RenderTurretHIMARS}: the Arty base, the HIMARS carriage and launcher, the reload
 * crane sliding back along -Z and the pod tube whose caps disappear as rockets are spent.
 */
public class TurretHimarsRenderer implements BlockEntityRenderer<TurretHimarsBlockEntity> {

    private static final ResourceLocation ARTY_MODEL = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_arty.obj");
    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_himars.obj");
    private static final ResourceLocation ARTY_TEX = tex("arty");
    private static final ResourceLocation HIMARS_TEX = tex("himars");
    private static final ResourceLocation[] POD_TEX = {
        podTex("himars_standard"),
        podTex("himars_single"),
        podTex("himars_standard_he"),
        podTex("himars_standard_wp"),
        podTex("himars_standard_tb"),
        podTex("himars_single_tb"),
        podTex("himars_standard_mini_nuke"),
        podTex("himars_standard_lava")
    };
    private static final float LAUNCHER_Y = 2.25F;
    private static final float LAUNCHER_Z = 2.0F;
    private static final float CRANE_LENGTH = 5.0F;

    public TurretHimarsRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/turrets/" + name + ".png");
    }

    private static ResourceLocation podTex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/projectiles/" + name + ".png");
    }

    @Override
    public void render(TurretHimarsBlockEntity turret, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj base = PanelObj.get(ARTY_MODEL);
        PanelObj model = PanelObj.get(MODEL);
        if (base.isEmpty() || model.isEmpty()) return;

        int light = turret.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(turret.getLevel(), turret.getBlockPos().above());
        float yaw = Mth.rotLerp(partialTick, turret.prevYaw, turret.yaw);
        float pitch = Mth.lerp(partialTick, turret.prevPitch, turret.pitch);
        float crane = Mth.lerp(partialTick, turret.prevCrane, turret.crane);

        pose.pushPose();
        pose.translate(2.0D, 0.0D, 2.0D);
        renderGroup(base, "Base", ARTY_TEX, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 180.0F));
        renderGroup(model, "Carriage", HIMARS_TEX, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, LAUNCHER_Y, LAUNCHER_Z);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.translate(0.0D, -LAUNCHER_Y, -LAUNCHER_Z);
        renderGroup(model, "Launcher", HIMARS_TEX, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, 0.0D, -CRANE_LENGTH * crane);
        renderGroup(model, "Crane", HIMARS_TEX, pose, buffers, light, packedOverlay);
        renderPod(turret, model, pose, buffers, light, packedOverlay);
        pose.popPose();

        pose.popPose();
        pose.popPose();
        pose.popPose();
    }

    private static void renderPod(TurretHimarsBlockEntity turret, PanelObj model, PoseStack pose,
                                  MultiBufferSource buffers, int light, int overlay) {
        if (turret.typeLoaded < 0 || turret.typeLoaded >= POD_TEX.length) return;
        ResourceLocation pod = POD_TEX[turret.typeLoaded];
        boolean single = ModItems.himarsAmount(turret.typeLoaded) == 1;
        if (single) {
            renderGroup(model, "TubeSingle", pod, pose, buffers, light, overlay);
            if (turret.ammo > 0) {
                renderGroup(model, "CapSingle", pod, pose, buffers, light, overlay);
            }
            return;
        }
        renderGroup(model, "TubeStandard", pod, pose, buffers, light, overlay);
        // Old renderer drew caps 6..1 for each remaining rocket.
        for (int i = 0; i < turret.ammo && i < 6; i++) {
            renderGroup(model, "CapStandard" + (6 - i), pod, pose, buffers, light, overlay);
        }
    }

    private static void renderGroup(PanelObj model, String group, ResourceLocation texture,
                                    PoseStack pose, MultiBufferSource buffers, int light,
                                    int overlay) {
        model.renderShaded(group, pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay,
            1.0F, 1.0F, 1.0F);
    }
}
