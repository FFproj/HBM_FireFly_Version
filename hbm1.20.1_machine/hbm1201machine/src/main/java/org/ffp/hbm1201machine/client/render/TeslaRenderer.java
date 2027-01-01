package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201resource.common.blockentity.TeslaBlockEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;

/**
 * 1093: old {@code RenderTesla}. Draws {@code tesla.obj} translated to the block centre and turned
 * 180 degrees around Y with cutout/no-cull, then a jagged arc from the coil top to every synced
 * target. Old {@code BeamPronter} drew a wavy solid beam; the port draws a random-offset line
 * polyline with the same per-target endpoint.
 */
public final class TeslaRenderer implements BlockEntityRenderer<TeslaBlockEntity> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/tesla.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/tesla.png");

    public TeslaRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TeslaBlockEntity tesla, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (!model.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5D, 0.0D, 0.5D);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            model.renderAll(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                packedLight, packedOverlay);
            pose.popPose();
        }

        List<Vec3> targets = tesla.targets();
        if (targets.isEmpty()) return;

        Vec3 origin = new Vec3(0.5D, TeslaBlockEntity.ARC_HEIGHT, 0.5D);
        VertexConsumer consumer = buffers.getBuffer(RenderType.lines());
        long seed = (tesla.getLevel() == null ? 0L : tesla.getLevel().getGameTime()) / 2L;
        RandomSource rng = RandomSource.create(seed ^ tesla.getBlockPos().asLong());
        pose.pushPose();
        for (Vec3 absolute : targets) {
            Vec3 target = new Vec3(absolute.x - tesla.getBlockPos().getX(),
                absolute.y - tesla.getBlockPos().getY(),
                absolute.z - tesla.getBlockPos().getZ());
            drawArc(pose, consumer, origin, target, rng);
        }
        pose.popPose();
    }

    private static void drawArc(PoseStack pose, VertexConsumer consumer, Vec3 from, Vec3 to,
                                RandomSource rng) {
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        if (length < 1.0E-4D) return;
        int segments = Math.max(4, (int) (length * 5.0D));
        Vec3 dir = delta.scale(1.0D / length);
        Vec3 reference = Math.abs(dir.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D)
            : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 sideA = dir.cross(reference).normalize();
        Vec3 sideB = dir.cross(sideA).normalize();

        Vec3 previous = from;
        for (int i = 1; i <= segments; i++) {
            double t = i / (double) segments;
            Vec3 next = from.add(delta.scale(t));
            if (i < segments) {
                double amp = 0.34D;
                next = next.add(sideA.scale((rng.nextDouble() - 0.5D) * amp))
                    .add(sideB.scale((rng.nextDouble() - 0.5D) * amp));
            }
            drawLine(pose, consumer, previous, next);
            previous = next;
        }
    }

    private static void drawLine(PoseStack pose, VertexConsumer consumer, Vec3 a, Vec3 b) {
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        Vec3 delta = b.subtract(a);
        double length = delta.length();
        float nx = 0.0F;
        float ny = 1.0F;
        float nz = 0.0F;
        if (length > 1.0E-6D) {
            nx = (float) (delta.x / length);
            ny = (float) (delta.y / length);
            nz = (float) (delta.z / length);
        }
        consumer.vertex(matrix, (float) a.x, (float) a.y, (float) a.z)
            .color(0x80, 0x80, 0xFF, 255)
            .normal(normal, nx, ny, nz)
            .endVertex();
        consumer.vertex(matrix, (float) b.x, (float) b.y, (float) b.z)
            .color(0x80, 0x80, 0xFF, 255)
            .normal(normal, nx, ny, nz)
            .endVertex();
    }

    @Override
    public boolean shouldRender(TeslaBlockEntity tesla, Vec3 cameraPosition) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    public static void validate() {
        try {
            if (PanelObj.get(MODEL).isEmpty()) {
                org.slf4j.LoggerFactory.getLogger("hbm1201machine/tesla")
                    .warn("[tesla] missing OBJ {}", MODEL);
            }
            if (net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(TEXTURE).isEmpty()) {
                org.slf4j.LoggerFactory.getLogger("hbm1201machine/tesla")
                    .warn("[tesla] missing texture {}", TEXTURE);
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("hbm1201machine/tesla")
                .warn("[tesla] validation failed: {}", e.toString());
        }
    }
}
