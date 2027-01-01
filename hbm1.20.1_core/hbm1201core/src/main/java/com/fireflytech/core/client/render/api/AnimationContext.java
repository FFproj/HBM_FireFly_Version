package com.fireflytech.core.client.render.api;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.fireflytech.core.api.render.MachineRenderDescriptor;
import com.fireflytech.core.api.render.MachineRenderState;
import org.jetbrains.annotations.Nullable;

/**
 * Per-render context handed to controllers. The engine owns the group renderer (model/group lookup);
 * controllers only apply transforms and call {@link #renderGroup(String)}.
 */
public final class AnimationContext {

    private final BlockEntity blockEntity;
    @Nullable private final Level level;
    private final BlockPos pos;
    private final MachineRenderState state;
    @Nullable private final MachineRenderDescriptor descriptor;
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int packedLight;
    private final int overlay;
    private final float partialTick;
    @Nullable private final GroupRenderer groupRenderer;
    private final float yRotation;

    public AnimationContext(BlockEntity blockEntity, @Nullable Level level, BlockPos pos,
                            MachineRenderState state,
                            @Nullable MachineRenderDescriptor descriptor,
                            PoseStack pose, MultiBufferSource buffers,
                            int packedLight, int overlay, float partialTick,
                            @Nullable GroupRenderer groupRenderer) {
        this(blockEntity, level, pos, state, descriptor, pose, buffers, packedLight, overlay,
            partialTick, groupRenderer, 0.0F);
    }

    public AnimationContext(BlockEntity blockEntity, @Nullable Level level, BlockPos pos,
                            MachineRenderState state,
                            @Nullable MachineRenderDescriptor descriptor,
                            PoseStack pose, MultiBufferSource buffers,
                            int packedLight, int overlay, float partialTick,
                            @Nullable GroupRenderer groupRenderer, float yRotation) {
        this.blockEntity = blockEntity;
        this.level = level;
        this.pos = pos;
        this.state = state;
        this.descriptor = descriptor;
        this.pose = pose;
        this.buffers = buffers;
        this.packedLight = packedLight;
        this.overlay = overlay;
        this.partialTick = partialTick;
        this.groupRenderer = groupRenderer;
        this.yRotation = yRotation;
    }

    public BlockEntity blockEntity() { return blockEntity; }
    @Nullable public Level level() { return level; }
    public BlockPos pos() { return pos; }
    public MachineRenderState state() { return state; }
    @Nullable public MachineRenderDescriptor descriptor() { return descriptor; }
    public PoseStack pose() { return pose; }
    public MultiBufferSource buffers() { return buffers; }
    public int packedLight() { return packedLight; }
    public int overlay() { return overlay; }
    public float partialTick() { return partialTick; }

    /** Blockstate Y rotation of the baked model, in degrees (south=0, west=90, ...). */
    public float yRotation() { return yRotation; }

    /** Game time + partialTick; controllers use this for continuous/oscillating motion. */
    public double time() {
        return (level != null ? level.getGameTime() : 0L) + partialTick;
    }

    /** Renders one OBJ group with the descriptor's material/pass settings. */
    public void renderGroup(String group) {
        if (groupRenderer != null) groupRenderer.render(group);
    }

    /**
     * Pushes the pose and translates to the pivot. The caller must translate back by
     * {@code (-x,-y,-z)} after applying the rotation and before drawing the group; otherwise the
     * whole group is offset by the pivot (the R2.2 Fan/Door one-block offset bug).
     */
    public void pushPose() {
        pose.pushPose();
    }

    public void pushPivot(float x, float y, float z) {
        pose.pushPose();
        pose.translate(x, y, z);
    }

    public void popPose() {
        pose.popPose();
    }

    @FunctionalInterface
    public interface GroupRenderer {
        void render(String group);
    }
}
