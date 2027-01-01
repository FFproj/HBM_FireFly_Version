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
import org.ffp.hbm1201machine.common.blockentity.TurretArtyBlockEntity;

/**
 * Old {@code RenderTurretArty}: the 4x4 emplacement base, yawing carriage, pitching cannon and the
 * long barrel. Drawn at the centre of the 4x4 footprint (two blocks east/south of the core).
 */
public class TurretArtyRenderer implements BlockEntityRenderer<TurretArtyBlockEntity> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_arty.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/turrets/arty.png");
    private static final float PIVOT_Y = 3.0F;

    public TurretArtyRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TurretArtyBlockEntity turret, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;

        int light = turret.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(turret.getLevel(), turret.getBlockPos().above());
        float yaw = Mth.rotLerp(partialTick, turret.prevYaw, turret.yaw);
        float pitch = Mth.lerp(partialTick, turret.prevPitch, turret.pitch);

        pose.pushPose();
        pose.translate(2.0D, 0.0D, 2.0D);
        renderGroup(model, "Base", pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 180.0F));
        renderGroup(model, "Carriage", pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, PIVOT_Y, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.translate(0.0D, -PIVOT_Y, 0.0D);
        renderGroup(model, "Cannon", pose, buffers, light, packedOverlay);
        renderGroup(model, "Barrel", pose, buffers, light, packedOverlay);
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
