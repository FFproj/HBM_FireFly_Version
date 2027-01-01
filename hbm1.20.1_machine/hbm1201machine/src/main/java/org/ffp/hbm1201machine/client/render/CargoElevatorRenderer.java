package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraft.world.level.block.Blocks;
import org.ffp.hbm1201nuclear.common.blockentity.CargoElevatorBlockEntity;

/** Draws the moving iron platform at the elevator's extension height. */
public class CargoElevatorRenderer implements BlockEntityRenderer<CargoElevatorBlockEntity> {

    public CargoElevatorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CargoElevatorBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        pose.pushPose();
        pose.translate(0.0D, 1.0D + be.extension(), 0.0D);
        pose.scale(1.0F, 0.0625F, 1.0F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
            Blocks.IRON_BLOCK.defaultBlockState(), pose, buffers,
            packedLight, packedOverlay, ModelData.EMPTY, RenderType.solid());
        pose.popPose();
    }
}
