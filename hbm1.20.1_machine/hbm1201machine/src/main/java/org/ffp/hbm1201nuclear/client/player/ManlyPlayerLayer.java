package org.ffp.hbm1201nuclear.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.client.render.PanelObj;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code ModelMan} drawn by {@code ModEventHandlerRenderer.onRenderHeldItem}: while the
 * {@code hbm1201nuclear:death} effect is active the player is rendered with the "manly" OBJ
 * instead of the vanilla skin. The vanilla model parts are hidden in {@code HiddenPartEvents}.
 *
 * <p>Each group is transformed like the old {@code ModelRendererObj}:
 * {@code T(+pivot) · Rz · Ry · Rx · T(-pivot) · S(1/16)}, with the pivots and animations copied
 * from the vanilla biped parts ({@code copyRotationFrom}).</p>
 */
public class ManlyPlayerLayer extends RenderLayer<AbstractClientPlayer,
    PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201nuclear", "models/armor/player_fem.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201nuclear", "textures/entity/player_fem.png");
    private static final float PIXEL = 1.0F / 16.0F;

    public ManlyPlayerLayer(RenderLayerParent<AbstractClientPlayer,
        PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !player.hasEffect(ModEffects.DEATH.get())) return;
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;

        PlayerModel<AbstractClientPlayer> biped = getParentModel();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        renderPart(pose, consumer, model, "Head", biped.head, 0.0F, 0.0F, 0.0F, light);
        renderPart(pose, consumer, model, "Body", biped.body, 0.0F, 0.0F, 0.0F, light);
        renderPart(pose, consumer, model, "LeftArm", biped.leftArm, 5.0F, 2.0F, 0.0F, light);
        renderPart(pose, consumer, model, "RightArm", biped.rightArm, -5.0F, 2.0F, 0.0F, light);
        renderPart(pose, consumer, model, "LeftLeg", biped.leftLeg, 1.9F, 12.0F, 0.0F, light);
        renderPart(pose, consumer, model, "RightLeg", biped.rightLeg, -1.9F, 12.0F, 0.0F, light);
    }

    private static void renderPart(PoseStack pose, VertexConsumer consumer, PanelObj model,
                                   String group, ModelPart part, float px, float py, float pz,
                                   int light) {
        pose.pushPose();
        pose.translate(px * PIXEL, py * PIXEL, pz * PIXEL);
        if (part.zRot != 0.0F) pose.mulPose(Axis.ZP.rotation(part.zRot));
        if (part.yRot != 0.0F) pose.mulPose(Axis.YP.rotation(part.yRot));
        if (part.xRot != 0.0F) pose.mulPose(Axis.XP.rotation(part.xRot));
        pose.translate(-px * PIXEL, -py * PIXEL, -pz * PIXEL);
        pose.scale(PIXEL, PIXEL, PIXEL);
        model.render(group, pose, consumer, light, OverlayTexture.NO_OVERLAY,
            1.0F, 1.0F, 1.0F);
        pose.popPose();
    }
}
