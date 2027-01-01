package com.fireflytech.core.api.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * JSON -> {@link MachineRenderDescriptor} for schema v1. Lives in the common API so the client
 * loader and the offline asset audit share one interpretation of the schema.
 *
 * <p>Unknown keys are ignored with a warning (forward compatibility). Unknown enum values, a
 * mismatched {@code schema_version} and malformed values are fatal; the reload listener logs and
 * skips the descriptor rather than entering a partially valid one.
 */
public final class RenderDescriptorParser {

    private static final Set<String> ROOT_KEYS = Set.of(
        "schema_version", "machine", "backend", "model", "anchor", "anchor_cell", "materials",
        "static_groups", "animated_groups", "passes", "item_model", "item_pose", "renderer",
        "display_item");
    private static final Set<String> DISPLAY_ITEM_KEYS = Set.of(
        "translation", "rotation", "scale");
    private static final Set<String> GROUP_KEYS = Set.of(
        "group", "parent", "pivot", "axis", "mode", "state", "state_key", "speed", "distance",
        "phase", "offset", "controller", "visible_if");
    private static final Set<String> PASS_KEYS = Set.of(
        "group", "blend", "lighting", "cull", "emissive", "depth_write", "order", "color_state",
        "alpha_state", "uv_scroll_state", "pulse_state", "render_type", "visible_if",
        "color", "alpha");
    private static final Set<String> MATERIAL_KEYS = Set.of("texture", "render_type", "cull");

    private RenderDescriptorParser() {}

    /** Parsed descriptor plus non-fatal notes for the caller's logger/audit. */
    public record Result(MachineRenderDescriptor descriptor, List<String> warnings) {}

    public static Result parse(JsonObject json, ResourceLocation source) {
        List<String> warnings = new ArrayList<>();
        warnUnknown(json, ROOT_KEYS, "", source, warnings);

        int schemaVersion = requireInt(json, "schema_version", source);
        if (schemaVersion != MachineRenderDescriptor.SCHEMA_VERSION) {
            throw error(source, "unsupported schema_version " + schemaVersion
                + " (expected " + MachineRenderDescriptor.SCHEMA_VERSION + ")");
        }
        ResourceLocation machine = requireLocation(json, "machine", source);
        RenderBackend backend = parseEnum(RenderBackend.class, requireString(json, "backend", source),
            "backend", source);
        ResourceLocation model = optionalLocation(json, "model", source);
        RenderAnchor anchor = json.has("anchor")
            ? parseEnum(RenderAnchor.class, requireString(json, "anchor", source), "anchor", source)
            : RenderAnchor.MASTER;
        BlockPos anchorCell = json.has("anchor_cell") ? parseBlockPos(json.get("anchor_cell"), source) : null;

        Map<String, MaterialSpec> materials = parseMaterials(json, source, warnings);
        List<String> staticGroups = parseStringList(json, "static_groups", source);
        List<AnimationGroupSpec> animatedGroups = parseGroups(json, source, warnings);
        List<RenderPassSpec> passes = parsePasses(json, source, warnings);

        ResourceLocation itemModel = optionalLocation(json, "item_model", source);
        ItemPoseSpec itemPose = parseItemPose(json.get("item_pose"), source);
        ResourceLocation renderer = optionalLocation(json, "renderer", source);
        DisplayItemSpec displayItem = parseDisplayItem(json.get("display_item"), source, warnings);

        MachineRenderDescriptor descriptor = new MachineRenderDescriptor(
            schemaVersion, machine, backend, model, anchor, anchorCell, materials, staticGroups,
            animatedGroups, passes, itemModel, itemPose, renderer, displayItem);

        List<String> problems = RenderDescriptorValidator.validate(descriptor);
        if (!problems.isEmpty()) {
            throw error(source, "invalid descriptor " + machine + ": " + String.join("; ", problems));
        }
        return new Result(descriptor, List.copyOf(warnings));
    }

