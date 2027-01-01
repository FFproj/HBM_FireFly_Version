package com.fireflytech.core.client.render.api;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.fireflytech.core.api.render.MachineRenderState;

/**
 * Template parent for machine BER renderers. The public {@link #render} method is final: distance
 * culling, anchor handling, state lookup and pose stack balance are performed once here, and the
 * addon only implements {@link #renderAnimated}. An addon extends this class only when the whole
 * renderer pipeline differs (e.g. batched RBMK); ordinary animations use AnimationControllers.
 */
public abstract class AbstractMachineRenderer<T extends BlockEntity> {

    public final void render(T be, float partialTick, PoseStack pose,
                             MultiBufferSource buffers, int packedLight, int overlay) {
        if (!shouldRender(be)) return;
        MachineRenderState state = be instanceof MachineRenderState s ? s : EMPTY_STATE;
        AnimationContext context = new AnimationContext(be, be.getLevel(), be.getBlockPos(), state,
            null, pose, buffers, packedLight, overlay, partialTick, null);
        pose.pushPose();
        try {
            renderAnimated(context);
        } finally {
            pose.popPose();
        }
    }

    protected abstract void renderAnimated(AnimationContext context);

    protected boolean shouldRender(T be) {
        return true;
    }

    private static final MachineRenderState EMPTY_STATE = new MachineRenderState() {
        @Override public boolean working() { return false; }
        @Override public int progress() { return 0; }
        @Override public int duration() { return 0; }
        @Override public int speed() { return 0; }
        @Override public float lid() { return 0.0F; }
    };
}
