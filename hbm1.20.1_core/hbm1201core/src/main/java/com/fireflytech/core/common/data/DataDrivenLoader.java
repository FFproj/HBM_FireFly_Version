package com.fireflytech.core.common.data;

import com.google.gson.JsonObject;
import com.fireflytech.core.FireFlyTechCore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Data-driven content loader. Content modules register a loader for a directory
 * (e.g. "materials", "recipes"); the loader is invoked for each JSON object found
 * under that directory on reload.
 *
 * <p>Actual resource scanning is wired to the datapack reload listener in a later
 * milestone — this class first establishes the registration API and the dispatch hook.
 */
public final class DataDrivenLoader {

    private static final Map<String, List<Consumer<JsonObject>>> LOADERS = new LinkedHashMap<>();

    private DataDrivenLoader() {}

    /** Register a loader for JSON files under {@code directory}. */
    public static void register(String directory, Consumer<JsonObject> loader) {
        LOADERS.computeIfAbsent(directory, d -> new ArrayList<>()).add(loader);
    }

    public static List<Consumer<JsonObject>> loaders(String directory) {
        return LOADERS.getOrDefault(directory, List.of());
    }

    public static void clear() {
        LOADERS.clear();
    }

    /** Invoked by the reload hook once resources are resolved. */
    public static void dispatch(String directory, JsonObject json) {
        loaders(directory).forEach(loader -> {
            try {
                loader.accept(json);
            } catch (Exception e) {
                FireFlyTechCore.LOGGER.error("[fireflytechcore][data] loader for '{}' failed on {}", directory, json, e);
            }
        });
    }
}
