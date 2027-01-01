package org.ffp.hbm1201machine.client.render;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.config.RbmkClientConfig;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * GPU-resident copies of the triangle soups the RBMK/reactor renderers submit every frame.
 *
 * <p>{@link PanelObj} currently pushes four vertices per face through a {@code VertexConsumer}
 * on every render call -- 20,592 for the console body, 18,224 for the fusion torus -- and that is
 * CPU work the frame pays even when nothing moved. This bakes each part once into a
 * {@link VertexBuffer} in model space and draws it with a shader whose vertex stage applies the
 * pose and the per-part colour/light/overlay that used to be vertex attributes.</p>
 *
 * <p>The mesh is baked on the client tick, never inside a render pass: building a
 * {@link BufferBuilder} while a {@code MultiBufferSource} batch is open was the cause of the
 * "place a console, lose frames until a GUI opens" report in CMD-2026-11-26-729.</p>
 */
public final class RbmkStaticMeshes {

    /** Position + UV0 + a custom float normal; 32 bytes per vertex. */
    public static final VertexFormat FORMAT = new VertexFormat(ImmutableMap.of(
        "Position", DefaultVertexFormat.ELEMENT_POSITION,
        "UV0", DefaultVertexFormat.ELEMENT_UV0,
        "Normal", new VertexFormatElement(0, VertexFormatElement.Type.FLOAT,
            VertexFormatElement.Usage.GENERIC, 3)));

    private static final ResourceLocation TORUS_MODEL =
        new ResourceLocation(Hbm1201machine.MODID, "models/fusion/torus.obj");

    private static final Map<String, Mesh> MESHES = new HashMap<>();
    private static final Map<String, Consumer<MeshBuilder>> PENDING = new HashMap<>();

    @Nullable
    private static ShaderInstance shader;
    private static boolean built;
    private static boolean failed;
    private static int draws;
    private static int fallbacks;
    private static int frameDraws;
    private static int frameFallbacks;
    private static int lastFrameDraws;
    private static int lastFrameFallbacks;

    private RbmkStaticMeshes() {}

    // ------------------------------------------------------------------ lifecycle

    /** Called by {@code RegisterShadersEvent}: a reload replaces the instance, so rebake. */
    public static void setShader(@Nullable ShaderInstance instance) {
        shader = instance;
        closeMeshes();
    }

    /** Client tick: bake on the render thread, outside any open buffer batch. */
    public static void tick() {
        if (failed || !active()) return;
        try {
            if (!built) {
                bakeAll();
                built = true;
                Hbm1201machine.LOGGER.info("RBMK static meshes baked: {} meshes, {} vertices",
                    MESHES.size(), MESHES.values().stream().mapToInt(m -> m.vertices).sum());
            }
            drainRequests();
        } catch (Throwable t) {
            fail("bake", t);
        }
    }

    /** Resource reload: drop the buffers; the next tick rebuilds against the new shader. */
    public static void close() {
        closeMeshes();
    }

    private static void closeMeshes() {
        for (Mesh mesh : MESHES.values()) mesh.close();
        MESHES.clear();
        PENDING.clear();
        built = false;
    }

    private static void fail(String what, Throwable t) {
        if (!failed) {
            failed = true;
            Hbm1201machine.LOGGER.warn("RBMK static meshes disabled after {} failure", what, t);
        }
        closeMeshes();
    }

    public static boolean active() {
        return !failed && shader != null
            && RbmkClientConfig.STATIC_MESH.get()
            && !ModList.get().isLoaded("iris") && !ModList.get().isLoaded("oculus");
    }

    public static boolean ready(String... keys) {
        if (!active()) return false;
        for (String key : keys) {
            if (!MESHES.containsKey(key)) return false;
        }
        return true;
    }

    public static String status() {
        if (failed) return "failed";
        if (!active()) return "off";
        return "on(" + MESHES.size() + ",draw=" + draws + ",fallback=" + fallbacks + ")";
    }

    /** Called once per rendered frame so F3 can show the previous frame's split. */
    public static void endFrame() {
        lastFrameDraws = frameDraws;
        lastFrameFallbacks = frameFallbacks;
        frameDraws = 0;
        frameFallbacks = 0;
    }

    public static int lastFrameDraws() {
        return lastFrameDraws;
    }

    public static int lastFrameFallbacks() {
        return lastFrameFallbacks;
    }

    /**
     * Asks for a mesh whose geometry depends on runtime values (the crane rig's span and height).
     * The writer runs on the next client tick; until it lands the caller keeps the immediate path.
     */
    public static void request(String key, Consumer<MeshBuilder> writer) {
        if (!active() || MESHES.containsKey(key) || PENDING.containsKey(key)) return;
        PENDING.put(key, writer);
    }

    private static void drainRequests() {
        if (PENDING.isEmpty()) return;
        for (Map.Entry<String, Consumer<MeshBuilder>> entry : PENDING.entrySet()) {
            MeshBuilder builder = new MeshBuilder();
            entry.getValue().accept(builder);
            Mesh mesh = builder.upload();
            if (mesh != null) MESHES.put(entry.getKey(), mesh);
        }
        PENDING.clear();
    }

    /** Accumulates translated copies of model groups for meshes sized at runtime. */
    public static final class MeshBuilder {
        private float[] data = new float[8 * 1024];
        private int used;

