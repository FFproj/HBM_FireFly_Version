package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal runtime OBJ loader for the old {@code HFRWavefrontObject} RTTY panel models.
 *
 * <p>The 1.20.1 Forge OBJ loader only produces baked block models; the old panels need individual
 * named groups that are rendered, tinted and transformed per unit (needle, light, button, lever).
 * This parser keeps the parts the old loader used: {@code v/vt/vn/f}, {@code o/g} groups and
 * negative indices. Polygons are fan-triangulated.</p>
 *
 * <p>Vertices stay in the old model space (blocks, +X = panel front, one vertical block).</p>
 */
public final class PanelObj {

    /**
     * Plain class with public final fields rather than a record: the render loop touches all
     * eight arrays per quad every frame, and record accessors are instrumented by the dev
     * monitor (tens of thousands of probes per frame for a turret-sized model).
     */
    private static final class Quad {
        final float[] x;
        final float[] y;
        final float[] z;
        final float[] u;
        final float[] v;
        final float[] nx;
        final float[] ny;
        final float[] nz;
        /** Precomputed block-style directional shading for this quad. */
        final float shade;

        Quad(float[] x, float[] y, float[] z, float[] u, float[] v,
             float[] nx, float[] ny, float[] nz) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.u = u;
            this.v = v;
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
            this.shade = shade(nx[0], ny[0], nz[0]);
        }
    }

    /** Receives one polygon in model space ({@code -0.5..0.5} on X/Z, {@code 0..1} on Y). */
    public interface QuadVisitor {
        void visit(float[] x, float[] y, float[] z, float[] u, float[] v,
                   float[] nx, float[] ny, float[] nz);
    }

    /** Visits the polygons of one group so they can be baked into a block model. */
    public void visitQuads(String group, QuadVisitor visitor) {
        List<Quad> quads = groups.get(group);
        if (quads == null) return;
        for (Quad quad : quads) {
            visitor.visit(quad.x, quad.y, quad.z, quad.u, quad.v,
                quad.nx, quad.ny, quad.nz);
        }
    }

    private static final Map<ResourceLocation, PanelObj> CACHE = new HashMap<>();
    private static final PanelObj EMPTY = new PanelObj(Map.of());

    private final Map<String, List<Quad>> groups;

    private PanelObj(Map<String, List<Quad>> groups) {
        this.groups = groups;
    }

    /** Loads (and caches) an OBJ from the client resource pack. */
    public static PanelObj get(ResourceLocation location) {
        PanelObj cached = CACHE.get(location);
        if (cached != null) return cached;
        PanelObj loaded = load(location);
        if (loaded == null) loaded = EMPTY;
        CACHE.put(location, loaded);
        return loaded;
    }

    /** Clears the parsed-model cache on a client resource reload. */
    public static void clearCache() {
        CACHE.clear();
    }

    public boolean hasGroup(String name) {
        return groups.containsKey(name);
    }

    public boolean isEmpty() {
        return groups.isEmpty();
    }

    /** Appends one named group to {@code consumer}. */
    public void render(String group, PoseStack pose, VertexConsumer consumer,
                       int light, int overlay, float red, float green, float blue) {
        List<Quad> quads = groups.get(group);
        if (quads == null) return;
        PoseStack.Pose last = pose.last();
        Matrix4f matrix = last.pose();
        Matrix3f normal = last.normal();
        for (Quad quad : quads) {
            // Hoist the record accessors: this loop runs for every quad every frame, and the
            // dev monitor instruments each accessor call.
            float[] qx = quad.x;
            float[] qy = quad.y;
            float[] qz = quad.z;
            float[] qu = quad.u;
            float[] qv = quad.v;
            float[] qnx = quad.nx;
            float[] qny = quad.ny;
            float[] qnz = quad.nz;
            int count = qx.length;
            // The entity render types use VertexFormat.Mode.QUADS; repeat the last corner so a
            // triangle still lands as one quad primitive.
            for (int i = 0; i < 4; i++) {
                int corner = Math.min(i, count - 1);
                consumer.vertex(matrix, qx[corner], qy[corner], qz[corner])
                    .color(red, green, blue, 1.0F)
                    .uv(qu[corner], qv[corner])
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(normal, qnx[corner], qny[corner], qnz[corner])
                    .endVertex();
            }
        }
    }

    /** Appends every group with a white tint. */
    public void renderAll(PoseStack pose, VertexConsumer consumer, int light, int overlay) {
        renderAll(pose, consumer, light, overlay, 1.0F, 1.0F, 1.0F);
    }

    /** Appends every group. */
    public void renderAll(PoseStack pose, VertexConsumer consumer,
                          int light, int overlay, float red, float green, float blue) {
        for (String group : groups.keySet()) {
            render(group, pose, consumer, light, overlay, red, green, blue);
        }
    }

    /**
     * Appends one group with vanilla block-style directional shading (top 1.0, bottom 0.5,
     * north/south 0.8, east/west 0.6). Entity render types do not shade faces on their own, so
     * the old block models look flat without this.
     */
    public void renderShaded(String group, PoseStack pose, VertexConsumer consumer,
                             int light, int overlay, float red, float green, float blue) {
        List<Quad> quads = groups.get(group);
        if (quads == null) return;
        PoseStack.Pose last = pose.last();
        Matrix4f matrix = last.pose();
        Matrix3f normal = last.normal();
        for (Quad quad : quads) {
            float[] qx = quad.x;
            float[] qy = quad.y;
            float[] qz = quad.z;
            float[] qu = quad.u;
            float[] qv = quad.v;
            float[] qnx = quad.nx;
            float[] qny = quad.ny;
            float[] qnz = quad.nz;
            int count = qx.length;
            float shade = quad.shade;
            float r = red * shade;
            float g = green * shade;
            float b = blue * shade;
            for (int i = 0; i < 4; i++) {
                int corner = Math.min(i, count - 1);
                consumer.vertex(matrix, qx[corner], qy[corner], qz[corner])
                    .color(r, g, b, 1.0F)
                    .uv(qu[corner], qv[corner])
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(normal, qnx[corner], qny[corner], qnz[corner])
                    .endVertex();
            }
        }
    }

    /** Appends every group with block-style directional shading. */
    public void renderAllShaded(PoseStack pose, VertexConsumer consumer, int light, int overlay) {
        renderAllShaded(pose, consumer, light, overlay, 1.0F, 1.0F, 1.0F);
    }

    /** Appends every group with block-style directional shading and a tint. */
    public void renderAllShaded(PoseStack pose, VertexConsumer consumer,
                                int light, int overlay, float red, float green, float blue) {
        for (String group : groups.keySet()) {
            renderShaded(group, pose, consumer, light, overlay, red, green, blue);
        }
    }

    private static float shade(float nx, float ny, float nz) {
        float ax = Math.abs(nx);
        float ay = Math.abs(ny);
        float az = Math.abs(nz);
        if (ay >= ax && ay >= az) return ny < 0.0F ? 0.5F : 1.0F;
        if (ax >= az) return 0.6F;
        return 0.8F;
    }

    /** Appends one group with a uniform white tint (the common case). */
    public void render(String group, PoseStack pose, VertexConsumer consumer,
                       int light, int overlay) {
        render(group, pose, consumer, light, overlay, 1.0F, 1.0F, 1.0F);
    }

    // ------------------------------------------------------------------ parsing

    /** Returns {@code null} when the resource pack does not contain the file yet. */
    private static PanelObj load(ResourceLocation location) {
        Map<String, List<Quad>> groups = new LinkedHashMap<>();
        List<float[]> vertices = new ArrayList<>();
        List<float[]> texCoords = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();
        String currentGroup = "default";

        try {
            Resource resource = Minecraft.getInstance().getResourceManager()
                .getResource(location).orElse(null);
            if (resource == null) return null;
            try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.open(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] tokens = line.split("\\s+");
                    switch (tokens[0]) {
                        case "v" -> vertices.add(new float[]{
                            Float.parseFloat(tokens[1]), Float.parseFloat(tokens[2]),
                            Float.parseFloat(tokens[3])});
                        case "vt" -> texCoords.add(new float[]{
                            Float.parseFloat(tokens[1]), Float.parseFloat(tokens[2])});
                        case "vn" -> normals.add(new float[]{
                            Float.parseFloat(tokens[1]), Float.parseFloat(tokens[2]),
                            Float.parseFloat(tokens[3])});
                        case "o", "g" -> currentGroup =
                            tokens.length > 1 ? tokens[1] : "default";
                        case "f" -> {
                            List<float[]> corners = new ArrayList<>();
                            for (int i = 1; i < tokens.length; i++) {
                                corners.add(parseCorner(tokens[i], vertices, texCoords,
                                    normals));
                            }
                            List<Quad> quads =
                                groups.computeIfAbsent(currentGroup, key -> new ArrayList<>());
                            // Quads and triangles stay as one primitive. Fan triangulation
                            // doubled the vertex count (each triangle still emits four
                            // vertices in QUADS mode), and the console body is 5,148 faces
                            // drawn every frame, so keeping the quad halves that cost.
                            if (corners.size() == 3 || corners.size() == 4) {
                                quads.add(makeQuad(corners));
                            } else {
                                for (int i = 1; i + 1 < corners.size(); i++) {
                                    List<float[]> fan = new ArrayList<>(3);
                                    fan.add(corners.get(0));
                                    fan.add(corners.get(i));
                                    fan.add(corners.get(i + 1));
                                    quads.add(makeQuad(fan));
                                }
                            }
                        }
                        default -> {
                            // The old loader ignored `s` too and never used mtllib/usemtl:
                            // every group gets one texture.
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // A broken OBJ renders nothing; the dev gate reports missing assets separately.
        }
        return new PanelObj(groups);
    }

    /** Corner layout: x, y, z, u, v, nx, ny, nz. */
    private static float[] parseCorner(String token, List<float[]> vertices,
                                       List<float[]> texCoords, List<float[]> normals) {
        String[] parts = token.split("/", -1);
        float[] vertex = resolve(vertices, parts[0], 3);
        float[] tex = parts.length > 1 && !parts[1].isEmpty()
            ? resolve(texCoords, parts[1], 2) : new float[]{0.0F, 0.0F};
        // OBJ uses a bottom-left origin; Minecraft textures use top-left, so V is flipped.
        float[] normal = parts.length > 2 && !parts[2].isEmpty()
            ? resolve(normals, parts[2], 3) : null;
        return new float[]{vertex[0], vertex[1], vertex[2], tex[0], 1.0F - tex[1],
            normal == null ? 0.0F : normal[0], normal == null ? 0.0F : normal[1],
            normal == null ? 0.0F : normal[2]};
    }

    private static float[] resolve(List<float[]> list, String index, int size) {
        int i = Integer.parseInt(index);
        // OBJ indices are 1-based, negative ones count back from the end.
        int resolved = i > 0 ? i - 1 : list.size() + i;
        if (resolved < 0 || resolved >= list.size()) return new float[size];
        return list.get(resolved);
    }

    private static Quad makeQuad(List<float[]> corners) {
        int n = corners.size();
        float[] x = new float[n];
        float[] y = new float[n];
        float[] z = new float[n];
        float[] u = new float[n];
        float[] v = new float[n];
        // Old HFRWavefrontObject kept smoothing on and ignored `s` lines, so it always used
        // the exported vertex normals when present.
        boolean useSmooth = true;
        for (int i = 0; i < n; i++) {
            float[] corner = corners.get(i);
            x[i] = corner[0];
            y[i] = corner[1];
            z[i] = corner[2];
            u[i] = corner[3];
            v[i] = corner[4];
            if (corner[5] == 0.0F && corner[6] == 0.0F && corner[7] == 0.0F) {
                useSmooth = false;
            }
        }
        if (useSmooth) {
            float[] nx = new float[n];
            float[] ny = new float[n];
            float[] nz = new float[n];
            for (int i = 0; i < n; i++) {
                float[] corner = corners.get(i);
                nx[i] = corner[5];
                ny[i] = corner[6];
                nz[i] = corner[7];
            }
            return new Quad(x, y, z, u, v, nx, ny, nz);
        }

        float[] a = corners.get(0);
        float[] b = corners.get(1);
        float[] c = corners.get(2);
        float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
        float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 1.0E-6F) {
            nx /= length;
            ny /= length;
            nz /= length;
        }
        float[] flatX = new float[n];
        float[] flatY = new float[n];
        float[] flatZ = new float[n];
        java.util.Arrays.fill(flatX, nx);
        java.util.Arrays.fill(flatY, ny);
        java.util.Arrays.fill(flatZ, nz);
        return new Quad(x, y, z, u, v, flatX, flatY, flatZ);
    }
}
