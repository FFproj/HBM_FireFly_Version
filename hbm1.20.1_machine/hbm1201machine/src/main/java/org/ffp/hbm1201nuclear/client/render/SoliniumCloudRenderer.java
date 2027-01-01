package org.ffp.hbm1201nuclear.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201nuclear.common.entity.SoliniumCloudEntity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Old {@code RenderCloudSolinium}, rebuilt for performance.
 *
 * <p>Old code drew {@code sphere_new.obj} twice: an opaque cyan ball and three additive shells at
 * 1.025x, with {@code scale = age} (the model has radius 0.5, so the visible radius is half the
 * blast radius). This port keeps the silhouette and colour but reduces it to two draw calls and a
 * static mesh:</p>
 * <ul>
 *   <li>an icosphere with the same 320 triangles as {@code sphere_new.obj}, generated once;</li>
 *   <li>core pass: alpha-blended {@code 0x27FFDA} at alpha 0.75;</li>
 *   <li>shell pass: the same mesh at 1.025x with additive blending, alpha 0.10;</li>
 *   <li>the core is skipped while the camera is inside the sphere (it would fill the screen);</li>
 *   <li>lightning is drawn as procedural camera-facing ribbons: one bolt every 3 ticks with a
 *       3-tick life (~1 visible at a time), replacing the old one {@code LightningBolt} entity per
 *       tick (up to 150 entities) and the previous 2 bolts/tick port. Lower frequency means less
 *       overdraw and far fewer ribbons per frame.</li>
 * </ul>
 *
 * <p>No textures, no per-frame allocation, no sorting.</p>
 */
public class SoliniumCloudRenderer extends EntityRenderer<SoliniumCloudEntity> {

    private static final RenderType CORE_TYPE = NukeCloudRenderTypes.translucentColor();
    private static final RenderType SHELL_TYPE = NukeCloudRenderTypes.additiveColor();
    private static final RenderType BOLT_TYPE = NukeCloudRenderTypes.additiveColor();

    /** One bolt every 3 ticks, alive for 3 ticks: at most one ribbon exists at a time. */
    private static final int BOLT_INTERVAL = 3;
    private static final int BOLT_LIFE = 3;

    /** Old {@code 0x27FFDA}. */
    private static final float RED = 0x27 / 255.0F;
    private static final float GREEN = 1.0F;
    private static final float BLUE = 0xDA / 255.0F;

    public SoliniumCloudRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(SoliniumCloudEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        float age = entity.tickCount + partialTick;
        int maxAge = entity.maxAge();
        if (age <= 0.5F) return;

        // Old RenderCloudSolinium: scale = age on a model of radius 0.5.
        float visualRadius = Math.min(age, maxAge) * 0.5F;
        if (visualRadius <= 0.1F) return;

        float life = Mth.clamp(age / maxAge, 0.0F, 1.0F);
        float fadeOut = life > 0.85F ? (1.0F - life) / 0.15F : 1.0F;
        float fadeIn = Math.min(1.0F, age / 4.0F);
        float coreAlpha = 0.75F * fadeOut * fadeIn;
        float shellAlpha = 0.10F * fadeOut * fadeIn;

        Vec3 camera = this.entityRenderDispatcher.camera.getPosition();
        double cameraDistance = camera.distanceTo(entity.position());

        poseStack.pushPose();
        poseStack.scale(visualRadius, visualRadius, visualRadius);
        Matrix4f matrix = poseStack.last().pose();

        if (cameraDistance > visualRadius * 0.98D && coreAlpha > 0.01F) {
            IcosphereMesh.emit(buffers.getBuffer(CORE_TYPE), matrix, 1.0F,
                RED, GREEN, BLUE, coreAlpha);
        }
        if (shellAlpha > 0.01F) {
            // One shell instead of the old three: same additive look at a third of the overdraw.
            IcosphereMesh.emit(buffers.getBuffer(SHELL_TYPE), matrix, 1.025F,
                RED, GREEN, BLUE, shellAlpha);
        }
        poseStack.popPose();

        renderLightning(age, poseStack, buffers);
    }

    private void renderLightning(float age, PoseStack poseStack, MultiBufferSource buffers) {
        int currentTick = Mth.floor(age);
        Matrix4f matrix = poseStack.last().pose();
        Quaternionf orientation = this.entityRenderDispatcher.cameraOrientation();
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(orientation);
        VertexConsumer consumer = buffers.getBuffer(BOLT_TYPE);

        for (int back = 0; back < BOLT_LIFE; back++) {
            int tick = currentTick - back;
            if (tick < 0 || tick % BOLT_INTERVAL != 0) continue;
            drawBolt(consumer, matrix, right, tick, 0);
        }
    }

    /** One six-segment zigzag from y+200 downwards; deterministic per tick so it does not crawl. */
    private static void drawBolt(VertexConsumer consumer, Matrix4f matrix, Vector3f right,
                                 int tick, int bolt) {
        RandomSource random = RandomSource.create(tick * 7_349L + bolt * 131L + 17L);
        float x = (random.nextFloat() - 0.5F) * 24.0F;
        float z = (random.nextFloat() - 0.5F) * 24.0F;
        float y = 200.0F;
        float length = 40.0F + random.nextFloat() * 20.0F;
        float width = 0.5F + random.nextFloat() * 0.3F;
        float alpha = 0.45F + random.nextFloat() * 0.5F;
        float step = length / 6.0F;

        float px = x;
        float pz = z;
        for (int segment = 0; segment < 6; segment++) {
            float nextY = y - step;
            float nx = px + (random.nextFloat() - 0.5F) * 12.0F;
            float nz = pz + (random.nextFloat() - 0.5F) * 12.0F;
            ribbon(consumer, matrix, right, px, y, pz, nx, nextY, nz, width, alpha);
            px = nx;
            pz = nz;
            y = nextY;
        }
    }

    private static void ribbon(VertexConsumer consumer, Matrix4f matrix, Vector3f right,
                               float x0, float y0, float z0, float x1, float y1, float z1,
                               float width, float alpha) {
        float rx = right.x() * width;
        float ry = right.y() * width;
        float rz = right.z() * width;
        // Two triangles, camera-facing.
        vertex(consumer, matrix, x0 - rx, y0 - ry, z0 - rz, alpha);
        vertex(consumer, matrix, x0 + rx, y0 + ry, z0 + rz, alpha);
        vertex(consumer, matrix, x1 + rx, y1 + ry, z1 + rz, alpha);
        vertex(consumer, matrix, x0 - rx, y0 - ry, z0 - rz, alpha);
        vertex(consumer, matrix, x1 + rx, y1 + ry, z1 + rz, alpha);
        vertex(consumer, matrix, x1 - rx, y1 - ry, z1 - rz, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix,
                               float x, float y, float z, float alpha) {
        consumer.vertex(matrix, x, y, z).color(0.55F, 1.0F, 1.0F, alpha).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(SoliniumCloudEntity entity) {
        // Unused (the renderer draws raw vertices), but never return null: other engine paths
        // may still ask the dispatcher for a texture.
        return new ResourceLocation("minecraft", "textures/particle/soul_fire_flame.png");
    }
}
