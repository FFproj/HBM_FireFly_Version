package com.fireflytech.core.client.render.descriptor;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import com.fireflytech.core.api.render.MachineRenderDescriptor;
import com.fireflytech.core.api.render.RenderDescriptorParser;
import org.slf4j.Logger;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads {@code assets/<namespace>/render/machines/*.json} into {@link RenderDescriptorRegistry}.
 * Runs once at client startup and on every resource reload (F3+T); a bad descriptor is logged and
 * skipped so one addon cannot break the rest of the render pipeline.
 */
public final class RenderDescriptorReloadListener
    extends SimplePreparableReloadListener<Map<ResourceLocation, MachineRenderDescriptor>> {

    public static final RenderDescriptorReloadListener INSTANCE = new RenderDescriptorReloadListener();

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String DIRECTORY = "render/machines";

    private RenderDescriptorReloadListener() {}

    @Override
    protected Map<ResourceLocation, MachineRenderDescriptor> prepare(ResourceManager resourceManager,
                                                                     ProfilerFiller profiler) {
        Map<ResourceLocation, MachineRenderDescriptor> descriptors = new HashMap<>();
        Map<ResourceLocation, Resource> resources =
            resourceManager.listResources(DIRECTORY, path -> path.getPath().endsWith(".json"));
        for (Map.Entry<ResourceLocation, Resource> entry : resources.entrySet()) {
            ResourceLocation file = entry.getKey();
            try (Reader reader = new InputStreamReader(entry.getValue().open(), StandardCharsets.UTF_8)) {
                JsonElement element = JsonParser.parseReader(reader);
                if (!element.isJsonObject()) {
                    throw new IllegalArgumentException("root must be a JSON object");
                }
                JsonObject json = element.getAsJsonObject();
                RenderDescriptorParser.Result result = RenderDescriptorParser.parse(json, file);
                for (String warning : result.warnings()) {
                    LOGGER.warn("Render descriptor {}: {}", file, warning);
                }
                MachineRenderDescriptor descriptor = result.descriptor();
                ResourceLocation expected = machineIdFor(file);
                if (!descriptor.machine().equals(expected)) {
                    LOGGER.warn("Render descriptor {} declares machine {}, expected {}", file,
                        descriptor.machine(), expected);
                }
                if (descriptors.put(descriptor.machine(), descriptor) != null) {
                    LOGGER.error("Duplicate render descriptor for {} (last file {})",
                        descriptor.machine(), file);
                }
            } catch (Exception e) {
                LOGGER.error("Skipping render descriptor {}: {}", file, e.getMessage());
            }
        }
        return descriptors;
    }

    @Override
    protected void apply(Map<ResourceLocation, MachineRenderDescriptor> descriptors,
                         ResourceManager resourceManager, ProfilerFiller profiler) {
        RenderDescriptorRegistry.replaceAll(descriptors);
        LOGGER.info("Loaded {} machine render descriptors", descriptors.size());
    }

    /** {@code ns:render/machines/foo.json} -> {@code ns:foo}. */
    private static ResourceLocation machineIdFor(ResourceLocation file) {
        String path = file.getPath();
        String prefix = DIRECTORY + "/";
        String name = path.startsWith(prefix) ? path.substring(prefix.length()) : path;
        if (name.endsWith(".json")) name = name.substring(0, name.length() - 5);
        return new ResourceLocation(file.getNamespace(), name);
    }
}
