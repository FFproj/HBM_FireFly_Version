package org.ffp.hbm1201machine.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.fireflytech.core.client.machine.GroupModelProvider;
import com.fireflytech.core.client.render.MachineRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.door.LegacyDoorBlock;
import org.ffp.hbm1201machine.common.door.LegacyDoorBlockEntity;
import org.ffp.hbm1201machine.common.door.LegacyDoorDecl;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders the old DoorDecl OBJ groups with the original renderer transforms. All groups are baked
 * as separate group models (the master block model has no static quads); progress 0..1 comes from
 * the block entity's client-side interpolation.
 */
public final class LegacyDoorRenderer implements BlockEntityRenderer<LegacyDoorBlockEntity> {

    private static final RenderType CUTOUT = RenderType.cutout();
    private static final RenderType NO_CULL = MachineRenderTypes.cutoutNoCull();
    private static SealAnim sealAnim;

    public LegacyDoorRenderer(BlockEntityRendererProvider.Context context) {
    }

    private record SealAnim(int frames, Map<String, float[]> groups) {}

    @Override
    public boolean shouldRenderOffScreen(LegacyDoorBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(LegacyDoorBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int overlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof LegacyDoorBlock door)) return;
        BakedModel blockModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        if (!(blockModel instanceof GroupModelProvider provider)) return;
        String id = door.decl().id;
        Direction facing = state.getValue(LegacyDoorBlock.FACING);
        float p = Mth.clamp(be.renderProgress(partialTick), 0.0F, 1.0F);
        float angle = id.equals("blast_door")
            ? (facing.getAxis() == Direction.Axis.Z ? 270.0F : 180.0F)
            : LegacyDoorDecl.glAngle(facing);
        RenderType type = noCull(id) ? NO_CULL : CUTOUT;

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        switch (id) {
            case "fire_door" -> {
                pose.mulPose(Axis.YP.rotationDegrees(90.0F));
                pose.translate(-0.5D, 0.0D, 0.0D);
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                pose.translate(0.0D, p * 2.75D, 0.0D);
                draw(provider, state, "Door", pose, buffers, packedLight, overlay, type);
            }
            case "secure_access_door" -> {
                pose.translate(0.0D, 1.0D, 0.0D);
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                pose.translate(0.0D, p * 3.5D, 0.0D);
                draw(provider, state, "Door", pose, buffers, packedLight, overlay, type);
            }
            case "sliding_seal_door" -> {
                pose.translate(0.5D, 0.0D, 0.0D);
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                pose.translate(0.0D, 0.0D, smooth(p) * 0.9D);
                draw(provider, state, "Door", pose, buffers, packedLight, overlay, type);
            }
            case "qe_containment" -> {
                pose.translate(0.25D, 0.0D, 0.0D);
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                pose.translate(0.0D, p * 2.25D, 0.0D);
                draw(provider, state, "Door", pose, buffers, packedLight, overlay, type);
            }
            case "sliding_blast_door" -> {
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                double open = p * 2.125D;
                float lock = 90.0F + 90.0F * p;
                pose.pushPose();
                pose.translate(0.0D, 0.0D, open);
                draw(provider, state, "LeftDoor", pose, buffers, packedLight, overlay, type);
                pose.pushPose();
                pose.translate(0.0D, 1.8125D, 0.0D);
                pose.mulPose(Axis.XP.rotationDegrees(lock));
                pose.translate(0.0D, -1.8125D, 0.0D);
                draw(provider, state, "RightLock", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                pose.popPose();
                pose.pushPose();
                pose.translate(0.0D, 0.0D, -open);
                draw(provider, state, "RightDoor", pose, buffers, packedLight, overlay, type);
                pose.pushPose();
                pose.translate(0.0D, 1.8125D, 0.0D);
                pose.mulPose(Axis.XP.rotationDegrees(lock));
                pose.translate(0.0D, -1.8125D, 0.0D);
                draw(provider, state, "LeftLock", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                pose.popPose();
            }
            case "cargo_door" -> {
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                float top = Mth.clamp((p - 0.5F) / 0.5F, 0.0F, 1.0F);
                pose.pushPose();
                pose.translate(0.0D, top, 0.0D);
                draw(provider, state, "DoorTop", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                pose.pushPose();
                pose.translate(0.0D, p * 2.0D, 0.0D);
                draw(provider, state, "DoorBot", pose, buffers, packedLight, overlay, type);
                pose.popPose();
            }
            case "vault_door" -> {
                float pull = sinFull(Mth.clamp(p / (1.0F / 3.0F), 0.0F, 1.0F));
                float slide = Mth.clamp((p - 1.0F / 3.0F) / (2.0F / 3.0F), 0.0F, 1.0F);
                double slideBlocks = slide * 5.0D;
                float roll = (float) (360.0D * slideBlocks / (4.25D * Math.PI));
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                pose.translate(-pull, 0.0D, slideBlocks);
                pose.translate(0.0D, 2.5D, 0.0D);
                pose.mulPose(Axis.XP.rotationDegrees(roll));
                pose.translate(0.0D, -2.5D, 0.0D);
                draw(provider, state, "Door", pose, buffers, packedLight, overlay, type);
                draw(provider, state, "Label", pose, buffers, packedLight, overlay, type);
            }
            case "qe_sliding_door" -> {
                pose.translate(0.53125D, 0.001D, 0.5D);
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                double open = p * 0.95D;
                pose.pushPose();
                pose.translate(0.0D, 0.0D, open);
                draw(provider, state, "Left", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                pose.pushPose();
                pose.translate(0.0D, 0.0D, -open);
                draw(provider, state, "Right", pose, buffers, packedLight, overlay, type);
                pose.popPose();
            }
            case "round_airlock_door" -> {
                pose.translate(0.0D, 0.0D, 0.5D);
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                double open = p * 1.5D;
                pose.pushPose();
                pose.translate(0.0D, 0.0D, open);
                draw(provider, state, "Left", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                pose.pushPose();
                pose.translate(0.0D, 0.0D, -open);
                draw(provider, state, "Right", pose, buffers, packedLight, overlay, type);
                pose.popPose();
            }
            case "large_vehicle_door" -> {
                pose.mulPose(Axis.YP.rotationDegrees(90.0F));
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                pose.pushPose();
                pose.translate(-3.0D * p, 0.0D, 0.0D);
                draw(provider, state, "Left", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                pose.pushPose();
                pose.translate(3.0D * p, 0.0D, 0.0D);
                draw(provider, state, "Right", pose, buffers, packedLight, overlay, type);
                pose.popPose();
            }
            case "water_door" -> {
                float rot = 120.0F * p;
                float bolt = p;
                pose.translate(0.375D, 0.0D, 0.0D);
                pose.mulPose(Axis.YP.rotationDegrees(90.0F));
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                pose.translate(-1.1875D, 0.0D, 0.0D);
                pose.mulPose(Axis.YP.rotationDegrees(-rot));
                pose.translate(1.1875D, 0.0D, 0.0D);
                draw(provider, state, "Door_Cube.003", pose, buffers, packedLight, overlay, type);
                pose.pushPose();
                pose.translate(-0.4D * bolt, 0.0D, 0.0D);
                draw(provider, state, "Bolts", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                pose.pushPose();
                pose.translate(0.40625D, 2.28125D, 0.0D);
                pose.mulPose(Axis.ZP.rotationDegrees(bolt * 360.0F));
                pose.translate(-0.40625D, -2.28125D, 0.0D);
                draw(provider, state, "Top", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                pose.pushPose();
                pose.translate(0.40625D, 0.71875D, 0.0D);
                pose.mulPose(Axis.ZP.rotationDegrees(bolt * 360.0F));
                pose.translate(-0.40625D, -0.71875D, 0.0D);
                draw(provider, state, "Bottom", pose, buffers, packedLight, overlay, type);
                pose.popPose();
            }
            case "silo_hatch", "silo_hatch_large" -> {
                draw(provider, state, "Frame", pose, buffers, packedLight, overlay, type);
                float openTicks = p * 60.0F;
                float lift = 0.25F * smooth(Mth.clamp(openTicks / 10.0F, 0.0F, 1.0F));
                float hinge = -240.0F * smooth(Mth.clamp((openTicks - 20.0F) / 80.0F, 0.0F, 1.0F));
                float pivotZ = id.equals("silo_hatch") ? -1.875F : -2.875F;
                pose.pushPose();
                pose.translate(0.0D, 0.875D, pivotZ);
                pose.mulPose(Axis.XP.rotationDegrees(hinge));
                pose.translate(0.0D, -0.875D + lift, -pivotZ);
                draw(provider, state, "Hatch", pose, buffers, packedLight, overlay, type);
                pose.popPose();
            }
            case "blast_door" -> {
                float timer = 5.0F * (1.0F - p);
                draw(provider, state, "Base", pose, buffers, packedLight, overlay, type);
                pose.pushPose();
                pose.translate(0.0D, 3.0D, 0.0D);
                draw(provider, state, "Block", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                float baseY = 5.0F - timer;
                pose.pushPose();
                pose.translate(0.0D, baseY, 0.0D);
                draw(provider, state, "Tooth", pose, buffers, packedLight, overlay, type);
                pose.popPose();
                for (int j = 1; j <= 4; j++) {
                    if (timer > j) {
                        pose.pushPose();
                        pose.translate(0.0D, baseY + (j - 1), 0.0D);
                        draw(provider, state, "Slider", pose, buffers, packedLight, overlay, type);
                        pose.popPose();
                    }
                }
            }
            case "transition_seal" -> {
                pose.translate(0.0D, 0.0D, 0.5D);
                SealAnim anim = sealAnim();
                if (anim != null) {
                    int frame = Math.round(p * (anim.frames - 1));
                    for (var entry : anim.groups.entrySet()) {
                        float[] data = entry.getValue();
                        Matrix4f matrix = new Matrix4f().set(data, frame * 16);
                        pose.pushPose();
                        pose.mulPoseMatrix(matrix);
                        draw(provider, state, entry.getKey(), pose, buffers, packedLight, overlay, type);
                        pose.popPose();
                    }
                }
            }
            default -> {
                // Unknown id: no animation groups.
            }
        }
        pose.popPose();
    }

    private static boolean noCull(String id) {
        return switch (id) {
            case "sliding_blast_door", "qe_sliding_door", "round_airlock_door",
                 "large_vehicle_door", "blast_door" -> true;
            default -> false;
        };
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    private static float sinFull(float t) {
        return (float) ((-Math.cos(t * Math.PI) + 1.0D) / 2.0D);
    }

    private static void draw(GroupModelProvider provider, BlockState state, String group,
                             PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                             RenderType type) {
        BakedModel model = provider.groupModel(group);
        if (model == null) return;
        VertexConsumer consumer = buffers.getBuffer(type);
        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> quads = new ArrayList<>();
        quads.addAll(model.getQuads(state, null, random, ModelData.EMPTY, type));
        for (Direction direction : Direction.values()) {
            quads.addAll(model.getQuads(state, direction, random, ModelData.EMPTY, type));
        }
        PoseStack.Pose last = pose.last();
        for (BakedQuad quad : quads) {
            consumer.putBulkData(last, quad, 1.0F, 1.0F, 1.0F, 1.0F, light, overlay, true);
        }
    }

    private static SealAnim sealAnim() {
        if (sealAnim != null) return sealAnim;
        ResourceLocation location = new ResourceLocation(Hbm1201machine.MODID,
            "models/doors/seal_anim.json");
        try {
            Resource resource = Minecraft.getInstance().getResourceManager()
                .getResource(location).orElse(null);
            if (resource == null) return null;
            try (Reader reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                int frames = root.get("frames").getAsInt();
                Map<String, float[]> groups = new HashMap<>();
                JsonObject groupsJson = root.getAsJsonObject("groups");
                for (var entry : groupsJson.entrySet()) {
                    JsonArray frameArray = entry.getValue().getAsJsonArray();
                    float[] data = new float[frameArray.size() * 16];
                    for (int i = 0; i < frameArray.size(); i++) {
                        JsonArray matrix = frameArray.get(i).getAsJsonArray();
                        for (int j = 0; j < 16; j++) {
                            data[i * 16 + j] = matrix.get(j).getAsFloat();
                        }
                    }
                    groups.put(entry.getKey(), data);
                }
                sealAnim = new SealAnim(frames, Map.copyOf(groups));
                return sealAnim;
            }
        } catch (Exception e) {
            Hbm1201machine.LOGGER.warn("[legacy-door] cannot load seal animation: {}", e.toString());
            return null;
        }
    }
}
