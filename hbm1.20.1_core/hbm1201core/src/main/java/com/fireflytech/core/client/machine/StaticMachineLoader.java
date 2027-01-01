package com.fireflytech.core.client.machine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.obj.ObjLoader;
import net.minecraftforge.client.model.obj.ObjModel;
import com.fireflytech.core.api.render.MaterialSpec;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * R1 unified static loader: {@code "loader": "fireflytechcore:static_machine"}.
 *
 * <pre>{@code
 * {
 *   "loader": "fireflytechcore:static_machine",
 *   "mode": "whole" | "slice" | "auto",
 *   "namespace": "addon",
 *   "machine": "machine_x",
 *   "model": "addon:models/machines/machine_x.obj",
 *   "mtl_override": "addon:models/machines/machine_x.mtl",
 *   "automatic_culling": false,
 *   "flip_v": true,
 *   "emissive_ambient": false,
 *   "render_type": "cutout"
 * }
 * }</pre>
 *
 * <p>{@code auto} (default) uses the slice path when the machine has a registered manifest,
 * otherwise a whole OBJ. For a whole machine with a RenderDescriptor, the descriptor's
 * {@code static_groups}/{@code animated_groups} split is read directly from the resource and the
 * static groups are chunk-baked while the animated groups are exposed via
 * {@link GroupedBakedModel} for the BER.
 */
public final class StaticMachineLoader implements IGeometryLoader<StaticMachineGeometry> {

    public static final StaticMachineLoader INSTANCE = new StaticMachineLoader();
    private static final Logger LOGGER = LogUtils.getLogger();

    private StaticMachineLoader() {
    }

    private record GroupLists(List<String> staticGroups, List<String> animatedGroups,
                              List<MaterialSpec> materials) {}

    private record PreSplit(@Nullable ResourceLocation staticModel,
                            Map<String, ResourceLocation> groupModels) {}

    @Override
    public StaticMachineGeometry read(JsonObject json, JsonDeserializationContext ctx) {
        // 'machine' is only needed to resolve a slice manifest or a descriptor group split. Whole
        // models (small machines, decorative blocks, capacitors, ...) may omit it.
        String machine = json.has("machine") ? GsonHelper.getAsString(json, "machine") : null;
        String namespace = machine != null
            ? MultiblockSliceLoader.resolveNamespace(json, machine)
            : GsonHelper.getAsString(json, "namespace", "hbm1201machine");
        String mode = GsonHelper.getAsString(json, "mode", "auto");

        boolean slice;
        if ("slice".equalsIgnoreCase(mode)) {
            slice = true;
        } else if ("whole".equalsIgnoreCase(mode)) {
            slice = false;
        } else if ("auto".equalsIgnoreCase(mode)) {
            slice = machine != null
                && SliceManifestRegistry.get(new ResourceLocation(namespace, machine)) != null;
        } else {
            throw new JsonParseException("Invalid static_machine mode '" + mode
                + "' (expected whole, slice or auto)");
        }

        if (slice) {
            if (machine == null) {
                throw new JsonParseException("static_machine mode 'slice' requires a 'machine' key");
            }
            return new StaticMachineGeometry(
                MultiblockSliceLoader.sliceSettings(json, machine, namespace));
        }

        ResourceLocation modelLocation = new ResourceLocation(GsonHelper.getAsString(json, "model"));
        String mtl = json.has("mtl_override")
            ? GsonHelper.getAsString(json, "mtl_override")
            : json.has("mtl") ? GsonHelper.getAsString(json, "mtl") : null;
        // Match Forge ObjLoader defaults for the whole path so migrating forge:obj models does not
        // silently change UV orientation or lighting. Slice models keep their historical defaults
        // (flip_v true, emissive_ambient false) inside MultiblockSliceLoader.
        boolean automaticCulling = GsonHelper.getAsBoolean(json, "automatic_culling", true);
        boolean shadeQuads = GsonHelper.getAsBoolean(json, "shade_quads", true);
        boolean flipV = GsonHelper.getAsBoolean(json, "flip_v", false);
        boolean emissiveAmbient = GsonHelper.getAsBoolean(json, "emissive_ambient", true);

        ObjModel.ModelSettings settings = new ObjModel.ModelSettings(modelLocation,
            automaticCulling, shadeQuads, flipV, emissiveAmbient, mtl);

        if (machine != null) {
            GroupLists groups = readDescriptorGroups(namespace, machine);
            if (groups != null && (!groups.staticGroups().isEmpty() || !groups.animatedGroups().isEmpty())) {
                PreSplit preSplit = findPreSplit(namespace, machine, groups);
                if (preSplit != null) {
                    LOGGER.info("Using pre-split grouped model {}: static={} groups={}",
                        modelLocation, preSplit.staticModel(), preSplit.groupModels().keySet());
                    return new StaticMachineGeometry(
                        new StaticMachineGeometry.GroupedSpec(null, preSplit.staticModel(),
                            preSplit.groupModels(), settings, groups.staticGroups(),
                            groups.animatedGroups(), groups.materials()));
                }
                String objText = readText(modelLocation);
                if (objText != null) {
                    LOGGER.info("Grouped static model {} (runtime split): static={} animated={}",
                        modelLocation, groups.staticGroups(), groups.animatedGroups());
                    return new StaticMachineGeometry(
                        new StaticMachineGeometry.GroupedSpec(objText, null, Map.of(), settings,
                            groups.staticGroups(), groups.animatedGroups(), groups.materials()));
                }
                LOGGER.warn("Cannot read {} for grouped static model; falling back to whole", modelLocation);
            }
        }

        try {
            return new StaticMachineGeometry(ObjLoader.INSTANCE.loadModel(settings));
        } catch (RuntimeException e) {
            throw new JsonParseException("Failed to load static machine model " + modelLocation, e);
        }
    }

