package org.ffp.hbm1201nuclear.client.armor;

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
 * Minimal runtime OBJ loader for the old {@code HFRWavefrontObject} armour models.
 *
 * <p>1.20.1 Forge only ships the baked {@code forge:obj} loader, which cannot render a single
 * named group; the old armour renderers needed exactly that (one OBJ holds helmet, chest, arms,
 * legs and boots). This parser keeps the parts the old loader used: {@code v/vt/vn/f}, {@code o/g}
 * groups and negative indices. Polygons are fan-triangulated.</p>
 *
 * <p>Vertices stay in the old model space (1/16 block, +Y down); the caller applies the part
 * transform and the 1/16 scale, matching {@code ModelRendererObj.render}.</p>
 */
public final class ArmorObj {

    private record Quad(float[] x, float[] y, float[] z, float[] u, float[] v,
                        float[] nx, float[] ny, float[] nz) {}

    private static final Map<ResourceLocation, ArmorObj> CACHE = new HashMap<>();
    private static final ArmorObj EMPTY = new ArmorObj(Map.of());

    private final Map<String, List<Quad>> groups;

    private ArmorObj(Map<String, List<Quad>> groups) {
        this.groups = groups;
    }

    /** Loads (and caches) an OBJ from the client resource pack. */
    public static ArmorObj get(ResourceLocation location) {
        ArmorObj cached = CACHE.get(location);
        if (cached != null) return cached;
        ArmorObj loaded = load(location);
        if (loaded == null) return EMPTY;
        CACHE.put(location, loaded);
        return loaded;
    }

    public boolean hasGroup(String name) {
        return groups.containsKey(name);
    }

    public int groupCount() {
        return groups.size();
    }

    public int quadCount() {
        int total = 0;
        for (List<Quad> quads : groups.values()) {
            total += quads.size();
        }
        return total;
    }

    /**
     * Appends one group to {@code consumer}. The pose must already contain the part rotation and
     * the 1/16 scale.
     */
    public void render(String group, PoseStack pose, VertexConsumer consumer,
                       int light, int overlay, float red, float green, float blue, float alpha) {
        List<Quad> quads = groups.get(group);
        if (quads == null) return;
        PoseStack.Pose last = pose.last();
        Matrix4f matrix = last.pose();
        Matrix3f normal = last.normal();
        for (Quad quad : quads) {
            int count = quad.x().length;
            // The armor render types use VertexFormat.Mode.QUADS; emit a degenerate fourth
            // vertex (v2, v2) so a triangle still lands as one quad primitive.
            for (int i = 0; i < 4; i++) {
                int corner = Math.min(i, count - 1);
                consumer.vertex(matrix, quad.x()[corner], quad.y()[corner], quad.z()[corner])
                    .color(red, green, blue, alpha)
                    .uv(quad.u()[corner], quad.v()[corner])
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(normal, quad.nx()[corner], quad.ny()[corner], quad.nz()[corner])
                    .endVertex();
            }
        }
    }

    // ------------------------------------------------------------------ parsing

    /** Returns {@code null} when the resource pack does not contain the file yet. */
    private static ArmorObj load(ResourceLocation location) {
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
                        case "o", "g" -> currentGroup = tokens.length > 1 ? tokens[1] : "default";
                        case "f" -> {
                            List<float[]> corners = new ArrayList<>();
                            for (int i = 1; i < tokens.length; i++) {
                                corners.add(parseCorner(tokens[i], vertices, texCoords, normals));
                            }
                            List<Quad> quads =
                                groups.computeIfAbsent(currentGroup, key -> new ArrayList<>());
                            // Fan triangulation keeps the old convex faces intact.
                            for (int i = 1; i + 1 < corners.size(); i++) {
                                quads.add(makeQuad(corners.get(0), corners.get(i),
                                    corners.get(i + 1)));
                            }
                        }
                        default -> {
                            // The old loader ignored `s` too (smoothing stayed on) and never
                            // used mtllib/usemtl: every group gets one texture.
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // A broken OBJ renders nothing; the client gate reports missing assets separately.
        }
        return new ArmorObj(groups);
    }

    /** Corner layout: x, y, z, u, v, nx, ny, nz. */
    private static float[] parseCorner(String token, List<float[]> vertices,
                                       List<float[]> texCoords, List<float[]> normals) {
        String[] parts = token.split("/", -1);
        float[] vertex = resolve(vertices, parts[0], 3);
        float[] tex = parts.length > 1 && !parts[1].isEmpty()
            ? resolve(texCoords, parts[1], 2) : new float[]{0.0F, 0.0F};
        // OBJ is bottom-left origin, Minecraft textures are top-left, so V is flipped; the
        // old HFRWavefrontObject did the same (`1 - v`).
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

    private static Quad makeQuad(float[] a, float[] b, float[] c) {
        int count = 3;
        float[] x = new float[count];
        float[] y = new float[count];
        float[] z = new float[count];
        float[] u = new float[count];
        float[] v = new float[count];
        float[][] corners = {a, b, c};
        for (int i = 0; i < count; i++) {
            x[i] = corners[i][0];
            y[i] = corners[i][1];
            z[i] = corners[i][2];
            u[i] = corners[i][3];
            v[i] = corners[i][4];
        }

        // Old HFRWavefrontObject kept smoothing on and ignored `s` lines, so it always used
        // the exported vertex normals when present (S_Face with smoothing = true).
        boolean useSmooth = (a[5] != 0.0F || a[6] != 0.0F || a[7] != 0.0F)
            && (b[5] != 0.0F || b[6] != 0.0F || b[7] != 0.0F)
            && (c[5] != 0.0F || c[6] != 0.0F || c[7] != 0.0F);
        if (useSmooth) {
            return new Quad(x, y, z, u, v,
                new float[]{a[5], b[5], c[5]},
                new float[]{a[6], b[6], c[6]},
                new float[]{a[7], b[7], c[7]});
        }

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
        float[] nxs = {nx, nx, nx};
        float[] nys = {ny, ny, ny};
        float[] nzs = {nz, nz, nz};
        return new Quad(x, y, z, u, v, nxs, nys, nzs);
    }
}
