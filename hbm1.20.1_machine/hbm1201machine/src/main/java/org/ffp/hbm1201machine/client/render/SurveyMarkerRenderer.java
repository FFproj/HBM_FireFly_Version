package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.network.SurveyMarkerPacket;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Old {@code RenderOverhead.renderMarkers}: colored wireframe box at the marked block plus a
 * billboard label, both drawn through walls (no depth test). Used by the survey scanner's
 * bedrock-oil markers. Markers expire after their millisecond lifetime or when the player moves
 * beyond the old 300-block range.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class SurveyMarkerRenderer {

    private record Marker(BlockPos pos, int color, String label, long expiresAtMs,
                          double maxDist) {
    }

    private static final Map<BlockPos, Marker> MARKERS = new LinkedHashMap<>();
    private static ResourceKey<Level> lastDimension;

    private static final RenderType MARKER_LINES = RenderType.create(
        "hbm1201machine:survey_marker_lines",
        DefaultVertexFormat.POSITION_COLOR,
        VertexFormat.Mode.LINES,
        256, false, true,
        RenderType.CompositeState.builder()
            .setShaderState(new RenderStateShard.ShaderStateShard(
                GameRenderer::getPositionColorShader))
            .setDepthTestState(new RenderStateShard.DepthTestStateShard("always", 519))
            .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
            .setCullState(new RenderStateShard.CullStateShard(false))
            .createCompositeState(false));

    private SurveyMarkerRenderer() {
    }

    /** Client packet entry point; replaces the marker at the same block like the old map. */
    public static void receive(SurveyMarkerPacket packet) {
        long expiresAt = packet.expiresMillis() > 0
            ? System.currentTimeMillis() + packet.expiresMillis() : 0L;
        MARKERS.put(packet.pos(), new Marker(packet.pos(), packet.color(),
            packet.label() == null ? "" : packet.label(), expiresAt, packet.maxDist()));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) return;

        if (lastDimension != null && !level.dimension().equals(lastDimension)) {
            MARKERS.clear();
        }
        lastDimension = level.dimension();
        prune(player, System.currentTimeMillis());
        if (MARKERS.isEmpty()) return;

        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer lines = buffers.getBuffer(MARKER_LINES);
        for (Marker marker : MARKERS.values()) {
            float red = ((marker.color() >> 16) & 0xFF) / 255.0F;
            float green = ((marker.color() >> 8) & 0xFF) / 255.0F;
            float blue = (marker.color() & 0xFF) / 255.0F;
            drawBox(lines, matrix, marker.pos(), red, green, blue, 1.0F);
        }
        buffers.endBatch(MARKER_LINES);

        // Old labels were only drawn within 100 blocks, clamped to 16 blocks along the view ray so
        // they stay readable, and appended the distance when the crosshair looked straight at them.
        Vec3 look = player.getLookAngle().normalize();
        for (Marker marker : MARKERS.values()) {
            if (marker.label().isEmpty()) continue;
            Vec3 center = Vec3.atCenterOf(marker.pos());
            Vec3 to = center.subtract(cam);
            double dist = to.length();
            if (dist < 1.0E-4D || dist > 100.0D) continue;

            Vec3 dir = to.normalize();
            double shown = Math.min(dist, 16.0D);
            Vec3 labelPos = cam.add(dir.scale(shown)).add(0.0D, 1.0D, 0.0D);
            String label = marker.label();
            if (Math.abs(look.x - dir.x) + Math.abs(look.y - dir.y)
                + Math.abs(look.z - dir.z) < 0.15D) {
                label = label + " " + (int) dist + "m";
            }

            pose.pushPose();
            pose.translate(labelPos.x - cam.x, labelPos.y - cam.y, labelPos.z - cam.z);
            pose.mulPose(camera.rotation());
            pose.scale(-0.025F, -0.025F, 0.025F);
            Font font = mc.font;
            float width = -font.width(label) / 2.0F;
            font.drawInBatch(label, width, 0.0F, readableColor(marker.color()), true,
                pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0x40000000, 0xF000F0);
            pose.popPose();
        }
        buffers.endBatch();
        pose.popPose();
    }

    private static void prune(Player player, long now) {
        Iterator<Map.Entry<BlockPos, Marker>> iterator = MARKERS.entrySet().iterator();
        while (iterator.hasNext()) {
            Marker marker = iterator.next().getValue();
            if (marker.expiresAtMs() > 0 && now > marker.expiresAtMs()) {
                iterator.remove();
                continue;
            }
            if (marker.maxDist() > 0.0D) {
                double distSq = player.distanceToSqr(Vec3.atCenterOf(marker.pos()));
                if (distSq > marker.maxDist() * marker.maxDist()) iterator.remove();
            }
        }
    }

    /** The old black marker colour would be unreadable as text; brighten only the label. */
    private static int readableColor(int color) {
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        double luminance = 0.299D * red + 0.587D * green + 0.114D * blue;
        return luminance < 64.0D ? 0xFFFFFF : color;
    }

    private static void drawBox(VertexConsumer consumer, Matrix4f matrix, BlockPos pos,
                                float red, float green, float blue, float alpha) {
        float x0 = pos.getX();
        float y0 = pos.getY();
        float z0 = pos.getZ();
        float x1 = x0 + 1.0F;
        float y1 = y0 + 1.0F;
        float z1 = z0 + 1.0F;
        // 12 cube edges as 24 line vertices.
        line(consumer, matrix, x0, y0, z0, x1, y0, z0, red, green, blue, alpha);
        line(consumer, matrix, x1, y0, z0, x1, y0, z1, red, green, blue, alpha);
        line(consumer, matrix, x1, y0, z1, x0, y0, z1, red, green, blue, alpha);
        line(consumer, matrix, x0, y0, z1, x0, y0, z0, red, green, blue, alpha);
        line(consumer, matrix, x0, y1, z0, x1, y1, z0, red, green, blue, alpha);
        line(consumer, matrix, x1, y1, z0, x1, y1, z1, red, green, blue, alpha);
        line(consumer, matrix, x1, y1, z1, x0, y1, z1, red, green, blue, alpha);
        line(consumer, matrix, x0, y1, z1, x0, y1, z0, red, green, blue, alpha);
        line(consumer, matrix, x0, y0, z0, x0, y1, z0, red, green, blue, alpha);
        line(consumer, matrix, x1, y0, z0, x1, y1, z0, red, green, blue, alpha);
        line(consumer, matrix, x1, y0, z1, x1, y1, z1, red, green, blue, alpha);
        line(consumer, matrix, x0, y0, z1, x0, y1, z1, red, green, blue, alpha);
    }

    private static void line(VertexConsumer consumer, Matrix4f matrix,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float red, float green, float blue, float alpha) {
        consumer.vertex(matrix, x0, y0, z0).color(red, green, blue, alpha).endVertex();
        consumer.vertex(matrix, x1, y1, z1).color(red, green, blue, alpha).endVertex();
    }
}
