package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.block.LaunchPadBlock;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadBlockEntity;

/**
 * Old {@code RenderLaunchPad}: the static 3x3 silo pad plus the loaded missile at y+1.
 * The OBJ has no mtllib, so it is drawn through PanelObj.
 */
public class LaunchPadRenderer implements BlockEntityRenderer<LaunchPadBlockEntity> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/machines/launch_pad_silo.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/launchpad/silo.png");

    public LaunchPadRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(LaunchPadBlockEntity pad, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;
        int light = pad.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(pad.getLevel(), pad.getBlockPos().above());

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        Direction facing = pad.getBlockState().getValue(LaunchPadBlock.FACING);
        pose.mulPose(Axis.YP.rotationDegrees(switch (facing) {
            case NORTH -> 90.0F;
            case SOUTH -> 270.0F;
            case EAST -> 0.0F;
            case WEST -> 180.0F;
            default -> 0.0F;
        }));
        model.renderAllShaded(pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, packedOverlay);
        pose.popPose();

        ItemStack missile = pad.renderMissile();
        if (!missile.isEmpty() && MissilePreviewRenderer.height(missile) > 0.0F) {
            pose.pushPose();
            pose.translate(0.5D, 1.0D, 0.5D);
            MissilePreviewRenderer.render(missile, pose, buffers, light, packedOverlay);
            pose.popPose();
        }
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    public static void validate() {
        try {
            if (PanelObj.get(MODEL).isEmpty()) {
                org.slf4j.LoggerFactory.getLogger("hbm1201machine/launchpad")
                    .warn("[launch-pad] missing OBJ {}", MODEL);
            }
            if (net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(TEXTURE).isEmpty()) {
                org.slf4j.LoggerFactory.getLogger("hbm1201machine/launchpad")
                    .warn("[launch-pad] missing texture {}", TEXTURE);
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("hbm1201machine/launchpad")
                .warn("[launch-pad] validation failed: {}", e.toString());
        }
    }
}