    private static Map<String, MaterialSpec> parseMaterials(JsonObject json, ResourceLocation source,
                                                            List<String> warnings) {
        Map<String, MaterialSpec> materials = new LinkedHashMap<>();
        JsonObject object = optionalObject(json, "materials", source);
        if (object == null) return materials;
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            String name = entry.getKey();
            JsonObject material = requireObject(entry.getValue(), source, "materials." + name);
            warnUnknown(material, MATERIAL_KEYS, "materials." + name + ".", source, warnings);
            ResourceLocation texture = requireLocation(material, "texture", source);
            ResourceLocation renderType = optionalLocation(material, "render_type", source);
            boolean cull = optionalBoolean(material, "cull", true, source);
            materials.put(name, new MaterialSpec(name, texture, renderType, cull));
        }
        return materials;
    }

    private static List<AnimationGroupSpec> parseGroups(JsonObject json, ResourceLocation source,
                                                        List<String> warnings) {
        List<AnimationGroupSpec> groups = new ArrayList<>();
        JsonArray array = optionalArray(json, "animated_groups", source);
        if (array == null) return groups;
        for (int i = 0; i < array.size(); i++) {
            JsonObject group = requireObject(array.get(i), source, "animated_groups[" + i + "]");
            warnUnknown(group, GROUP_KEYS, "animated_groups[" + i + "].", source, warnings);
            String name = requireString(group, "group", source);
            String parent = optionalString(group, "parent", source);
            float[] pivot = group.has("pivot") ? parseFloatArray(group.get("pivot"), 3, source) : new float[3];
            Direction.Axis axis = group.has("axis")
                ? parseAxis(requireString(group, "axis", source), source) : null;
            AnimationMode mode = parseEnum(AnimationMode.class, requireString(group, "mode", source),
                "mode", source);
            String stateKey = group.has("state") ? optionalString(group, "state", source)
                : optionalString(group, "state_key", source);
            float speed = optionalFloat(group, "speed", 1.0F, source);
            float distance = optionalFloat(group, "distance", 0.0F, source);
            float phase = optionalFloat(group, "phase", 0.0F, source);
            float offset = optionalFloat(group, "offset", 0.0F, source);
            ResourceLocation controller = optionalLocation(group, "controller", source);
            String visibleIf = optionalString(group, "visible_if", source);
            groups.add(new AnimationGroupSpec(name, parent, pivot[0], pivot[1], pivot[2], axis, mode,
                stateKey, speed, distance, phase, offset, controller, visibleIf));
        }
        return groups;
    }

    private static List<RenderPassSpec> parsePasses(JsonObject json, ResourceLocation source,
                                                    List<String> warnings) {
        List<RenderPassSpec> passes = new ArrayList<>();
        JsonArray array = optionalArray(json, "passes", source);
        if (array == null) return passes;
        for (int i = 0; i < array.size(); i++) {
            JsonObject pass = requireObject(array.get(i), source, "passes[" + i + "]");
            warnUnknown(pass, PASS_KEYS, "passes[" + i + "].", source, warnings);
            String group = requireString(pass, "group", source);
            RenderBlend blend = pass.has("blend")
                ? parseEnum(RenderBlend.class, requireString(pass, "blend", source), "blend", source)
                : RenderBlend.OPAQUE;
            RenderLighting lighting = pass.has("lighting")
                ? parseEnum(RenderLighting.class, requireString(pass, "lighting", source), "lighting", source)
                : RenderLighting.BLOCK;
            boolean cull = optionalBoolean(pass, "cull", true, source);
            boolean emissive = optionalBoolean(pass, "emissive", false, source);
            boolean depthWrite = optionalBoolean(pass, "depth_write", true, source);
            int order = optionalInt(pass, "order", 0, source);
            String colorState = optionalString(pass, "color_state", source);
            String alphaState = optionalString(pass, "alpha_state", source);
            String uvScrollState = optionalString(pass, "uv_scroll_state", source);
            String pulseState = optionalString(pass, "pulse_state", source);
            ResourceLocation renderType = optionalLocation(pass, "render_type", source);
            String visibleIf = optionalString(pass, "visible_if", source);
            float[] color = pass.has("color")
                ? parseFloatArray(pass.get("color"), 3, source) : new float[]{1.0F, 1.0F, 1.0F};
            float alpha = optionalFloat(pass, "alpha", 1.0F, source);
            passes.add(new RenderPassSpec(group, blend, lighting, cull, emissive, depthWrite, order,
                colorState, alphaState, uvScrollState, pulseState, renderType, visibleIf,
                color[0], color[1], color[2], alpha));
        }
        return passes;
    }

    private static ItemPoseSpec parseItemPose(@Nullable JsonElement element, ResourceLocation source) {
        if (element == null || element.isJsonNull()) return ItemPoseSpec.STATIC_ALL;
        if (element.isJsonPrimitive()) {
            return new ItemPoseSpec(element.getAsString(), List.of());
        }
        JsonObject object = requireObject(element, source, "item_pose");
        String pose = optionalString(object, "pose", source);
        List<String> groups = new ArrayList<>();
        JsonElement groupElement = object.get("groups");
        if (groupElement != null && !groupElement.isJsonNull()) {
            if (groupElement.isJsonArray()) {
                for (JsonElement group : groupElement.getAsJsonArray()) {
                    groups.add(group.getAsString());
                }
            } else if (!"all".equals(groupElement.getAsString())) {
                groups.add(groupElement.getAsString());
            }
        }
        return new ItemPoseSpec(pose == null ? "static" : pose, groups);
    }

    @Nullable
    private static DisplayItemSpec parseDisplayItem(@Nullable JsonElement element,
                                                    ResourceLocation source,
                                                    List<String> warnings) {
        if (element == null || element.isJsonNull()) return null;
        JsonObject object = requireObject(element, source, "display_item");
        warnUnknown(object, DISPLAY_ITEM_KEYS, "display_item.", source, warnings);
        float[] translation = object.has("translation")
            ? parseFloatArray(object.get("translation"), 3, source) : new float[3];
        float[] rotation = object.has("rotation")
            ? parseFloatArray(object.get("rotation"), 3, source) : new float[3];
        float scale = optionalFloat(object, "scale", 1.0F, source);
        if (scale <= 0.0F) throw error(source, "display_item.scale must be > 0");
        return new DisplayItemSpec(translation[0], translation[1], translation[2],
            rotation[0], rotation[1], rotation[2], scale);
    }

    private static Direction.Axis parseAxis(String value, ResourceLocation source) {
        return switch (value.toUpperCase()) {
            case "X" -> Direction.Axis.X;
            case "Y" -> Direction.Axis.Y;
            case "Z" -> Direction.Axis.Z;
            default -> throw error(source, "invalid axis " + value + " (expected X, Y or Z)");
        };
    }

    private static BlockPos parseBlockPos(JsonElement element, ResourceLocation source) {
        float[] values = parseFloatArray(element, 3, source);
        return new BlockPos(Math.round(values[0]), Math.round(values[1]), Math.round(values[2]));
    }

    private static float[] parseFloatArray(JsonElement element, int size, ResourceLocation source) {
        JsonArray array = requireArray(element, source, "array");
        if (array.size() != size) {
            throw error(source, "expected " + size + " numbers, got " + array.size());
        }
        float[] values = new float[size];
        for (int i = 0; i < size; i++) {
            values[i] = array.get(i).getAsFloat();
        }
        return values;
    }

    private static List<String> parseStringList(JsonObject json, String key, ResourceLocation source) {
        JsonArray array = optionalArray(json, key, source);
        if (array == null) return List.of();
        List<String> values = new ArrayList<>(array.size());
        for (JsonElement element : array) values.add(element.getAsString());
        return values;
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String field,
                                                    ResourceLocation source) {
        try {
            return Enum.valueOf(type, value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw error(source, "invalid " + field + " " + value);
        }
    }

    private static void warnUnknown(JsonObject object, Set<String> known, String prefix,
                                    ResourceLocation source, List<String> warnings) {
        for (String key : object.keySet()) {
            if (!known.contains(key)) {
                warnings.add(source + ": ignoring unknown field " + prefix + key);
            }
        }
    }

    private static JsonObject requireObject(JsonElement element, ResourceLocation source, String field) {
        if (element == null || !element.isJsonObject()) {
            throw error(source, field + " must be an object");
        }
        return element.getAsJsonObject();
    }

    private static JsonArray requireArray(JsonElement element, ResourceLocation source, String field) {
        if (element == null || !element.isJsonArray()) {
            throw error(source, field + " must be an array");
        }
        return element.getAsJsonArray();
    }

    @Nullable
    private static JsonObject optionalObject(JsonObject json, String key, ResourceLocation source) {
        JsonElement element = json.get(key);
        return element == null || element.isJsonNull() ? null : requireObject(element, source, key);
    }

    @Nullable
    private static JsonArray optionalArray(JsonObject json, String key, ResourceLocation source) {
        JsonElement element = json.get(key);
        return element == null || element.isJsonNull() ? null : requireArray(element, source, key);
    }

    private static String requireString(JsonObject json, String key, ResourceLocation source) {
        JsonElement element = json.get(key);
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            throw error(source, "missing string field " + key);
        }
        return element.getAsString();
    }

    @Nullable
    private static String optionalString(JsonObject json, String key, ResourceLocation source) {
        JsonElement element = json.get(key);
        if (element == null || element.isJsonNull()) return null;
        if (!element.isJsonPrimitive()) throw error(source, key + " must be a string");
        return element.getAsString();
    }

    private static int requireInt(JsonObject json, String key, ResourceLocation source) {
        JsonElement element = json.get(key);
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            throw error(source, "missing integer field " + key);
        }
        return element.getAsInt();
    }

    private static int optionalInt(JsonObject json, String key, int fallback, ResourceLocation source) {
        JsonElement element = json.get(key);
        if (element == null || element.isJsonNull()) return fallback;
        if (!element.isJsonPrimitive()) throw error(source, key + " must be an integer");
        return element.getAsInt();
    }

    private static float optionalFloat(JsonObject json, String key, float fallback,
                                       ResourceLocation source) {
        JsonElement element = json.get(key);
        if (element == null || element.isJsonNull()) return fallback;
        if (!element.isJsonPrimitive()) throw error(source, key + " must be a number");
        return element.getAsFloat();
    }

    private static boolean optionalBoolean(JsonObject json, String key, boolean fallback,
                                           ResourceLocation source) {
        JsonElement element = json.get(key);
        if (element == null || element.isJsonNull()) return fallback;
        if (!element.isJsonPrimitive()) throw error(source, key + " must be a boolean");
        return element.getAsBoolean();
    }

    private static ResourceLocation requireLocation(JsonObject json, String key, ResourceLocation source) {
        ResourceLocation location = optionalLocation(json, key, source);
        if (location == null) throw error(source, "missing resource location field " + key);
        return location;
    }

    @Nullable
    private static ResourceLocation optionalLocation(JsonObject json, String key, ResourceLocation source) {
        JsonElement element = json.get(key);
        if (element == null || element.isJsonNull()) return null;
        if (!element.isJsonPrimitive()) throw error(source, key + " must be a resource location");
        ResourceLocation location = ResourceLocation.tryParse(element.getAsString());
        if (location == null) throw error(source, "invalid resource location " + key + "=" + element.getAsString());
        return location;
    }

    private static IllegalArgumentException error(ResourceLocation source, String message) {
        return new IllegalArgumentException(source + ": " + message);
    }

    /** Convenience for tests/audits that only have the machine id. */
    public static ResourceLocation defaultSource(ResourceLocation machine) {
        return new ResourceLocation(machine.getNamespace(), "render/machines/" + machine.getPath() + ".json");
    }
}
