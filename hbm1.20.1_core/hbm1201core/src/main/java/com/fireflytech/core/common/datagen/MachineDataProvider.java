package com.fireflytech.core.common.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.machine.MachineSpec;
import com.fireflytech.core.api.render.MachineRenderDescriptor;
import com.fireflytech.core.api.render.MachineRenderSpec;
import com.fireflytech.core.api.render.MaterialSpec;
import com.fireflytech.core.api.render.RenderDescriptorWriter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/**
 * Datagen for kit machines (分析/241 §6): blockstate, static_machine block model, forge:obj item
 * model, the render descriptor JSON mirroring the code spec, and {@code lang/en_us.json}.
 *
 * <p>OBJ/MTL/PNG stay hand-written. Machines without {@link MachineSpec#render()} keep their
 * hand-written block assets; only their lang entry is generated.
 */
public final class MachineDataProvider implements DataProvider {

    private final PackOutput output;
    private final String modid;
    private final List<MachineSpec> specs;

    public MachineDataProvider(PackOutput output, String modid, List<MachineSpec> specs) {
        this.output = output;
        this.modid = modid;
        this.specs = List.copyOf(specs);
    }

    @Override
    public String getName() {
        return "Machine Kit data (" + modid + ")";
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        PackOutput.PathProvider blockStates =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "blockstates");
        PackOutput.PathProvider blockModels =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models/block");
        PackOutput.PathProvider itemModels =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models/item");
        PackOutput.PathProvider descriptors =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "render/machines");
        PackOutput.PathProvider lang =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "lang");

        List<CompletableFuture<?>> writes = new ArrayList<>();
        Map<String, String> translations = new TreeMap<>();
        for (MachineSpec spec : specs) {
            ResourceLocation id = new ResourceLocation(modid, spec.id());
            translations.put("block." + modid + "." + spec.id(), displayName(spec));
            MachineRenderSpec render = spec.render();
            if (render == null) continue;

            writes.add(DataProvider.saveStable(cache, blockState(spec, render),
                blockStates.json(id)));
            writes.add(DataProvider.saveStable(cache, blockModel(spec, render),
                blockModels.json(id)));
            writes.add(DataProvider.saveStable(cache, itemModel(render), itemModels.json(id)));
            MachineRenderDescriptor descriptor = render.toDescriptor(id);
            writes.add(DataProvider.saveStable(cache, RenderDescriptorWriter.toJson(descriptor),
                descriptors.json(id)));
        }

        JsonObject langJson = new JsonObject();
        for (Map.Entry<String, String> entry : translations.entrySet()) {
            langJson.addProperty(entry.getKey(), entry.getValue());
        }
        writes.add(DataProvider.saveStable(cache, langJson,
            lang.json(new ResourceLocation(modid, "en_us"))));
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    private JsonObject blockState(MachineSpec spec, MachineRenderSpec render) {
        String model = modid + ":block/" + spec.id();
        JsonObject variants = new JsonObject();
        addVariant(variants, "facing=north", model, 180);
        addVariant(variants, "facing=east", model, 270);
        addVariant(variants, "facing=south", model, 0);
        addVariant(variants, "facing=west", model, 90);
        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    private static void addVariant(JsonObject variants, String key, String model, int y) {
        JsonObject variant = new JsonObject();
        variant.addProperty("model", model);
        variant.addProperty("y", y);
        variants.add(key, variant);
    }

    private JsonObject blockModel(MachineSpec spec, MachineRenderSpec render) {
        JsonObject root = new JsonObject();
        root.addProperty("loader", "fireflytechcore:static_machine");
        root.addProperty("mode", "whole");
        root.addProperty("namespace", modid);
        root.addProperty("machine", spec.id());
        root.addProperty("model", render.model().toString());
        if (render.mtl() != null) root.addProperty("mtl_override", render.mtl().toString());
        root.addProperty("flip_v", true);
        root.addProperty("emissive_ambient", false);
        root.addProperty("automatic_culling", false);
        root.addProperty("ambientocclusion", false);
        root.addProperty("render_type", renderType(render));
        return root;
    }

    private JsonObject itemModel(MachineRenderSpec render) {
        JsonObject root = new JsonObject();
        root.addProperty("loader", "forge:obj");
        root.addProperty("model", render.model().toString());
        if (render.mtl() != null) root.addProperty("mtl_override", render.mtl().toString());
        root.addProperty("flip_v", true);
        root.addProperty("emissive_ambient", false);
        root.addProperty("automatic_culling", false);
        root.addProperty("ambientocclusion", false);
        root.addProperty("render_type", renderType(render));

        JsonObject textures = new JsonObject();
        MaterialSpec first = render.materials().isEmpty()
            ? null : render.materials().values().iterator().next();
        if (first != null) textures.addProperty("particle", first.texture().toString());
        root.add("textures", textures);
        root.add("display", standardDisplay());
        return root;
    }

    private static JsonObject standardDisplay() {
        JsonObject display = new JsonObject();
        display.add("gui", pose(30, 225, 0, 0, 0, 0, 0.625F));
        display.add("ground", pose(0, 0, 0, 0, 3, 0, 0.25F));
        display.add("fixed", pose(0, 0, 0, 0, 0, 0, 0.5F));
        display.add("thirdperson_righthand", pose(75, 45, 0, 0, 2.5F, 0, 0.375F));
        display.add("firstperson_righthand", pose(0, 45, 0, 0, 0, 0, 0.4F));
        return display;
    }

    private static JsonObject pose(float rx, float ry, float rz, float tx, float ty, float tz,
                                  float scale) {
        JsonObject pose = new JsonObject();
        JsonArray rotation = new JsonArray();
        rotation.add(rx);
        rotation.add(ry);
        rotation.add(rz);
        pose.add("rotation", rotation);
        JsonArray translation = new JsonArray();
        translation.add(tx);
        translation.add(ty);
        translation.add(tz);
        pose.add("translation", translation);
        JsonArray scaleArray = new JsonArray();
        scaleArray.add(scale);
        scaleArray.add(scale);
        scaleArray.add(scale);
        pose.add("scale", scaleArray);
        return pose;
    }

    /** First material's render type path, or {@code cutout}. */
    private static String renderType(MachineRenderSpec render) {
        MaterialSpec first = render.materials().isEmpty()
            ? null : render.materials().values().iterator().next();
        if (first == null || first.renderType() == null) return "cutout";
        return first.renderType().toString();
    }

    private static String displayName(MachineSpec spec) {
        if (spec.displayName() != null) return spec.displayName();
        String[] words = spec.id().split("_");
        StringBuilder name = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (name.length() > 0) name.append(' ');
            name.append(word.substring(0, 1).toUpperCase(Locale.ROOT))
                .append(word.substring(1));
        }
        return name.toString();
    }
}
