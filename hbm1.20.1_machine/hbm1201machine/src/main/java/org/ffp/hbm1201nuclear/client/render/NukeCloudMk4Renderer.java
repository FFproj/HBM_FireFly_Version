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
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201nuclear.common.entity.NukeCloudMk4Entity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hamster Reloaded's {@code RenderSmallNukeMK4}: the community edition's mushroom cloud.
 *
 * <p>Draw order copied from the 1.12.2 renderer:</p>
 * <ol>
 *   <li>{@code mush.obj}'s {@code Stem} + {@code Ball}, two passes: the 11-stage
 *       {@code fireball_*} / {@code balefire_*} texture and the matching {@code _e} emissive
 *       texture;</li>
 *   <li>the cloudlet billboards from {@code particle_base.png}, tinted green for type 1;</li>
 *   <li>the 300-cone additive flash for the first 100 ticks
 *       ({@code t * e^-t * 2.717} intensity, seeded {@code Random(432)}).</li>
 * </ol>
 *
 * <p>Not ported: the old texture-matrix scroll ({@code raiseSpeed}); the model's height animation
 * already carries the rise.</p>
 */
public class NukeCloudMk4Renderer extends EntityRenderer<NukeCloudMk4Entity> {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation PARTICLE =
        new ResourceLocation("hbm1201nuclear", "textures/particle/particle_base.png");
    private static final ResourceLocation MUSH_OBJ =
        new ResourceLocation("hbm1201nuclear", "models/effect/mush.obj");

    private static final String[] STAGES = {
        "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10"};
    /** Old {@code getMushroomTexture}: 11 stages scaled by {@code radius^2 / 15129}. */
    private static final float[] THRESHOLDS = {
        100.0F, 140.0F, 200.0F, 300.0F, 460.0F, 720.0F, 1140.0F, 1820.0F, 2920.0F, 4700.0F};

    private static final ResourceLocation[] FIREBALL = new ResourceLocation[11];
    private static final ResourceLocation[] FIREBALL_E = new ResourceLocation[11];
    private static final ResourceLocation[] BALEFIRE = new ResourceLocation[11];
    private static final ResourceLocation[] BALEFIRE_E = new ResourceLocation[11];
    private static final RenderType[] FIREBALL_TYPES = new RenderType[11];
    private static final RenderType[] FIREBALL_E_TYPES = new RenderType[11];
    private static final RenderType[] BALEFIRE_TYPES = new RenderType[11];
    private static final RenderType[] BALEFIRE_E_TYPES = new RenderType[11];
    private static RenderType particleType;
    private static RenderType flashType;

    static {
        for (int i = 0; i < 11; i++) {
            FIREBALL[i] = new ResourceLocation("hbm1201nuclear",
                "textures/models/explosion/fireball/fireball_" + STAGES[i] + ".png");
            FIREBALL_E[i] = new ResourceLocation("hbm1201nuclear",
                "textures/models/explosion/fireball_lightmap/fireball_" + STAGES[i] + ".png");
            BALEFIRE[i] = new ResourceLocation("hbm1201nuclear",
                "textures/models/explosion/balefire/balefire_" + STAGES[i] + ".png");
            BALEFIRE_E[i] = new ResourceLocation("hbm1201nuclear",
                "textures/models/explosion/balefire_lightmap/balefire_" + STAGES[i] + ".png");
            FIREBALL_TYPES[i] = NukeCloudRenderTypes.cloud(FIREBALL[i]);
            FIREBALL_E_TYPES[i] = NukeCloudRenderTypes.cloud(FIREBALL_E[i]);
            BALEFIRE_TYPES[i] = NukeCloudRenderTypes.cloud(BALEFIRE[i]);
            BALEFIRE_E_TYPES[i] = NukeCloudRenderTypes.cloud(BALEFIRE_E[i]);
        }
        particleType = NukeCloudRenderTypes.cloud(PARTICLE);
        flashType = NukeCloudRenderTypes.additiveColor();
    }

    /** One triangle: 3 positions (x,y,z) and 3 UVs (u,v). */
    private record Tri(float[] pos, float[] uv) {}

    private static final Map<String, List<Tri>> PARTS = new LinkedHashMap<>();
    private static boolean mushesLoaded;

    private final Vector3f scratch = new Vector3f();
    private final Vector3f tip = new Vector3f();

    public NukeCloudMk4Renderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(NukeCloudMk4Entity entity) {
        return PARTICLE;
    }

