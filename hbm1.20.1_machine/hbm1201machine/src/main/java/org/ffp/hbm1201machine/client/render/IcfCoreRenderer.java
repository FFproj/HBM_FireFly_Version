package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.ffp.hbm1201machine.common.reactor.icf.IcfBlockEntity;

/** Old ICF core heat glow; intensity ramps with the stored TU. */
public class IcfCoreRenderer implements BlockEntityRenderer<IcfBlockEntity> {

    public IcfCoreRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(IcfBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        double heat = be.heat();
        if (heat <= 0.0D) return;
        double ratio = Math.min(1.0D, heat / 100_000_000.0D);
        double size = 0.40D + ratio * 0.18D;
        double time = be.getLevel() == null ? 0.0D
            : be.getLevel().getGameTime() + partialTick;
        double pulse = 1.0D + 0.05D * Math.sin(time * 0.2D);
        float alpha = (float) (0.20D + ratio * 0.25D);
        GlowRender.glow(pose, buffers, 0.5D, 0.5D, 0.5D, size * pulse,
            1.0F, 0.55F, 0.10F, alpha);
        GlowRender.glow(pose, buffers, 0.5D, 0.5D, 0.5D, size * pulse * 0.5D,
            1.0F, 0.9F, 0.6F, alpha * 0.8F);

        // Two tilted plasma rings spinning in opposite directions.
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) (time * 2.0D)));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(75.0F));
        RingRender.ring(pose, buffers, 0.56D, 0.035D,
            1.0F, 0.45F, 0.08F, alpha * 0.9F);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) (-time * 1.5D)));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-70.0F));
        RingRender.ring(pose, buffers, 0.50D, 0.03D,
            1.0F, 0.75F, 0.25F, alpha * 0.8F);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
