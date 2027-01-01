package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlockEntity;

/** Injector (cool blue) and stabilizer (gold) beams to the DFC core. */
public class DfcPartBeamRenderer implements BlockEntityRenderer<DfcPartBlockEntity> {

    public DfcPartBeamRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(DfcPartBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        if (be.kind() == DfcPartBlock.Kind.RECEIVER) {
            if (be.power() > 0L) {
                GlowRender.glow(pose, buffers, 0.5D, 0.5D, 0.5D, 0.35D,
                    0.3F, 0.8F, 1.0F, 0.3F);
            }
            return;
        }
        if (be.beam() <= 0) return;
        Direction facing = DfcPartBlock.facing(be.getBlockState());
        if (be.kind() == DfcPartBlock.Kind.INJECTOR) {
            BeamRender.draw(pose, buffers, facing, be.beam(), 0.03D,
                0.25F, 0.75F, 1.0F, 0.75F);
        } else if (be.kind() == DfcPartBlock.Kind.STABILIZER) {
            BeamRender.draw(pose, buffers, facing, be.beam(), 0.035D,
                1.0F, 0.65F, 0.05F, 0.75F);
        }
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
