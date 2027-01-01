package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.api.render.MachineRenderState;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;
import org.joml.Matrix4f;

/**
 * Old {@code RenderLaserMiner}: the Pivot yaws toward the target and the Laser group pitches; while
 * a block is being mined ({@code beam}, aux[3]) three red spiral beams run from the emitter to the
 * target (an approximation of {@code BeamPronter.prontBeam}).
 *
 * <p>Target offsets arrive in aux[0..2] as {@code target - master + 64}. The emitter is the model
 * point (0.5, -2.5, 0.5); the old renderer's {@code vy = ty - y + 3} matches
 * {@code ty + 0.5 - (pos.y - 2.5)}.
 */
public final class LaserAimController implements AnimationController {

    private static final int TARGET_BIAS = 64;
    private static final float EMITTER_Y = -2.5F;
    private static final int BEAM_SEGMENTS = 24;
    private static final double BEAM_RADIUS = 0.075D;
    private static final double BEAM_WIDTH = 0.03D;
    private static final float[] BEAM_COLOR = {0.63F, 0.0F, 0.0F, 0.85F};

    private final String group;

    public LaserAimController(String group) {
        this.group = group;
    }

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup(group);
        if (spec == null) return;

        MachineRenderState state = context.state();
        BlockPos pos = context.pos();
        int tx = pos.getX() + state.aux(0) - TARGET_BIAS;
        int ty = pos.getY() + state.aux(1) - TARGET_BIAS;
        int tz = pos.getZ() + state.aux(2) - TARGET_BIAS;

        double vx = tx - pos.getX();
        double vy = ty - pos.getY() + 3.0D;
        double vz = tz - pos.getZ();
        double yaw = Math.toDegrees(Math.atan2(vx, vz));
        double horizontal = Math.sqrt(vx * vx + vz * vz);
        double pitch = Math.toDegrees(Math.atan2(vy, horizontal));

        // Yaw pivot is the block centre (invariant under the blockstate rotation).
        float[] hinge = ControllerUtil.pivot(context, spec);

