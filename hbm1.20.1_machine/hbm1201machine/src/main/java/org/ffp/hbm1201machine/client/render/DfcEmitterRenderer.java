package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcEmitterBlock;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcEmitterBlockEntity;

/** Old {@code RenderCoreComponent} emitter beam: two warm strands to the first target. */
public class DfcEmitterRenderer implements BlockEntityRenderer<DfcEmitterBlockEntity> {

    public DfcEmitterRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(DfcEmitterBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        if (be.beam() <= 0) return;
        Direction facing = DfcEmitterBlock.facing(be.getBlockState());
        BeamRender.draw(pose, buffers, facing, be.beam(), 0.045D,
            1.0F, 0.55F, 0.05F, 0.8F);
        BeamRender.draw(pose, buffers, facing, be.beam(), 0.02D,
            1.0F, 0.85F, 0.35F, 0.9F);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
