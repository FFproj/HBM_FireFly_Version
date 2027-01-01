package org.ffp.hbm1201nuclear.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201nuclear.common.entity.FalloutRainEntity;
import org.joml.Matrix4f;

/**
 * Old {@code RenderFallout}: falling ash streaks around the player while inside the fallout
 * radius. The old renderer drew 5–10 layers of vertical quads with {@code fallout.png}; this port
 * draws a 11×11 column grid with the same texture, camera-facing in view space.
 */
public class FalloutRainRenderer extends EntityRenderer<FalloutRainEntity> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201nuclear", "textures/entity/fallout.png");
    private static final RenderType TYPE = NukeCloudRenderTypes.cloud(TEXTURE);

    private final float[] view = new float[3];

    public FalloutRainRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FalloutRainEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;

        Vec3 camera = this.entityRenderDispatcher.camera.getPosition();
        double distance = Math.sqrt(camera.distanceToSqr(
            entity.getX(), entity.getY(), entity.getZ()));
        if (distance > entity.getScale()) return;

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer buffer = buffers.getBuffer(TYPE);
        double playerX = minecraft.player.getX();
        double playerZ = minecraft.player.getZ();
        double playerY = minecraft.player.getY();
        int centerX = Mth.floor(playerX);
        int centerZ = Mth.floor(playerZ);
        int range = 5;
        float time = minecraft.level.getGameTime() + partialTick;

        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                int x = centerX + dx;
                int z = centerZ + dz;
                if (!minecraft.level.hasChunkAt(new net.minecraft.core.BlockPos(x, 0, z))) continue;

                int ground = minecraft.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                float bottom = ground;
                float top = (float) Math.max(ground, playerY + 6.0D);
                if (top <= bottom) continue;

                float columnDistance = (float) Math.hypot(x + 0.5D - playerX, z + 0.5D - playerZ);
                float alpha = Mth.clamp(1.0F - columnDistance / (range + 1.0F), 0.2F, 0.9F) * 0.75F;

                transform(matrix,
                    (float) (x + 0.5D - entity.getX()),
                    (float) ((bottom + top) * 0.5D - entity.getY()),
                    (float) (z + 0.5D - entity.getZ()), this.view);

                float halfWidth = 0.35F;
                float halfHeight = (top - bottom) * 0.5F;
                float v0 = (time * 0.06F + bottom * 0.25F) % 1.0F;
                float v1 = v0 + 0.5F;

                emitStreak(buffer, this.view, halfWidth, halfHeight, v0, v1, alpha);
            }
        }
    }

    private static void transform(Matrix4f matrix, float x, float y, float z, float[] out) {
        out[0] = matrix.m00() * x + matrix.m10() * y + matrix.m20() * z + matrix.m30();
        out[1] = matrix.m01() * x + matrix.m11() * y + matrix.m21() * z + matrix.m31();
        out[2] = matrix.m02() * x + matrix.m12() * y + matrix.m22() * z + matrix.m32();
    }

    private static void emitStreak(VertexConsumer buffer, float[] center,
                                   float halfWidth, float halfHeight, float v0, float v1,
                                   float alpha) {
        float x = center[0];
        float y = center[1];
        float z = center[2];
        vertex(buffer, x - halfWidth, y - halfHeight, z, 1.0F, v1, alpha);
        vertex(buffer, x - halfWidth, y + halfHeight, z, 1.0F, v0, alpha);
        vertex(buffer, x + halfWidth, y + halfHeight, z, 0.0F, v0, alpha);
        vertex(buffer, x + halfWidth, y - halfHeight, z, 0.0F, v1, alpha);
    }

    private static void vertex(VertexConsumer buffer, float x, float y, float z,
                               float u, float v, float alpha) {
        buffer.vertex(x, y, z).color(0.92F, 0.9F, 0.86F, alpha).uv(u, v).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(FalloutRainEntity entity) {
        return TEXTURE;
    }
}
