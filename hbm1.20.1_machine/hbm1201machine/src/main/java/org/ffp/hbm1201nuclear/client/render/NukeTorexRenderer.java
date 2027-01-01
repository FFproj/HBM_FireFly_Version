package org.ffp.hbm1201nuclear.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201nuclear.common.entity.NukeTorexEntity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Old {@code RenderTorex}: camera-facing billboards from {@code particle_base.png} plus the
 * additive {@code flare.png} flash for the first 100 ticks.
 *
 * <p>The old renderer disabled fog, lighting and the depth mask, used alpha blending and drew the
 * cloudlets sorted far to near. The port reproduces that with the vanilla
 * {@code position_color_tex} shader (no fog, no lightmap, no overlay) in a dedicated render type
 * ({@code COLOR_WRITE} = no depth write, {@code NO_CULL}) and by emitting sorted raw
 * {@code POSITION_COLOR_TEX} vertices, without a matrix push or a per-vertex matrix.</p>
 */
public class NukeTorexRenderer extends EntityRenderer<NukeTorexEntity> {

    private static final ResourceLocation CLOUD =
        new ResourceLocation("hbm1201nuclear", "textures/particle/particle_base.png");
    private static final ResourceLocation FLASH =
        new ResourceLocation("hbm1201nuclear", "textures/particle/flare.png");

    private static final RenderType CLOUD_TYPE = NukeCloudRenderTypes.cloud(CLOUD);
    private static final RenderType FLASH_TYPE = NukeCloudRenderTypes.additive(FLASH);

    private static final Logger LOGGER = LogUtils.getLogger();
    /** Low 17 bits of a sort key hold the visible-list index (budget max is 100k). */
    private static final long INDEX_MASK = (1L << 17) - 1L;

    /** Reused scratch: no per-puff allocation in the render loop. */
    private final float[] posScratch = new float[3];
    private final float[] colorScratch = new float[3];
    private final float[] viewScratch = new float[3];
    private final List<NukeTorexEntity.Cloudlet> visible = new ArrayList<>();
    private long[] sortKeys = new long[1024];

    private static long statsMillis;
    private static long statsBuildNanos;
    private static int statsFrames;

    public NukeTorexRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(NukeTorexEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);

        playEffects(entity);

        // Old RenderTorex: alpha blend, no alpha test, no depth write, sorted far to near.
        Vec3 camera = this.entityRenderDispatcher.camera.getPosition();
        Quaternionf orientation = this.entityRenderDispatcher.cameraOrientation();
        // Camera-facing quads have a constant depth (their plane is normal to the view), so the
        // puffs behind the camera plane can be dropped before sorting — about half the ring.
        Vector3f forward = new Vector3f(0.0F, 0.0F, -1.0F).rotate(orientation);

        long buildStart = System.nanoTime();

        this.visible.clear();
        for (NukeTorexEntity.Cloudlet cloudlet : entity.cloudlets) {
            if (cloudlet.getAlpha() <= 0.002F) continue;
            double dx = cloudlet.posX - camera.x;
            double dy = cloudlet.posY - camera.y;
            double dz = cloudlet.posZ - camera.z;
            double depth = dx * forward.x + dy * forward.y + dz * forward.z;
            // Behind the camera plane: the whole camera-facing quad is clipped.
            if (depth < 0.0D) continue;
            // Outside a conservative 75° cone (12-block margin for the largest puff).
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (depth < 0.26D * length - 12.0D) continue;
            this.visible.add(cloudlet);
        }

        // Primitive far-to-near sort: pack the top 47 bits of the distance bits and a 17-bit
        // index into a long. Sorting 32k longs is much cheaper than 32k boxed comparisons.
        int count = this.visible.size();
        long[] keys = this.sortKeys(count);
        for (int i = 0; i < count; i++) {
            double distance = distanceSqr(this.visible.get(i), camera);
            keys[i] = ((Double.doubleToRawLongBits(distance) >>> 17) << 17) | i;
        }
        Arrays.sort(keys, 0, count);

        // Old RenderTorex did one glTranslated and then wrote raw vertices. The pose here is the
        // camera rotation plus that translation, so transform each puff centre once into view
        // space (instead of calling vertex(matrix, ...) per corner, which allocates a Vector4f and
        // does a 4x4 multiply for every vertex). Billboard corners are then just ±size on the
        // view-space X/Y axes.
        Matrix4f matrix = poseStack.last().pose();

        VertexConsumer clouds = buffers.getBuffer(CLOUD_TYPE);
        float[] pos = this.posScratch;
        float[] color = this.colorScratch;
        float[] view = this.viewScratch;

        for (int k = count - 1; k >= 0; k--) {
            NukeTorexEntity.Cloudlet cloudlet = this.visible.get((int) (keys[k] & INDEX_MASK));
            cloudlet.getInterpPos(partialTick, pos);
            cloudlet.getInterpColor(partialTick, color);
            transform(matrix, pos[0], pos[1], pos[2], view);
            float brightness = cloudlet.type == NukeTorexEntity.TorexType.CONDENSATION
                ? 0.9F : 0.75F * cloudlet.colorMod;

            emitQuad(clouds, view[0], view[1], view[2], cloudlet.getScale(),
                color[0] * brightness, color[1] * brightness, color[2] * brightness,
                cloudlet.getAlpha());
        }

        logStats(entity, count, System.nanoTime() - buildStart);