    @Override
    public void render(NukeCloudMk4Entity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
        ensureMushLoaded();

        float age = entity.age() + partialTick;
        boolean balefire = entity.type() == 1;
        float size = entity.cloudScale() * 5.0F;
        // Fade out over the last 100 ticks so the capped lifetime is not a hard pop.
        float fade = Mth.clamp((entity.maxAge() - age) / 100.0F, 0.0F, 1.0F);

        if (size > 0.01F) {
            renderMushroom(poseStack, buffers, age, size, balefire, fade);
        }

        Vec3 camera = this.entityRenderDispatcher.camera.getPosition();
        Quaternionf orientation = this.entityRenderDispatcher.cameraOrientation();
        Vector3f forward = new Vector3f(0.0F, 0.0F, -1.0F).rotate(orientation);
        Matrix4f matrix = poseStack.last().pose();
        renderCloudlets(entity, partialTick, age, balefire, matrix, camera, forward, buffers, fade);

        renderFlash(poseStack, buffers, age);
    }

    // --- mushroom model ------------------------------------------------------

    private void renderMushroom(PoseStack poseStack, MultiBufferSource buffers, float age,
                                float size, boolean balefire, float fade) {
        float height = (float) Math.max(20.0D - 1000.0D / (age - 13.0D), 0.0D);
        float width = Math.min(age, 100.0F) / 100.0F * 0.3F + 0.7F;
        float radiusParam = size * 40.0F;

        poseStack.pushPose();
        poseStack.scale(size, size, size);

        // Old renderMushHead/Stem: normal pass, then the _e pass at 1.01 scale / -26.26 offset.
        renderPart(poseStack, buffers, "Stem", age, balefire, false, height,
            1.0F, 1.0F, 1.0F, radiusParam, fade);
        renderPart(poseStack, buffers, "Ball", age, balefire, false, height,
            width, 1.0F, width, radiusParam, fade);
        renderPart(poseStack, buffers, "Stem", age, balefire, true, height,
            1.01F, 1.01F, 1.01F, radiusParam, fade);
        renderPart(poseStack, buffers, "Ball", age, balefire, true, height,
            width * 1.01F, 1.01F, width * 1.01F, radiusParam, fade);

        poseStack.popPose();
    }

    private void renderPart(PoseStack poseStack, MultiBufferSource buffers, String part,
                            float age, boolean balefire, boolean emissive, float height,
                            float sx, float sy, float sz, float radiusParam, float fade) {
        List<Tri> tris = PARTS.get(part);
        if (tris == null || tris.isEmpty()) return;

        poseStack.pushPose();
        poseStack.translate(0.0F, (emissive ? -26.26F : -26.0F) + height, 0.0F);
        poseStack.scale(sx, sy, sz);
        Matrix4f matrix = poseStack.last().pose();

        RenderType texture = mushroomTexture(age, balefire, emissive, radiusParam);
        VertexConsumer buffer = buffers.getBuffer(texture);
        // Old 1.7.10 type 1 was a green palette; the community textures are warmer, so the
        // balefire passes get a green tint to match the old look.
        // Old Torex type 1: R=max(col,.25), G=2col, B=.5col; with col ~0.5 this is a
        // yellow-green (0.5, 1.0, 0.25). The community textures are warm, so the tint
        // pushes red/blue down to reproduce that green.
        int red = balefire ? 110 : 255;
        int green = 255;
        int blue = balefire ? 90 : 255;
        for (Tri tri : tris) {
            float[] p = tri.pos();
            float[] uv = tri.uv();
            for (int vertex = 0; vertex < 3; vertex++) {
                buffer.vertex(matrix, p[vertex * 3], p[vertex * 3 + 1], p[vertex * 3 + 2])
                    .color(red, green, blue, (int) (255.0F * fade))
                    .uv(uv[vertex * 2], uv[vertex * 2 + 1])
                    .endVertex();
            }
        }
        poseStack.popPose();
    }

    /** Old {@code getMushroomTexture}: age thresholds scaled by {@code radius^2 / 15129}. */
    private static RenderType mushroomTexture(float age, boolean balefire, boolean emissive,
                                              float radiusParam) {
        float sizeFactor = Math.max(0.0001F, radiusParam * radiusParam / 15129.0F);
        float scaled = age / sizeFactor;
        int stage = 10;
        for (int i = 0; i < THRESHOLDS.length; i++) {
            if (scaled < THRESHOLDS[i]) {
                stage = i;
                break;
            }
        }
        if (balefire) return emissive ? BALEFIRE_E_TYPES[stage] : BALEFIRE_TYPES[stage];
        return emissive ? FIREBALL_E_TYPES[stage] : FIREBALL_TYPES[stage];
    }

