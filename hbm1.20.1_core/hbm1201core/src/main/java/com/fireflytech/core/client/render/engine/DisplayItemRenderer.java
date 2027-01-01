package com.fireflytech.core.client.render.engine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import com.fireflytech.core.api.render.DisplayItemSpec;
import com.fireflytech.core.api.render.MachineRenderDescriptor;
import com.fireflytech.core.client.render.api.AnimationContext;

/**
 * Renders the descriptor's {@code display_item} (press table input, future assembly fixtures).
 * The stack comes from the semantic render state packet; the pose comes from the descriptor.
 */
public final class DisplayItemRenderer {

    private DisplayItemRenderer() {}

    public static void render(AnimationContext context) {
        MachineRenderDescriptor descriptor = context.descriptor();
        if (descriptor == null) return;
        DisplayItemSpec spec = descriptor.displayItem();
        if (spec == null) return;
        ItemStack stack = context.state().item("display");
        if (stack.isEmpty()) return;

        PoseStack pose = context.pose();
        pose.pushPose();
        try {
            // The blockstate rotation is baked into the block/group quads; a display item is drawn
            // by the item renderer in model space, so rotate it into the same world-space frame.
            // This mirrors ControllerUtil.pivot(): -yRotation about the block centre.
            float yRotation = context.yRotation();
            if (yRotation != 0.0F) {
                pose.translate(0.5D, 0.0D, 0.5D);
                pose.mulPose(Axis.YP.rotationDegrees(-yRotation));
                pose.translate(-0.5D, 0.0D, -0.5D);
            }
            pose.translate(spec.x(), spec.y(), spec.z());
            pose.mulPose(Axis.YP.rotationDegrees(spec.rotationY()));
            pose.mulPose(Axis.XP.rotationDegrees(spec.rotationX()));
            pose.mulPose(Axis.ZP.rotationDegrees(spec.rotationZ()));
            pose.scale(spec.scale(), spec.scale(), spec.scale());
            Minecraft.getInstance().getItemRenderer().renderStatic(stack,
                ItemDisplayContext.FIXED, context.packedLight(), context.overlay(), pose,
                context.buffers(), context.level(), stack.getItem().hashCode());
        } finally {
            pose.popPose();
        }
    }
}
