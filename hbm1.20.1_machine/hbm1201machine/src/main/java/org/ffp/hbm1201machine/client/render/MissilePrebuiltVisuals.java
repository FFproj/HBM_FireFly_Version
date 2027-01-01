package org.ffp.hbm1201machine.client.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.item.ItemMissile;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Item → (OBJ, texture, height) table for the 28 pre-assembled missiles, transcribed from the old
 * {@code ItemRenderMissileGeneric.init()} mapping. Several missiles share one hull and differ only
 * by texture (the v2/strong/huge/atlas/micro families).
 *
 * <p>The old entity renderers drew the same OBJ at authored size (up to 14 blocks for the atlas),
 * so no scale factor is stored: {@code height} is only used by the GUI preview.</p>
 */
public final class MissilePrebuiltVisuals {

    private static final Logger LOGGER = LoggerFactory.getLogger("hbm1201machine/missile");

    public record Visual(ResourceLocation model, ResourceLocation texture, float height) {
    }

    private static final ResourceLocation TABLE =
        new ResourceLocation("hbm1201machine", "missile_prebuilt.json");
    private static Map<ResourceLocation, Visual> cache;

    private MissilePrebuiltVisuals() {
    }

    @Nullable
    public static Visual get(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (!(stack.getItem() instanceof ItemMissile)) return null;
        return table().get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static float height(ItemStack stack) {
        Visual visual = get(stack);
        return visual == null ? 0.0F : visual.height();
    }

    /** Draws the missile along its model +Y axis; callers apply the entity/GUI rotation. */
    public static void render(ItemStack stack, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay) {
        Visual visual = get(stack);
        if (visual == null) return;
        PanelObj model = PanelObj.get(visual.model());
        if (model.isEmpty()) return;
        model.renderAllShaded(pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(visual.texture())),
            light, overlay);
    }

    public static void render(Visual visual, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay) {
        PanelObj model = PanelObj.get(visual.model());
        if (model.isEmpty()) return;
        model.renderAllShaded(pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(visual.texture())),
            light, overlay);
    }

    private static Map<ResourceLocation, Visual> table() {
        if (cache != null) return cache;
        Map<ResourceLocation, Visual> loaded = new HashMap<>();
        try (InputStream in = Minecraft.getInstance().getResourceManager()
            .open(TABLE)) {
            JsonObject root = JsonParser.parseReader(
                new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String name : root.keySet()) {
                JsonObject entry = root.getAsJsonObject(name);
                ResourceLocation id = name.contains(":")
                    ? new ResourceLocation(name)
                    : new ResourceLocation("hbm1201machine", name);
                Item item = BuiltInRegistries.ITEM.get(id);
                if (item == net.minecraft.world.item.Items.AIR) continue;
                loaded.put(BuiltInRegistries.ITEM.getKey(item), new Visual(
                    new ResourceLocation("hbm1201machine",
                        "models/missile/" + entry.get("model").getAsString() + ".obj"),
                    new ResourceLocation("hbm1201machine",
                        "textures/models/missile/" + entry.get("texture").getAsString()
                            + ".png"),
                    entry.get("height").getAsFloat()));
            }
        } catch (Exception e) {
            LOGGER.warn("failed to load {}: {}", TABLE, e.toString());
        }
        cache = loaded;
        return loaded;
    }

    /**
     * Loads every entry once and logs any missing OBJ/texture. Called from client setup so the
     * render gate's log shows asset mistakes without having to spawn all 28 missiles.
     */
    public static void validate() {
        try {
            for (Visual visual : table().values()) {
                if (PanelObj.get(visual.model()).isEmpty()) {
                    LOGGER.warn("[missile-prebuilt] missing OBJ {}", visual.model());
                }
                if (Minecraft.getInstance().getResourceManager()
                    .getResource(visual.texture()).isEmpty()) {
                    LOGGER.warn("[missile-prebuilt] missing texture {}", visual.texture());
                }
            }
        } catch (Exception e) {
            LOGGER.warn("[missile-prebuilt] validation failed: {}", e.toString());
        }
    }

    /** Called by the client resource-reload hook so F3+T picks up asset changes. */
    public static void reload() {
        cache = null;
        PanelObj.clearCache();
    }
}
