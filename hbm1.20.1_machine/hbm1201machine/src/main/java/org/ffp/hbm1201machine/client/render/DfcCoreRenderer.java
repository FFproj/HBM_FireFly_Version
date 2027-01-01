package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlockEntity;

/** Old DFC core colour: a pulsing glow tinted by the two catalysts. */
public class DfcCoreRenderer implements BlockEntityRenderer<DfcCoreBlockEntity> {

    public DfcCoreRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(DfcCoreBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        int color = be.color();
        if (color == 0) return;
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        double time = be.getLevel() == null ? 0.0D
            : be.getLevel().getGameTime() + partialTick;
        double size = 0.48D + 0.06D * Math.sin(time * 0.15D);
        GlowRender.glow(pose, buffers, 0.5D, 0.5D, 0.5D, size, r, g, b, 0.35F);
        GlowRender.glow(pose, buffers, 0.5D, 0.5D, 0.5D, size * 0.55D,
            1.0F, 1.0F, 1.0F, 0.25F);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
