package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import org.ffp.hbm1201machine.common.reactor.icf.IcfControllerBlock;
import org.ffp.hbm1201machine.common.reactor.icf.IcfControllerBlockEntity;

/** Old {@code RenderICFController}: a red beam from the controller to the ICF core. */
public class IcfControllerRenderer implements BlockEntityRenderer<IcfControllerBlockEntity> {

    public IcfControllerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(IcfControllerBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        if (be.fired() <= 0L || be.laserLength() <= 0) return;
        Direction facing = IcfControllerBlock.facing(be.getBlockState());
        BeamRender.draw(pose, buffers, facing, be.laserLength(), 0.035D,
            0.85F, 0.08F, 0.08F, 0.75F);
        BeamRender.draw(pose, buffers, facing, be.laserLength(), 0.012D,
            1.0F, 0.75F, 0.75F, 0.9F);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