        context.pushPose();
        try {
            context.pose().translate(0.5D, 0.0D, 0.5D);
            ControllerUtil.rotate(context.pose(), Direction.Axis.Y, (float) yaw);
            context.pose().translate(-0.5D, 0.0D, -0.5D);

            if ("Laser".equals(group)) {
                // Old: glTranslated(0,-1,0); glRotated(pitch+90, -1,0,0); glTranslated(0,1,0)
                context.pose().translate(hinge[0], hinge[1], hinge[2]);
                ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec),
                    (float) -(pitch + 90.0D));
                context.pose().translate(-hinge[0], -hinge[1], -hinge[2]);
            }
            context.renderGroup(group);
        } finally {
            context.popPose();
        }

        if ("Laser".equals(group) && state.aux(3) != 0) {
            drawBeam(context,
                0.5D, EMITTER_Y, 0.5D,
                tx - pos.getX() + 0.5D, ty - pos.getY() + 0.5D, tz - pos.getZ() + 0.5D,
                context.time());
        }
    }

    /**
     * Three rotating spiral ribbons from the emitter to the target. Uses the vanilla lightning
     * render type (position+colour, additive), so no extra texture is needed.
     */
    private static void drawBeam(AnimationContext context, double sx, double sy, double sz,
                                 double ex, double ey, double ez, double time) {
        double dx = ex - sx;
        double dy = ey - sy;
        double dz = ez - sz;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 0.05D) return;
        double ux = dx / length;
        double uy = dy / length;
        double uz = dz / length;

        // Orthonormal basis perpendicular to the beam.
        double bx = -uz;
        double bz = ux;
        double blen = Math.sqrt(bx * bx + bz * bz);
        if (blen < 1.0E-4D) {
            bx = 1.0D;
            bz = 0.0D;
            blen = 1.0D;
        }
        bx /= blen;
        bz /= blen;
        double by = 0.0D;
        // v = dir x u
        double vx = uy * bz - uz * by;
        double vy = uz * bx - ux * bz;
        double vz = ux * by - uy * bx;

        VertexConsumer consumer = context.buffers().getBuffer(RenderType.lightning());
        Matrix4f matrix = context.pose().last().pose();

        for (int strand = 0; strand < 3; strand++) {
            double phase = Math.toRadians(-time * 25.0D + strand * 120.0D);
            double prevX = 0.0D;
            double prevY = 0.0D;
            double prevZ = 0.0D;
            double prevWx = 0.0D;
            double prevWy = 0.0D;
            double prevWz = 0.0D;
            double prevCx = 0.0D;
            double prevCy = 0.0D;
            double prevCz = 0.0D;
            for (int i = 0; i <= BEAM_SEGMENTS; i++) {
                double t = (double) i / BEAM_SEGMENTS;
                double angle = phase + t * Math.toRadians(720.0D);
                double cos = Math.cos(angle);
                double sin = Math.sin(angle);
                double px = sx + dx * t + (bx * cos + vx * sin) * BEAM_RADIUS;
                double py = sy + dy * t + (by * cos + vy * sin) * BEAM_RADIUS;
                double pz = sz + dz * t + (bz * cos + vz * sin) * BEAM_RADIUS;
                // Two crossed width directions: a flat ribbon is edge-on when viewed along the
                // beam (the mining laser fires downward), the cross keeps it visible obliquely.
                double wx = (bx * sin - vx * cos) * BEAM_WIDTH;
                double wy = (by * sin - vy * cos) * BEAM_WIDTH;
                double wz = (bz * sin - vz * cos) * BEAM_WIDTH;
                double cx = (bx * cos + vx * sin) * BEAM_WIDTH;
                double cy = (by * cos + vy * sin) * BEAM_WIDTH;
                double cz = (bz * cos + vz * sin) * BEAM_WIDTH;
                if (i > 0) {
                    // Both windings: the lightning render type culls back faces.
                    ribbon(consumer, matrix,
                        prevX, prevY, prevZ, prevWx, prevWy, prevWz,
                        px, py, pz, wx, wy, wz);
                    ribbon(consumer, matrix,
                        prevX, prevY, prevZ, prevCx, prevCy, prevCz,
                        px, py, pz, cx, cy, cz);
                }
                prevX = px;
                prevY = py;
                prevZ = pz;
                prevWx = wx;
                prevWy = wy;
                prevWz = wz;
                prevCx = cx;
                prevCy = cy;
                prevCz = cz;
            }
        }

        // End-point glows: a three-plane cross is visible from every angle, including looking
        // straight down the beam where the ribbons are edge-on.
        cross(consumer, matrix, ex, ey, ez, 0.18D, 1.0F, 0.22F, 0.12F, 0.9F);
        cross(consumer, matrix, sx, sy, sz, 0.12D, 1.0F, 0.22F, 0.12F, 0.8F);
    }

    private static void ribbon(VertexConsumer consumer, Matrix4f matrix,
                               double x0, double y0, double z0,
                               double wx0, double wy0, double wz0,
                               double x1, double y1, double z1,
                               double wx1, double wy1, double wz1) {
        quad(consumer, matrix,
            x0 - wx0, y0 - wy0, z0 - wz0,
            x0 + wx0, y0 + wy0, z0 + wz0,
            x1 + wx1, y1 + wy1, z1 + wz1,
            x1 - wx1, y1 - wy1, z1 - wz1);
        quad(consumer, matrix,
            x1 - wx1, y1 - wy1, z1 - wz1,
            x1 + wx1, y1 + wy1, z1 + wz1,
            x0 + wx0, y0 + wy0, z0 + wz0,
            x0 - wx0, y0 - wy0, z0 - wz0);
    }

    /** Three axis-aligned quads centred on (x,y,z), double-sided. */
    private static void cross(VertexConsumer consumer, Matrix4f matrix,
                              double x, double y, double z, double size,
                              float red, float green, float blue, float alpha) {
        float[] color = {red, green, blue, alpha};
        // XZ plane (visible from above/below)
        crossQuad(consumer, matrix, color,
            x - size, y, z - size, x + size, y, z - size,
            x + size, y, z + size, x - size, y, z + size);
        // XY plane (visible from north/south)
        crossQuad(consumer, matrix, color,
            x - size, y - size, z, x + size, y - size, z,
            x + size, y + size, z, x - size, y + size, z);
        // YZ plane (visible from east/west)
        crossQuad(consumer, matrix, color,
            x, y - size, z - size, x, y - size, z + size,
            x, y + size, z + size, x, y + size, z - size);
    }

    private static void crossQuad(VertexConsumer consumer, Matrix4f matrix, float[] color,
                                  double x0, double y0, double z0,
                                  double x1, double y1, double z1,
                                  double x2, double y2, double z2,
                                  double x3, double y3, double z3) {
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 0) {
                vertex(consumer, matrix, color, x0, y0, z0);
                vertex(consumer, matrix, color, x1, y1, z1);
                vertex(consumer, matrix, color, x2, y2, z2);
                vertex(consumer, matrix, color, x3, y3, z3);
            } else {
                vertex(consumer, matrix, color, x3, y3, z3);
                vertex(consumer, matrix, color, x2, y2, z2);
                vertex(consumer, matrix, color, x1, y1, z1);
                vertex(consumer, matrix, color, x0, y0, z0);
            }
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix,
                             double x0, double y0, double z0,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             double x3, double y3, double z3) {
        vertex(consumer, matrix, x0, y0, z0);
        vertex(consumer, matrix, x1, y1, z1);
        vertex(consumer, matrix, x2, y2, z2);
        vertex(consumer, matrix, x3, y3, z3);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix,
                               double x, double y, double z) {
        vertex(consumer, matrix, BEAM_COLOR, x, y, z);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float[] color,
                               double x, double y, double z) {
        consumer.vertex(matrix, (float) x, (float) y, (float) z)
            .color(color[0], color[1], color[2], color[3])
            .endVertex();
    }
}
