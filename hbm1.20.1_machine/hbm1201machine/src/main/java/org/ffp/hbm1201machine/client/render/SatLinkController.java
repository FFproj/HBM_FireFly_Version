package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.behavior.SatLinkBehavior;

/**
 * Old {@code RenderSatLink}: the base is static (descriptor static group), the rotor yaws and the
 * dish pitches around the pivot {@code (0, 7.375, 0)}.
 *
 * <pre>
 * glRotated(rot, 0, 1, 0);            render("Rotor");
 * glTranslated(0, 7.375, 0);
 * glRotated(lift, 0, 0, 1);
 * glTranslated(0, -7.375, 0);         render("Dish");
 * </pre>
 *
 * <p>The exported {@code satlink.obj} is centred on the master block corner (x/z 0), i.e. the
 * centre of the old 2x2 footprint, so no model translation is needed; only the blockstate facing
 * rotation has to be applied, exactly like the other custom controllers.
 *
 * <p>One instance per group ({@code Rotor}, {@code Dish}), because the descriptor engine binds a
 * controller to a single animated group.
 */
public final class SatLinkController implements AnimationController {

    private static final float PIVOT_Y = 7.375F;

    private final String group;

    public SatLinkController(String group) {
        this.group = group;
    }

    @Override
    public void render(AnimationContext context) {
        if (!(context.blockEntity() instanceof MachineBlockEntity be)
            || !(be.behavior() instanceof SatLinkBehavior link)) {
            return;
        }
        float partial = context.partialTick();
        float rot = link.prevRot + (link.rot - link.prevRot) * partial;
        float lift = link.prevLift + (link.lift - link.prevLift) * partial;

        PoseStack pose = context.pose();
        pose.pushPose();
        // Blockstate rotation about the block centre (vanilla model y = negative pose rotation).
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-context.yRotation()));
        pose.translate(-0.5F, 0.0F, -0.5F);
        // Old glRotated(rot, 0, 1, 0): the model's vertical axis runs through (0, y, 0).
        pose.mulPose(Axis.YP.rotationDegrees(rot));
        if (!"Dish".equals(group)) {
            try {
                context.renderGroup(group);
            } finally {
                pose.popPose();
            }
            return;
        }
        pose.translate(0.0F, PIVOT_Y, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(lift));
        pose.translate(0.0F, -PIVOT_Y, 0.0F);
        try {
            context.renderGroup(group);
        } finally {
            pose.popPose();
        }
    }
}
