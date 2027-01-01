package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.block.FloodlightBlock;
import org.ffp.hbm1201nuclear.common.blockentity.FloodlightBlockEntity;

/** Draws the old floodlight beam along its facing while the block is lit. */
public class FloodlightRenderer implements BlockEntityRenderer<FloodlightBlockEntity> {

    public FloodlightRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FloodlightBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof FloodlightBlock)) return;
        if (!state.getValue(FloodlightBlock.LIT)) return;
        Direction facing = state.getValue(FloodlightBlock.FACING);
        BeamRender.draw(pose, buffers, facing, 24.0D, 0.05D, 1.0F, 0.95F, 0.7F, 0.35F);
    }
}
