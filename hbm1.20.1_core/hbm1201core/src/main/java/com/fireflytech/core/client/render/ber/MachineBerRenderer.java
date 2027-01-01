package com.fireflytech.core.client.render.ber;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.api.render.AnimationMode;
import com.fireflytech.core.api.render.MachineRenderDescriptor;
import com.fireflytech.core.api.render.MachineRenderIdProvider;
import com.fireflytech.core.api.render.MachineRenderState;
import com.fireflytech.core.api.render.RenderBlend;
import com.fireflytech.core.api.render.RenderLighting;
import com.fireflytech.core.api.render.RenderPassSpec;
import com.fireflytech.core.client.machine.GroupModelProvider;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.MachineOverlayRenderer;
import com.fireflytech.core.client.render.api.MachineRenderRegistry;
import com.fireflytech.core.client.render.descriptor.RenderDescriptorRegistry;
import com.fireflytech.core.client.render.MachineRenderTypes;
import com.fireflytech.core.client.render.engine.DisplayItemRenderer;
import com.fireflytech.core.client.render.engine.StandardMachineRenderer;
import com.fireflytech.core.client.render.state.MachineRenderStats;
import com.fireflytech.core.client.render.state.MachineRenderStateCache;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thin BER dispatcher: the block model owns the static groups, this renderer asks the descriptor's
 * {@link StandardMachineRenderer} to execute the animated groups. Controllers own transforms; this
 * class only handles group model lookup, light/pass selection and quad submission.
 */
public final class MachineBerRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {

    private record Cached(MachineRenderDescriptor descriptor, StandardMachineRenderer renderer) {}

    private final Map<ResourceLocation, Cached> renderers = new ConcurrentHashMap<>();

    public MachineBerRenderer(BlockEntityRendererProvider.Context context) {
    }

    /**
     * Block-entity render distance, in blocks. The default 64 is too short for machines whose
     * *whole* shell is BER-drawn (the fluid tank's per-fluid surface and the storage tank family's
     * hazard diamonds): they would visibly pop out well inside the chunk render distance.
     */
    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int overlay) {
        if (!(be instanceof MachineRenderIdProvider idProvider)) return;
        MachineRenderDescriptor descriptor = RenderDescriptorRegistry.get(idProvider.renderMachineId());
        MachineOverlayRenderer overlayRenderer =
            MachineRenderRegistry.createOverlay(idProvider.renderMachineId());
        if (descriptor == null && overlayRenderer == null) return;
        if (descriptor != null
            && (descriptor.animatedGroups().isEmpty() && descriptor.displayItem() == null)
            && overlayRenderer == null) return;

        BlockState state = be.getBlockState();
        BakedModel blockModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        if (!(blockModel instanceof GroupModelProvider provider)) return;

        MachineRenderState renderState = MachineRenderStateCache.get(be.getBlockPos());
        BlockPos pos = be.getBlockPos();
        AnimationContext context = new AnimationContext(be, be.getLevel(), pos, renderState,
            descriptor, pose, buffers, packedLight, overlay, partialTick,
            groupName -> {
                BakedModel model = provider.groupModel(groupName);
                if (model != null) {
                    MachineRenderStats.recordGroup();
                    float[] tint = tintFor(descriptor, renderState, groupName);
                    renderModel(model, state, pose, buffers, lightFor(descriptor, groupName, packedLight),
                        renderTypeFor(descriptor, groupName), overlay,
                        tint[0], tint[1], tint[2], tint[3]);
                }
            }, idProvider.renderYRotation());
        long start = System.nanoTime();
        try {
            if (descriptor != null) renderer(descriptor).render(context);
            DisplayItemRenderer.render(context);
            if (overlayRenderer != null) overlayRenderer.render(context);
        } finally {
            MachineRenderStats.recordBer(System.nanoTime() - start);
        }
    }

    private StandardMachineRenderer renderer(MachineRenderDescriptor descriptor) {
        Cached cached = renderers.get(descriptor.machine());
        if (cached != null && cached.descriptor() == descriptor) {
            return cached.renderer();
        }
        StandardMachineRenderer renderer = new StandardMachineRenderer(descriptor);
        renderers.put(descriptor.machine(), new Cached(descriptor, renderer));
        return renderer;
    }

    private static int lightFor(MachineRenderDescriptor descriptor, String group, int fallback) {
        for (RenderPassSpec pass : descriptor.passes()) {
            if (!pass.group().equals(group)) continue;
            if (pass.emissive() || pass.lighting() == RenderLighting.FULLBRIGHT
                || pass.lighting() == RenderLighting.NONE) {
                return LightTexture.FULL_BRIGHT;
            }
        }
        return fallback;
    }

    private static RenderType renderTypeFor(MachineRenderDescriptor descriptor, String group) {
        for (RenderPassSpec pass : descriptor.passes()) {
            if (!pass.group().equals(group)) continue;
            if (pass.blend() == RenderBlend.TRANSLUCENT) {
                return pass.cull() ? RenderType.translucent()
                    : MachineRenderTypes.translucentNoCull();
            }
            if (!pass.cull()) return MachineRenderTypes.cutoutNoCull();
            return switch (pass.blend()) {
                case OPAQUE -> RenderType.solid();
                // ADDITIVE needs a custom shader; CUTOUT is the safe fallback for now.
                case CUTOUT, ADDITIVE -> RenderType.cutout();
                case TRANSLUCENT -> RenderType.translucent();
            };
        }
        return RenderType.cutout();
    }

    private static float[] tintFor(MachineRenderDescriptor descriptor,
                                   MachineRenderState state, String group) {
        AnimationGroupSpec spec = descriptor.animatedGroup(group);
        if (spec != null && spec.mode() == AnimationMode.FLUID) {
            int color = state.fluidColor() & 0xFFFFFF;
            return new float[]{
                ((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F,
                1.0F
            };
        }
        for (RenderPassSpec pass : descriptor.passes()) {
            if (!pass.group().equals(group)) continue;
            float red = pass.red();
            float green = pass.green();
            float blue = pass.blue();
            float alpha = pass.alpha();
            // color_state names a scalar whose value is 0xRRGGBB (e.g. RTG light on/off).
            if (pass.colorState() != null) {
                int rgb = (int) state.scalar(pass.colorState());
                red = ((rgb >> 16) & 0xFF) / 255.0F;
                green = ((rgb >> 8) & 0xFF) / 255.0F;
                blue = (rgb & 0xFF) / 255.0F;
            }
            if (pass.alphaState() != null) {
                alpha *= Math.min(1.0F, Math.max(0.0F, state.scalar(pass.alphaState())));
            }
            return new float[]{red, green, blue, alpha};
        }
        return new float[]{1.0F, 1.0F, 1.0F, 1.0F};
    }

    private static void renderModel(BakedModel model, BlockState state, PoseStack pose,
                                    MultiBufferSource buffers, int light, RenderType renderType,
                                    int overlay, float red, float green, float blue, float alpha) {
        VertexConsumer consumer = buffers.getBuffer(renderType);
        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> quads = new ArrayList<>();
        quads.addAll(model.getQuads(state, null, random, ModelData.EMPTY, renderType));
        for (Direction direction : Direction.values()) {
            quads.addAll(model.getQuads(state, direction, random, ModelData.EMPTY, renderType));
        }
        PoseStack.Pose last = pose.last();
        for (BakedQuad quad : quads) {
            consumer.putBulkData(last, quad, red, green, blue, alpha, light, overlay, true);
        }
    }
}
