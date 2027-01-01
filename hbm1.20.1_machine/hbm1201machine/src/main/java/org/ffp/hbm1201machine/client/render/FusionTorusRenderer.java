package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusBlock;
import org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusBlockEntity;

/**
 * Old {@code RenderFusionTorus}: the whole torus OBJ at the controller, a rotating magnet and the
 * additive plasma shell while the recipe runs.
 */
public final class FusionTorusRenderer
    implements BlockEntityRenderer<FusionTorusBlockEntity> {

    private static final ResourceLocation TORUS_TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/fusion/torus.png");
    private static final ResourceLocation PLASMA_TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/fusion/plasma.png");
    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/fusion/torus.obj");

    private static PanelObj model;

    public FusionTorusRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static PanelObj model() {
        if (model == null) model = PanelObj.get(MODEL);
        return model;
    }

    @Override
    public void render(FusionTorusBlockEntity torus, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (torus.getBlockState().getValue(FusionTorusBlock.SHELL)) return;
        PanelObj obj = model();
        if (obj.isEmpty()) return;

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);

        float time = torus.getLevel() == null ? 0.0F
            : torus.getLevel().getGameTime() + partialTick;
        float magnetSpeed = torus.ignited() ? 6.0F : 0.5F;
        RenderType shell = RenderType.entityCutoutNoCull(TORUS_TEXTURE);

        // 18,224 vertices a frame, and the torus/magnet geometry never changes: the static mesh
        // keeps it on the GPU and only the magnet pose and the plasma tint are written per frame.
        boolean ignited = torus.ignited();
        boolean mesh = RbmkStaticMeshes.ready(ignited
            ? new String[]{"fusion.torus", "fusion.magnet", "fusion.plasma"}
            : new String[]{"fusion.torus", "fusion.magnet"});
        if (mesh) {
            RbmkStaticMeshes.draw("fusion.torus", pose.last(), shell,
                packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((time * magnetSpeed) % 360.0F));
            RbmkStaticMeshes.draw("fusion.magnet", pose.last(), shell,
                packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
            pose.popPose();
            if (ignited) {
                RbmkStaticMeshes.draw("fusion.plasma", pose.last(),
                    RenderType.entityTranslucentEmissive(PLASMA_TEXTURE),
                    0xF000F0, packedOverlay,
                    torus.red(), torus.green(), torus.blue(), 1.0F);
            }
            pose.popPose();
            return;
        }

        obj.render("Torus", pose,
            buffers.getBuffer(shell),
            packedLight, packedOverlay);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((time * magnetSpeed) % 360.0F));
        obj.render("Magnet", pose,
            buffers.getBuffer(shell),
            packedLight, packedOverlay);
        pose.popPose();

        if (ignited) {
            obj.render("Plasma", pose,
                buffers.getBuffer(RenderType.entityTranslucentEmissive(PLASMA_TEXTURE)),
                0xF000F0, packedOverlay, torus.red(), torus.green(), torus.blue());
        }
        pose.popPose();
    }
}
