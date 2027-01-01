package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.fireflytech.core.api.render.MachineRenderState;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;

/**
 * Autosaw arm, ported from {@code RenderAutosaw.renderCommon}:
 * Base -> (yaw) Main/Engine -> ArmUpper -> ArmLower -> ArmTip -> Sawblade, with the old pivot
 * chain reproduced as nested poses. Yaw/pitch come from the synced render state; the blade spin
 * is client-integrated (15 deg/tick while on).
 */
public final class AutosawArmController implements AnimationController {

    private double lastTime = -1.0D;
    private float spin;

    @Override
    public void render(AnimationContext context) {
        MachineRenderState state = context.state();
        int yaw = state.aux(0);
        int pitch = state.aux(1);
        boolean on = state.aux(2) == 1;

        double time = context.time();
        if (lastTime < 0.0D) lastTime = time;
        float delta = (float) Math.max(0.0D, Math.min(5.0D, time - lastTime));
        lastTime = time;
        if (on) spin = (spin + delta * 15.0F) % 360.0F;

        float engine = on ? (float) Math.sin((time % (Math.PI * 2)) * 2.0D) : 0.0F;
        float angle = 80.0F - pitch;

        // Base is a static group rendered by the block model; everything else is drawn here.
        PoseStack pose = context.pose();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        context.renderGroup("Main");

        pose.pushPose();
        pose.translate(0.0F, engine * 0.01F, 0.0F);
        context.renderGroup("Engine");
        pose.popPose();

        pose.pushPose();
        pose.translate(0.0F, 1.75F, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(angle));
        pose.translate(0.0F, -1.75F, 0.0F);
        context.renderGroup("ArmUpper");

        pose.pushPose();
        pose.translate(0.0F, 1.75F, -4.0F);
        pose.mulPose(Axis.XP.rotationDegrees(-2.0F * angle));
        pose.translate(0.0F, -1.75F, 4.0F);
        context.renderGroup("ArmLower");

        pose.pushPose();
        pose.translate(0.0F, 1.75F, -8.0F);
        pose.mulPose(Axis.XP.rotationDegrees(angle));
        pose.translate(0.0F, -1.75F, 8.0F);
        context.renderGroup("ArmTip");

        pose.pushPose();
        pose.translate(0.0F, 1.75F, -10.0F);
        pose.mulPose(Axis.YP.rotationDegrees(-spin));
        pose.translate(0.0F, -1.75F, 10.0F);
        context.renderGroup("Sawblade");
        pose.popPose();

        pose.popPose();
        pose.popPose();
        pose.popPose();
        pose.popPose();
    }
}
