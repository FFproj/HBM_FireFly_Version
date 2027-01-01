package org.ffp.hbm1201nuclear.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * The static 320-triangle icosphere from the old {@code sphere_new.obj}, shared by the Blue Rinse
 * and F.L.E.I.J.A. cloud renderers.
 *
 * <p>Generated once into a flat {@code float[]} of triangle vertices (unit radius). Emitting a
 * pass allocates nothing; each cloud is just a pose scale plus a colour.</p>
 */
public final class IcosphereMesh {

    /** Flat triangle list, three vertices per triangle, unit radius. */
    public static final float[] TRIANGLES = buildIcosphere();

    private IcosphereMesh() {}

    /** Emits the whole mesh at {@code scale} with one colour. */
    public static void emit(VertexConsumer consumer, Matrix4f matrix, float scale,
                            float red, float green, float blue, float alpha) {
        for (int i = 0; i < TRIANGLES.length; i += 3) {
            consumer.vertex(matrix,
                    TRIANGLES[i] * scale, TRIANGLES[i + 1] * scale, TRIANGLES[i + 2] * scale)
                .color(red, green, blue, alpha)
                .endVertex();
        }
    }

    /** Icosahedron subdivided twice: 20 × 4² = 320 triangles, unit radius. */
    private static float[] buildIcosphere() {
        float t = (float) ((1.0D + Math.sqrt(5.0D)) / 2.0D);
        float[][] vertices = {
            {-1, t, 0}, {1, t, 0}, {-1, -t, 0}, {1, -t, 0},
            {0, -1, t}, {0, 1, t}, {0, -1, -t}, {0, 1, -t},
            {t, 0, -1}, {t, 0, 1}, {-t, 0, -1}, {-t, 0, 1}
        };
        for (float[] vertex : vertices) {
            normalize(vertex);
        }
        int[][] faces = {
            {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
            {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
            {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
            {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
        };
        List<float[]> triangles = new ArrayList<>(320);
        for (int[] face : faces) {
            subdivide(vertices[face[0]], vertices[face[1]], vertices[face[2]], 2, triangles);
        }
        float[] mesh = new float[triangles.size() * 3];
        for (int i = 0; i < triangles.size(); i++) {
            System.arraycopy(triangles.get(i), 0, mesh, i * 3, 3);
        }
        return mesh;
    }

    private static void subdivide(float[] a, float[] b, float[] c, int depth,
                                  List<float[]> out) {
        if (depth == 0) {
            out.add(a);
            out.add(b);
            out.add(c);
            return;
        }
        float[] ab = midpoint(a, b);
        float[] bc = midpoint(b, c);
        float[] ca = midpoint(c, a);
        subdivide(a, ab, ca, depth - 1, out);
        subdivide(ab, b, bc, depth - 1, out);
        subdivide(ca, bc, c, depth - 1, out);
        subdivide(ab, bc, ca, depth - 1, out);
    }

    private static float[] midpoint(float[] a, float[] b) {
        float[] mid = {(a[0] + b[0]) * 0.5F, (a[1] + b[1]) * 0.5F, (a[2] + b[2]) * 0.5F};
        normalize(mid);
        return mid;
    }

    private static void normalize(float[] vertex) {
        float length = Mth.sqrt(vertex[0] * vertex[0] + vertex[1] * vertex[1]
            + vertex[2] * vertex[2]);
        vertex[0] /= length;
        vertex[1] /= length;
        vertex[2] /= length;
    }
}
