package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.block.LaunchPadRustedBlock;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity;
import org.ffp.hbm1201machine.common.missile.MissileItems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Old {@code RenderLaunchPadRusted}: the small silo OBJ with the weathered texture and the
 * damaged doomsday missile standing at y+1 while the pad is loaded.
 */
public class LaunchPadRustedRenderer
    implements BlockEntityRenderer<LaunchPadRustedBlockEntity> {

    private static final Logger LOGGER = LoggerFactory.getLogger("hbm1201machine/launchpad_rusted");

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/machines/launch_pad_silo.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/launchpad/silo_rusted.png");

    public LaunchPadRustedRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(LaunchPadRustedBlockEntity pad, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;
        int light = pad.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(pad.getLevel(), pad.getBlockPos().above());

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        Direction facing = pad.getBlockState().getValue(LaunchPadRustedBlock.FACING);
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

        if (pad.clientMissileLoaded()) {
            ItemStack missile = new ItemStack(MissileItems.MISSILE_DOOMSDAY_RUSTED.get());
            if (MissilePreviewRenderer.height(missile) > 0.0F) {
                pose.pushPose();
                pose.translate(0.5D, 1.0D, 0.5D);
                MissilePreviewRenderer.render(missile, pose, buffers, light, packedOverlay);
                pose.popPose();
            }
        }
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    public static void validate() {
        try {
            if (PanelObj.get(MODEL).isEmpty()) {
                LOGGER.warn("[launch-pad-rusted] missing OBJ {}", MODEL);
            }
            if (Minecraft.getInstance().getResourceManager().getResource(TEXTURE).isEmpty()) {
                LOGGER.warn("[launch-pad-rusted] missing texture {}", TEXTURE);
            }
        } catch (Exception e) {
            LOGGER.warn("[launch-pad-rusted] validation failed: {}", e.toString());
        }
    }
}