    // --- cloudlets -----------------------------------------------------------

    private void renderCloudlets(NukeCloudMk4Entity entity, float partialTick, float age,
                                 boolean balefire, Matrix4f matrix, Vec3 camera,
                                 Vector3f forward, MultiBufferSource buffers, float fade) {
        if (entity.cloudlets.isEmpty()) return;

        double ex = Mth.lerp(partialTick, entity.xOld, entity.getX());
        double ey = Mth.lerp(partialTick, entity.yOld, entity.getY());
        double ez = Mth.lerp(partialTick, entity.zOld, entity.getZ());

        VertexConsumer buffer = buffers.getBuffer(particleType);
        for (NukeCloudMk4Entity.Cloudlet cloudlet : entity.cloudlets) {
            float localAge = age - cloudlet.age();
            if (localAge <= 0.0F || localAge > NukeCloudMk4Entity.CLOUDLET_LIFE) continue;

            // Behind the camera plane: the whole camera-facing quad is clipped.
            double dx = ex + cloudlet.x() - camera.x;
            double dy = ey + cloudlet.y() - camera.y;
            double dz = ez + cloudlet.z() - camera.z;
            if (dx * forward.x + dy * forward.y + dz * forward.z < 0.0D) continue;

            float alphaOriginal = 1.0F - Math.min(localAge / NukeCloudMk4Entity.CLOUDLET_LIFE, 1.0F);
            float alpha = alphaOriginal;
            float scale = 2.5F * alpha + 2.5F;
            if (localAge < 3.0F) {
                alpha = localAge * 0.333F;
            }

            float brightness = 0.25F + hash(cloudlet) * 0.25F;
            float red;
            float green;
            float blue;
            if (balefire) {
                red = 0.25F * alphaOriginal;
                green = alphaOriginal - brightness * 0.5F;
                blue = 0.25F * alphaOriginal;
            } else {
                red = brightness;
                green = brightness;
                blue = brightness;
            }

            this.scratch.set((float) cloudlet.x(), (float) cloudlet.y(), (float) cloudlet.z());
            matrix.transformPosition(this.scratch);
            emitQuad(buffer, this.scratch.x, this.scratch.y, this.scratch.z, scale,
                red, green, blue, alpha * fade);
        }
    }

    private static float hash(NukeCloudMk4Entity.Cloudlet cloudlet) {
        long h = (long) ((cloudlet.x() * 5.0D + cloudlet.y() * 25.0D + cloudlet.z() * 125.0D)
            * 1000.0D);
        h = h * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L;
        return ((h >>> 40) & 0xFFFF) / 65535.0F;
    }

    /** Camera-facing quad in view space (the camera basis is the view X/Y axes). */
    private static void emitQuad(VertexConsumer buffer, float x, float y, float z, float size,
                                 float red, float green, float blue, float alpha) {
        buffer.vertex(x - size, y - size, z).color(red, green, blue, alpha)
            .uv(1.0F, 1.0F).endVertex();
        buffer.vertex(x - size, y + size, z).color(red, green, blue, alpha)
            .uv(1.0F, 0.0F).endVertex();
        buffer.vertex(x + size, y + size, z).color(red, green, blue, alpha)
            .uv(0.0F, 0.0F).endVertex();
        buffer.vertex(x + size, y - size, z).color(red, green, blue, alpha)
            .uv(0.0F, 1.0F).endVertex();
    }

    // --- flash ---------------------------------------------------------------

