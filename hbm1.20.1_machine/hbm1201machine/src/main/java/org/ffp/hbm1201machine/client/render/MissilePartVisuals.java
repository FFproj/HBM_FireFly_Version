package org.ffp.hbm1201machine.client.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import org.ffp.hbm1201machine.common.item.ItemMissilePart;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Item → (OBJ, texture, height) table for the 61 missile parts, generated from the old
 * {@code MissilePart.registerAllParts} data. Chips have no model (they sit inside the stack).
 */
public final class MissilePartVisuals {

    public record Visual(ResourceLocation model, ResourceLocation texture, float height) {
    }

    private static final ResourceLocation TABLE =
        new ResourceLocation("hbm1201machine", "missile_parts.json");
    private static Map<ResourceLocation, Visual> cache;

    private MissilePartVisuals() {
    }

    @Nullable
    public static Visual get(ItemMissilePart part) {
        if (part == null) return null;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(part);
        return table().get(key);
    }

    public static float height(@Nullable ItemMissilePart part) {
        Visual visual = get(part);
        return visual == null ? 0.0F : visual.height();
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
                        "models/missile_parts/" + entry.get("model").getAsString() + ".obj"),
                    new ResourceLocation("hbm1201machine",
                        "textures/models/missile_parts/" + entry.get("texture").getAsString()
                            + ".png"),
                    entry.get("height").getAsFloat()));
            }
        } catch (Exception e) {
            System.out.println("[MISSILE-VISUALS] failed to load " + TABLE + ": " + e);
        }
        cache = loaded;
        return loaded;
    }

    /** Called by the client resource-reload hook so F3+T picks up asset changes. */
    public static void reload() {
        cache = null;
        PanelObj.clearCache();
    }
}
