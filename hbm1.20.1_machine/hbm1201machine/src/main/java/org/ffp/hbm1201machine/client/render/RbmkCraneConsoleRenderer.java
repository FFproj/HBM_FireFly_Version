package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlockEntity;

/** Draws the crane console's 3D control panel (separate block-entity type from RBMK columns). */
public final class RbmkCraneConsoleRenderer
    implements BlockEntityRenderer<RbmkCraneConsoleBlockEntity> {

    public RbmkCraneConsoleRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(RbmkCraneConsoleBlockEntity blockEntity, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int packedLight,
                       int packedOverlay) {
        RbmkColumnRenderer.renderPanel(blockEntity, pose, buffers, packedLight, packedOverlay);
    }
}
