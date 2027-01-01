package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.entity.EntitySoyuz;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.WeakHashMap;

/** Soyuz renderer: the 3D rocket item plus the old five-nozzle additive flare billboards. */
public class SoyuzRenderer extends EntityRenderer<EntitySoyuz> {

    /** Original old flare.png; RenderType.eyes is additive, so its black background adds zero. */
    private static final ResourceLocation FLARE =
        new ResourceLocation("hbm1201machine", "textures/particle/flare.png");
    private static final double[][] NOZZLES =
        {{0, 0}, {2.5D, 0}, {-2.5D, 0}, {0, 2.5D}, {0, -2.5D}};

    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;
    /** Once-per-tick guard for the client-side exhaust particles. */
    private final Map<EntitySoyuz, Integer> lastExhaustTick = new WeakHashMap<>();

    public SoyuzRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 2.0F;
    }

    @Override
    public void render(EntitySoyuz entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        ItemStack stack = new ItemStack(ModItems.SOYUZ_ROCKET_MODEL.get());
        stack.getOrCreateTag().putInt("CustomModelData", entity.getSkin());
        poseStack.pushPose();
        // forge:obj models are authored in block units; the entity origin is the rocket base.
        itemRenderer.renderStatic(stack, ItemDisplayContext.NONE, packedLight,
            OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
        spawnExhaustParticles(entity);
        renderExhaust(entity, partialTick, poseStack, buffer);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /**
     * Client-side exhaust at the five nozzles, below the model's bottom face. Spawning from the
     * renderer guarantees it runs whenever the rocket is visible, including far from the pad
     * (the server's particle packet radius would cut the trail off).
     */
    private void spawnExhaustParticles(EntitySoyuz entity) {
        int last = lastExhaustTick.getOrDefault(entity, Integer.MIN_VALUE);
        if (last == entity.tickCount) return;
        lastExhaustTick.put(entity, entity.tickCount);

        double x = entity.getX();
        double y = entity.getY() - 0.35D;
        double z = entity.getZ();
        // Reference port scheme: one batched flame cluster per nozzle per tick. Each particle
        // carries ten quads and lives 300..350 ticks, so the trail is denser than before while
        // the particle engine tracks far fewer objects than separate smoke/flame particles.
        for (double[] nozzle : NOZZLES) {
            entity.level().addParticle(ModParticles.ROCKET_FLAME.get(),
                x + nozzle[0], y, z + nozzle[1],
                0.0D,
                -0.75D + entity.level().random.nextDouble() * 0.5D,
                0.0D);
        }
    }

    /**
     * Old {@code RenderSoyuz} + {@code LegoClient.renderFlare}: five camera-facing additive
     * sprites at the engine nozzles, growing from 0 to about 15 blocks.
     */
    private void renderExhaust(EntitySoyuz entity, float partialTick, PoseStack pose,
                               MultiBufferSource buffer) {
        if (entity.tickCount < 2) return;
        float grow = Math.min(5.0F, (entity.tickCount + partialTick - 2.0F) * 0.5F);
        if (grow <= 0.0F) return;
        // Vanilla's eyes render type is public, uses NEW_ENTITY and SRC_ALPHA/ONE additive blend:
        // the real old flare look without an AccessTransformer.
        VertexConsumer consumer = buffer.getBuffer(RenderType.eyes(FLARE));
        for (double[] nozzle : NOZZLES) {
            pose.pushPose();
            pose.translate(nozzle[0], -0.5D, nozzle[1]);
            pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
            pose.scale(grow * 3.0F, grow * 3.0F, grow * 3.0F);
            Matrix4f matrix = pose.last().pose();
            quad(consumer, matrix, 1.0F, 0.75F, 0.5F, 0.5F);
            pose.scale(0.5F, 0.5F, 0.5F);
            matrix = pose.last().pose();
            quad(consumer, matrix, 1.0F, 1.0F, 1.0F, 0.75F);
            pose.popPose();
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix,
                             float red, float green, float blue, float alpha) {
        // NEW_ENTITY's vertex format requires a normal; without it BufferBuilder#endVertex throws
        // "Not filled all elements of the vertex" (crash-report 2026-11-10_16.16.26).
        consumer.vertex(matrix, -0.5F, -0.5F, 0.0F).color(red, green, blue, alpha)
            .uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(LightTexture.FULL_BRIGHT).normal(0.0F, 0.0F, 1.0F).endVertex();
        consumer.vertex(matrix, 0.5F, -0.5F, 0.0F).color(red, green, blue, alpha)
            .uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(LightTexture.FULL_BRIGHT).normal(0.0F, 0.0F, 1.0F).endVertex();
        consumer.vertex(matrix, 0.5F, 0.5F, 0.0F).color(red, green, blue, alpha)
            .uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(LightTexture.FULL_BRIGHT).normal(0.0F, 0.0F, 1.0F).endVertex();
        consumer.vertex(matrix, -0.5F, 0.5F, 0.0F).color(red, green, blue, alpha)
            .uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(LightTexture.FULL_BRIGHT).normal(0.0F, 0.0F, 1.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(EntitySoyuz entity) {
        return new ResourceLocation("hbm1201machine", "textures/item/soyuz_0.png");
    }
}
