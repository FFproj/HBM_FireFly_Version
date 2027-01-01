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
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaBeamlineBlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaBlock;
import org.ffp.hbm1201machine.common.reactor.albion.PaDetectorBlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaDipoleBlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaQuadrupoleBlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaRfcBlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaSourceBlockEntity;

/**
 * Old {@code RenderPASource/RFC/Quadrupole/Dipole/Detector/Beamline}. Each component's full-size
 * OBJ is drawn at its single controller block, rotated by FACING and shifted down so the model is
 * centred on the block like the old dummyable core.
 */
public final class PaRenderer implements BlockEntityRenderer<BlockEntity> {

    private static final ResourceLocation MODEL_SOURCE = new ResourceLocation(
        "hbm1201machine", "models/particleaccelerator/source.obj");
    private static final ResourceLocation MODEL_BEAMLINE = new ResourceLocation(
        "hbm1201machine", "models/particleaccelerator/beamline.obj");
    private static final ResourceLocation MODEL_RFC = new ResourceLocation(
        "hbm1201machine", "models/particleaccelerator/rfc.obj");
    private static final ResourceLocation MODEL_QUAD = new ResourceLocation(
        "hbm1201machine", "models/particleaccelerator/quadrupole.obj");
    private static final ResourceLocation MODEL_DIPOLE = new ResourceLocation(
        "hbm1201machine", "models/particleaccelerator/dipole.obj");
    private static final ResourceLocation MODEL_DETECTOR = new ResourceLocation(
        "hbm1201machine", "models/particleaccelerator/detector.obj");

    private static final ResourceLocation TEX_SOURCE = new ResourceLocation(
        "hbm1201machine", "textures/models/particleaccelerator/source.png");
    private static final ResourceLocation TEX_BEAMLINE = new ResourceLocation(
        "hbm1201machine", "textures/models/particleaccelerator/beamline.png");
    private static final ResourceLocation TEX_RFC = new ResourceLocation(
        "hbm1201machine", "textures/models/particleaccelerator/rfc.png");
    private static final ResourceLocation TEX_QUAD = new ResourceLocation(
        "hbm1201machine", "textures/models/particleaccelerator/quadrupole.png");
    private static final ResourceLocation TEX_DIPOLE = new ResourceLocation(
        "hbm1201machine", "textures/models/particleaccelerator/dipole.png");
    private static final ResourceLocation TEX_DETECTOR = new ResourceLocation(
        "hbm1201machine", "textures/models/particleaccelerator/detector.png");

    public PaRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        ResourceLocation model;
        ResourceLocation texture;
        float yOffset;
        if (be instanceof PaSourceBlockEntity) {
            model = MODEL_SOURCE;
            texture = TEX_SOURCE;
            yOffset = 0.0F;
        } else if (be instanceof PaBeamlineBlockEntity) {
            model = MODEL_BEAMLINE;
            texture = TEX_BEAMLINE;
            yOffset = 0.0F;
        } else if (be instanceof PaRfcBlockEntity) {
            model = MODEL_RFC;
            texture = TEX_RFC;
            yOffset = 0.0F;
        } else if (be instanceof PaQuadrupoleBlockEntity) {
            model = MODEL_QUAD;
            texture = TEX_QUAD;
            yOffset = 0.0F;
        } else if (be instanceof PaDipoleBlockEntity) {
            model = MODEL_DIPOLE;
            texture = TEX_DIPOLE;
            yOffset = 0.0F;
        } else if (be instanceof PaDetectorBlockEntity) {
            model = MODEL_DETECTOR;
            texture = TEX_DETECTOR;
            yOffset = 0.0F;
        } else {
            return;
        }

        PanelObj obj = PanelObj.get(model);
        if (obj.isEmpty()) return;

        int light = be.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
        RenderType type = RenderType.entityCutoutNoCull(texture);
        Direction facing = PaBlock.facing(be.getBlockState());

        pose.pushPose();
        pose.translate(0.5D, yOffset, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(yaw(facing)));

        if (be instanceof PaBeamlineBlockEntity beamline) {
            renderBeamline(obj, beamline, partialTick, pose, buffers, light, type, packedOverlay);
        } else {
            obj.renderAllShaded(pose, buffers.getBuffer(type), light, packedOverlay);
        }
        pose.popPose();
    }

    private void renderBeamline(PanelObj obj, PaBeamlineBlockEntity beamline, float partialTick,
                                PoseStack pose, MultiBufferSource buffers, int light,
                                RenderType type, int overlay) {
        if (!beamline.window) {
            obj.render("Beamline", pose, buffers.getBuffer(type), light, overlay, 1.0F, 1.0F, 1.0F);
            return;
        }
        obj.render("BeamlineWindow", pose, buffers.getBuffer(type), light, overlay,
            1.0F, 1.0F, 1.0F);
        float flash = beamline.prevLight + (beamline.light - beamline.prevLight) * partialTick;
        float tint = Math.min(1.0F, flash);
        obj.render("BeamlineGlass", pose, buffers.getBuffer(type), 0xF000F0, overlay,
            0.9F * tint, 0.9F * tint, 1.0F * tint);
    }

    private static float yaw(Direction facing) {
        // The OBJ's beam axis is +Z. FACING is the travel direction, so rotate +Z onto it:
        // SOUTH 0, WEST 270, NORTH 180, EAST 90.
        if (facing == Direction.NORTH) return 180.0F;
        if (facing == Direction.WEST) return 270.0F;
        if (facing == Direction.EAST) return 90.0F;
        return 0.0F;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