    /** Old {@code renderFlash(double intensity)}: 300 additive cones, seeded {@code Random(432)}. */
    private void renderFlash(PoseStack poseStack, MultiBufferSource buffers, float age) {
        if (age >= 100.0F) return;
        float t = age / 100.0F;
        double intensity = t * Math.exp(-t) * 2.717391304D;
        float inverse = (float) (1.0D - intensity);
        if (intensity <= 0.0D) return;

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer buffer = buffers.getBuffer(flashType);
        RandomSource random = RandomSource.create(432L);
        float size = (float) (intensity * 20.0D);

        for (int i = 0; i < 300; i++) {
            Quaternionf rotation = new Quaternionf()
                .rotationXYZ(random.nextFloat() * Mth.TWO_PI, random.nextFloat() * Mth.TWO_PI,
                    random.nextFloat() * Mth.TWO_PI)
                .rotateXYZ(random.nextFloat() * Mth.TWO_PI, random.nextFloat() * Mth.TWO_PI,
                    0.0F);
            float height = (random.nextFloat() * 20.0F + 5.0F + 10.0F) * size;
            float radius = (random.nextFloat() * 2.0F + 1.0F + 2.0F) * size;

            this.scratch.set(0.0F, 0.0F, 0.0F).rotate(rotation);
            matrix.transformPosition(this.scratch);
            buffer.vertex(this.scratch.x, this.scratch.y, this.scratch.z)
                .color(1.0F, 1.0F, 1.0F, inverse).endVertex();

            for (int tipIndex = 0; tipIndex < 3; tipIndex++) {
                float tx = tipIndex == 0 ? -0.866F * radius
                    : tipIndex == 1 ? 0.866F * radius : 0.0F;
                float tz = tipIndex == 2 ? radius : -0.5F * radius;
                this.tip.set(tx, height, tz).rotate(rotation);
                matrix.transformPosition(this.tip);
                buffer.vertex(this.tip.x, this.tip.y, this.tip.z)
                    .color(1.0F, 1.0F, 1.0F, 0.0F).endVertex();
            }
        }
    }

    // --- mush.obj ------------------------------------------------------------

    private static void ensureMushLoaded() {
        if (mushesLoaded) return;
        mushesLoaded = true;
        Resource resource = Minecraft.getInstance().getResourceManager()
            .getResource(MUSH_OBJ).orElse(null);
        if (resource == null) {
            LOGGER.warn("[nuke] MK4 mushroom model missing: {}", MUSH_OBJ);
            return;
        }
        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(resource.open(), StandardCharsets.UTF_8))) {
            List<float[]> positions = new ArrayList<>();
            List<float[]> uvs = new ArrayList<>();
            List<Tri> current = PARTS.computeIfAbsent("mush", key -> new ArrayList<>());
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] token = line.split("\\s+");
                switch (token[0]) {
                    case "v" -> positions.add(new float[]{
                        Float.parseFloat(token[1]), Float.parseFloat(token[2]),
                        Float.parseFloat(token[3])});
                    case "vt" -> uvs.add(new float[]{
                        Float.parseFloat(token[1]), 1.0F - Float.parseFloat(token[2])});
                    case "o", "g" -> current = PARTS.computeIfAbsent(
                        token.length > 1 ? token[1] : "mush", key -> new ArrayList<>());
                    case "f" -> {
                        for (int i = 1; i + 2 < token.length; i++) {
                            Tri tri = triangle(token[1], token[i + 1], token[i + 2],
                                positions, uvs);
                            if (tri != null) current.add(tri);
                        }
                    }
                    default -> { }
                }
            }
        } catch (Exception exception) {
            LOGGER.warn("[nuke] MK4 mushroom model failed to load", exception);
        }
    }

    private static Tri triangle(String a, String b, String c, List<float[]> positions,
                                List<float[]> uvs) {
        int[] ia = index(a);
        int[] ib = index(b);
        int[] ic = index(c);
        if (ia[0] < 0 || ib[0] < 0 || ic[0] < 0
            || ia[0] >= positions.size() || ib[0] >= positions.size()
            || ic[0] >= positions.size()) {
            return null;
        }
        float[] pa = positions.get(ia[0]);
        float[] pb = positions.get(ib[0]);
        float[] pc = positions.get(ic[0]);
        float[] ta = uv(ia[1], uvs);
        float[] tb = uv(ib[1], uvs);
        float[] tc = uv(ic[1], uvs);
        return new Tri(
            new float[]{pa[0], pa[1], pa[2], pb[0], pb[1], pb[2], pc[0], pc[1], pc[2]},
            new float[]{ta[0], ta[1], tb[0], tb[1], tc[0], tc[1]});
    }

    private static int[] index(String token) {
        String[] parts = token.split("/");
        int position = Integer.parseInt(parts[0]) - 1;
        int uv = parts.length > 1 && !parts[1].isEmpty()
            ? Integer.parseInt(parts[1]) - 1 : -1;
        return new int[]{position, uv};
    }

    private static float[] uv(int index, List<float[]> uvs) {
        if (index < 0 || index >= uvs.size()) return new float[]{0.0F, 0.0F};
        return uvs.get(index);
    }
}