    /** Reads only the group split; full schema validation happens in RenderDescriptorReloadListener. */
    @Nullable
    private static GroupLists readDescriptorGroups(String namespace, String machine) {
        ResourceLocation descriptor = new ResourceLocation(namespace,
            "render/machines/" + machine + ".json");
        try {
            Resource resource = Minecraft.getInstance().getResourceManager()
                .getResource(descriptor).orElse(null);
            if (resource == null) return programmaticGroups(namespace, machine);
            try (Reader reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                JsonElement root = JsonParser.parseReader(reader);
                if (!root.isJsonObject()) return null;
                JsonObject json = root.getAsJsonObject();
                List<String> staticGroups = new ArrayList<>();
                List<String> animatedGroups = new ArrayList<>();
                JsonArray statics = json.has("static_groups")
                    ? json.getAsJsonArray("static_groups") : new JsonArray();
                for (JsonElement element : statics) staticGroups.add(element.getAsString());
                JsonArray animated = json.has("animated_groups")
                    ? json.getAsJsonArray("animated_groups") : new JsonArray();
                for (JsonElement element : animated) {
                    if (element.isJsonObject() && element.getAsJsonObject().has("group")) {
                        animatedGroups.add(element.getAsJsonObject().get("group").getAsString());
                    }
                }
                List<MaterialSpec> materials = new ArrayList<>();
                if (json.has("materials") && json.get("materials").isJsonObject()) {
                    JsonObject materialObject = json.getAsJsonObject("materials");
                    for (var entry : materialObject.entrySet()) {
                        if (!entry.getValue().isJsonObject()) continue;
                        JsonObject material = entry.getValue().getAsJsonObject();
                        if (!material.has("texture")) continue;
                        ResourceLocation texture =
                            ResourceLocation.tryParse(material.get("texture").getAsString());
                        if (texture == null) continue;
                        ResourceLocation renderType = material.has("render_type")
                            ? ResourceLocation.tryParse(material.get("render_type").getAsString()) : null;
                        boolean cull = !material.has("cull") || material.get("cull").getAsBoolean();
                        materials.add(new MaterialSpec(entry.getKey(), texture, renderType, cull));
                    }
                }
                return new GroupLists(List.copyOf(staticGroups), List.copyOf(animatedGroups),
                    List.copyOf(materials));
            }
        } catch (Exception e) {
            LOGGER.warn("Cannot read descriptor groups from {}: {}", descriptor, e.toString());
            return programmaticGroups(namespace, machine);
        }
    }

    /**
     * Code-authored descriptors ({@code MachineRenderSpec}) have no JSON file; the static loader
     * still needs their group split, so read the client-side registry. Registered from
     * {@code MachineKit.attachClient()} before the first resource reload.
     */
    @Nullable
    private static GroupLists programmaticGroups(String namespace, String machine) {
        com.fireflytech.core.api.render.MachineRenderDescriptor descriptor =
            com.fireflytech.core.client.render.descriptor.RenderDescriptorRegistry.get(
                new ResourceLocation(namespace, machine));
        if (descriptor == null) return null;
        List<String> animated = new ArrayList<>();
        for (com.fireflytech.core.api.render.AnimationGroupSpec spec : descriptor.animatedGroups()) {
            animated.add(spec.group());
        }
        return new GroupLists(descriptor.staticGroups(), animated,
            List.copyOf(descriptor.materials().values()));
    }

    /**
     * R2.3: prefer pre-split assets generated at build time. Falls back to reading/filtering the
     * whole OBJ when any expected file is missing.
     */
    @Nullable
    private static PreSplit findPreSplit(String namespace, String machine, GroupLists groups) {
        try {
            var manager = Minecraft.getInstance().getResourceManager();
            ResourceLocation staticModel = null;
            if (!groups.staticGroups().isEmpty()) {
                ResourceLocation location = new ResourceLocation(namespace,
                    "models/machines/static/" + machine + ".obj");
                if (manager.getResource(location).isEmpty()) return null;
                staticModel = location;
            }
            Map<String, ResourceLocation> groupModels = new LinkedHashMap<>();
            for (String group : groups.animatedGroups()) {
                ResourceLocation location = new ResourceLocation(namespace,
                    "models/machines/animated/" + machine + "/" + safeName(group) + ".obj");
                if (manager.getResource(location).isEmpty()) return null;
                groupModels.put(group, location);
            }
            if (staticModel == null && groupModels.isEmpty()) return null;
            return new PreSplit(staticModel, Map.copyOf(groupModels));
        } catch (RuntimeException e) {
            LOGGER.warn("Invalid pre-split path for {}: {}; falling back to runtime split",
                machine, e.toString());
            return null;
        }
    }

    private static String safeName(String name) {
        return name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
    }

    @Nullable
    private static String readText(ResourceLocation location) {
        try {
            Resource resource = Minecraft.getInstance().getResourceManager()
                .getResource(location).orElse(null);
            if (resource == null) return null;
            try (InputStream stream = resource.open()) {
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            LOGGER.warn("Cannot read OBJ text from {}: {}", location, e.toString());
            return null;
        }
    }
}