        public void append(PanelObj model, String group, float dx, float dy, float dz) {
            model.visitQuads(group, (x, y, z, u, v, nx, ny, nz) -> {
                int count = x.length;
                for (int i = 0; i < 4; i++) {
                    int corner = Math.min(i, count - 1);
                    put(x[corner] + dx);
                    put(y[corner] + dy);
                    put(z[corner] + dz);
                    put(u[corner]);
                    put(v[corner]);
                    put(nx[corner]);
                    put(ny[corner]);
                    put(nz[corner]);
                }
            });
        }

        private void put(float value) {
            if (used == data.length) data = Arrays.copyOf(data, data.length * 2);
            data[used++] = value;
        }

        @Nullable
        private Mesh upload() {
            return used == 0 ? null : RbmkStaticMeshes.upload(data, used / 8);
        }
    }

    // ------------------------------------------------------------------ draw

    /**
     * Draws one baked part. Returns {@code false} when the mesh is not ready, so the caller falls
     * back to the immediate path; any throwable disables the whole mechanism for the session.
     */
    public static boolean draw(String key, PoseStack.Pose pose, RenderType type,
                               int light, int overlay,
                               float red, float green, float blue, float alpha) {
        if (!active()) return false;
        Mesh mesh = MESHES.get(key);
        if (mesh == null) {
            fallbacks++;
            frameFallbacks++;
            return false;
        }
        ShaderInstance program = shader;
        if (program == null) return false;
        type.setupRenderState();
        try {
            Uniform uniform = program.getUniform("MeshPose");
            if (uniform != null) uniform.set(pose.pose());
            uniform = program.getUniform("MeshNormal");
            if (uniform != null) uniform.set(pose.normal());
            uniform = program.getUniform("MeshColor");
            if (uniform != null) uniform.set(red, green, blue, alpha);
            uniform = program.getUniform("MeshLight");
            if (uniform != null) uniform.set(light & 0xFFFF, (light >>> 16) & 0xFFFF);
            uniform = program.getUniform("MeshOverlay");
            if (uniform != null) uniform.set(overlay & 0xFFFF, (overlay >>> 16) & 0xFFFF);
            mesh.buffer.bind();
            mesh.buffer.drawWithShader(RenderSystem.getModelViewMatrix(),
                RenderSystem.getProjectionMatrix(), program);
            draws++;
            frameDraws++;
            return true;
        } catch (Throwable t) {
            fail("draw " + key, t);
            return false;
        } finally {
            VertexBuffer.unbind();
            type.clearRenderState();
        }
    }

    // ------------------------------------------------------------------ bake

    private static void bakeAll() {
        register("console", RbmkColumnModels.CONSOLE, "Cube");
        PanelObj torus = PanelObj.get(TORUS_MODEL);
        register("fusion.torus", torus, "Torus");
        register("fusion.magnet", torus, "Magnet");
        register("fusion.plasma", torus, "Plasma");
        // Crane console: the desk and its four small parts are static per frame; the overhead
        // rig repeats Girder/Tube by span/height and stays on the immediate path for now.
        PanelObj crane = RbmkColumnModels.CRANE_CONSOLE;
        register("crane.console", crane, "Console_Coonsole");
        register("crane.joystick", crane, "Joystick");
        register("crane.meter1", crane, "Meter1");
        register("crane.meter2", crane, "Meter2");
        register("crane.lamp1", crane, "Lamp1");
        register("crane.lamp2", crane, "Lamp2");
    }

    private static void register(String key, PanelObj model, String group) {
        if (!model.hasGroup(group)) return;
        Mesh mesh = bake(model, group);
        if (mesh != null) MESHES.put(key, mesh);
    }

    /** Flattens one group into QUADS-mode vertices, exactly what {@link PanelObj#render} writes. */
    @Nullable
    private static Mesh bake(PanelObj model, String group) {
        int[] vertices = {0};
        model.visitQuads(group, (x, y, z, u, v, nx, ny, nz) -> vertices[0] += 4);
        if (vertices[0] == 0) return null;

        float[] data = new float[vertices[0] * 8];
        int[] at = {0};
        model.visitQuads(group, (x, y, z, u, v, nx, ny, nz) -> {
            int count = x.length;
            for (int i = 0; i < 4; i++) {
                int corner = Math.min(i, count - 1);
                data[at[0]++] = x[corner];
                data[at[0]++] = y[corner];
                data[at[0]++] = z[corner];
                data[at[0]++] = u[corner];
                data[at[0]++] = v[corner];
                data[at[0]++] = nx[corner];
                data[at[0]++] = ny[corner];
                data[at[0]++] = nz[corner];
            }
        });
        return upload(data, vertices[0]);
    }

    private static Mesh upload(float[] data, int vertices) {
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        if (builder.building()) {
            throw new IllegalStateException("the tesselator is in use");
        }
        builder.begin(VertexFormat.Mode.QUADS, FORMAT);
        for (int i = 0; i < data.length; i += 8) {
            builder.vertex(data[i], data[i + 1], data[i + 2]);
            builder.uv(data[i + 3], data[i + 4]);
            builder.putFloat(0, data[i + 5]);
            builder.putFloat(4, data[i + 6]);
            builder.putFloat(8, data[i + 7]);
            builder.nextElement();
            builder.endVertex();
        }
        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        buffer.upload(builder.end());
        VertexBuffer.unbind();
        return new Mesh(buffer, vertices);
    }

    private static final class Mesh {
        final VertexBuffer buffer;
        final int vertices;

        Mesh(VertexBuffer buffer, int vertices) {
            this.buffer = buffer;
            this.vertices = vertices;
        }

        void close() {
            buffer.close();
        }
    }
}
