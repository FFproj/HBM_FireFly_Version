package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.ffp.hbm1201machine.common.blockentity.PaintHolder;

/**
 * Draws a paintable duct/cable's chosen full block as a slightly enlarged cube over the base model.
 * The base model is a full cube, so the 1.002 scale avoids z-fighting and hides the steel shell.
 */
public final class PaintRenderer<T extends BlockEntity & PaintHolder>
        implements BlockEntityRenderer<T> {

    @Override
    public void render(T be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState paint = be.paint();
        if (paint == null || paint.isAir()) return;
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        poseStack.scale(1.002F, 1.002F, 1.002F);
        poseStack.translate(-0.5D, -0.5D, -0.5D);
        dispatcher.renderSingleBlock(paint, poseStack, buffers, packedLight, packedOverlay,
            ModelData.EMPTY, ItemBlockRenderTypes.getChunkRenderType(paint));
        poseStack.popPose();
    }
}