        // Old flare: three additive quads around the fireball for the first 100 ticks.
        if (entity.tickCount < 101) {
            float age = Math.min(entity.tickCount + partialTick, 100.0F);
            float alpha = (100.0F - age) / 100.0F;
            VertexConsumer flashBuffer = buffers.getBuffer(FLASH_TYPE);
            RandomSource random = RandomSource.create(entity.getId());
            for (int i = 0; i < 3; i++) {
                float ox = (float) (random.nextGaussian() * 0.5D * entity.rollerSize);
                float oy = (float) (random.nextGaussian() * 0.5D * entity.rollerSize);
                float oz = (float) (random.nextGaussian() * 0.5D * entity.rollerSize);
                float scale = (float) (25.0D * entity.rollerSize);
                transform(matrix, ox, oy + (float) entity.coreHeight, oz, view);
                emitQuad(flashBuffer, view[0], view[1], view[2], scale,
                    1.0F, 1.0F, 1.0F, alpha);
            }
        }
    }

    /** Old onUpdate/renderer combo: boom sound once within the expanding radius, then camera shake. */
    private static void playEffects(NukeTorexEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        // Old RenderTorex: refresh the white HUD flash during the first 10 ticks.
        if (entity.tickCount < 10) {
            org.ffp.hbm1201nuclear.client.NukeFlashOverlay.trigger();
        }

        if (!entity.didPlaySound && entity.tickCount < 150) {
            double radius = (entity.tickCount * 1.5D + 1.0D) * 1.5D;
            if (minecraft.player.distanceToSqr(entity.getX(), entity.getY(), entity.getZ())
                < radius * radius) {
                minecraft.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(),
                    ModSounds.NUCLEAR_EXPLOSION.get(), SoundSource.BLOCKS,
                    10_000.0F, 1.0F, false);
                entity.didPlaySound = true;
            }
        }

        if (entity.didPlaySound && !entity.didShake) {
            entity.didShake = true;
            minecraft.player.hurtTime = 15;
            minecraft.player.hurtDuration = 15;
        }
    }

    private static double distanceSqr(NukeTorexEntity.Cloudlet cloudlet, Vec3 camera) {
        double dx = cloudlet.posX - camera.x;
        double dy = cloudlet.posY - camera.y;
        double dz = cloudlet.posZ - camera.z;
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Old quad winding and UVs: (-right-up) 1,1 → (-right+up) 1,0 → (+right+up) 0,0 →
     * (+right-up) 0,1. {@code NO_CULL} in the render type makes the back-face copy unnecessary.
     */
    /** One 4x4 transform per puff centre — no per-vertex allocation or matrix multiply. */
    private static void transform(Matrix4f matrix, float x, float y, float z, float[] out) {
        out[0] = matrix.m00() * x + matrix.m10() * y + matrix.m20() * z + matrix.m30();
        out[1] = matrix.m01() * x + matrix.m11() * y + matrix.m21() * z + matrix.m31();
        out[2] = matrix.m02() * x + matrix.m12() * y + matrix.m22() * z + matrix.m32();
    }

    /** Camera-facing quad in view space (the camera basis is the view X/Y axes). */
    private static void emitQuad(VertexConsumer buffer, float cx, float cy, float cz,
                                 float scale, float red, float green, float blue, float alpha) {
        vertex(buffer, red, green, blue, alpha,
            cx - scale, cy - scale, cz, 1.0F, 1.0F);
        vertex(buffer, red, green, blue, alpha,
            cx - scale, cy + scale, cz, 1.0F, 0.0F);
        vertex(buffer, red, green, blue, alpha,
            cx + scale, cy + scale, cz, 0.0F, 0.0F);
        vertex(buffer, red, green, blue, alpha,
            cx + scale, cy - scale, cz, 0.0F, 1.0F);
    }

    private static void vertex(VertexConsumer buffer,
                               float red, float green, float blue, float alpha,
                               float x, float y, float z, float u, float v) {
        // POSITION_COLOR_TEX: three writes per corner. No overlay/lightmap/normal (the old GL
        // state had lighting and fog off, and the shader reads neither).
        buffer.vertex(x, y, z)
            .color(red, green, blue, alpha)
            .uv(u, v)
            .endVertex();
    }

    private long[] sortKeys(int needed) {
        if (this.sortKeys.length < needed) {
            this.sortKeys = new long[Math.max(needed, this.sortKeys.length * 2)];
        }
        return this.sortKeys;
    }

    /** Once-per-second profile line: `puffs/drawn/build ms/sim ms/fps` — tells CPU from fill cost. */
    private static void logStats(NukeTorexEntity entity, int drawn, long buildNanos) {
        statsBuildNanos += buildNanos;
        statsFrames++;
        long now = System.currentTimeMillis();
        if (now - statsMillis < 1000L) return;

        long total = statsBuildNanos;
        int frames = statsFrames;
        statsBuildNanos = 0L;
        statsFrames = 0;
        statsMillis = now;
        LOGGER.info("[torex] puffs={} drawn={} build={}ms sim={}ms fps={}",
            entity.cloudlets.size(), drawn,
            String.format("%.2f", total / 1.0E6D / Math.max(1, frames)),
            String.format("%.2f", entity.lastTickNanos / 1.0E6D),
            Minecraft.getInstance().getFps());
    }

    @Override
    public ResourceLocation getTextureLocation(NukeTorexEntity entity) {
        return CLOUD;
    }

}
