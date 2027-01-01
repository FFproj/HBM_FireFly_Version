package com.fireflytech.core.client.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-only registry of sliced-machine render cells, keyed by {@code namespace:machine}.
 * Content modules/addons register their manifest during client setup; the generic model loader
 * resolves it by the model JSON's machine id.
 */
public final class SliceManifestRegistry {

    private static final Map<ResourceLocation, List<BlockPos>> MANIFESTS = new HashMap<>();

    private SliceManifestRegistry() {
    }

    public static void register(ResourceLocation machine, List<BlockPos> cells) {
        MANIFESTS.put(machine, List.copyOf(cells));
    }

    @Nullable
    public static List<BlockPos> get(ResourceLocation machine) {
        return MANIFESTS.get(machine);
    }
}
