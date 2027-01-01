package com.fireflytech.core.client.render.descriptor;

import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.render.MachineRenderDescriptor;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side descriptors. JSON assets are loaded into {@link #replaceAll}; code-authored
 * descriptors ({@link com.fireflytech.core.api.render.MachineRenderSpec}) live in a separate map
 * that is <b>not</b> cleared by resource reloads, so F3+T keeps addon animations registered.
 *
 * <p>JSON wins over a programmatic descriptor with the same machine id.
 */
public final class RenderDescriptorRegistry {

    private static final Map<ResourceLocation, MachineRenderDescriptor> DESCRIPTORS =
        new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, MachineRenderDescriptor> PROGRAMMATIC =
        new ConcurrentHashMap<>();

    private RenderDescriptorRegistry() {}

    /** Registers a code-authored descriptor; survives resource reloads. */
    public static void register(MachineRenderDescriptor descriptor) {
        if (descriptor == null) return;
        MachineRenderDescriptor previous = PROGRAMMATIC.put(descriptor.machine(), descriptor);
        if (previous != null && previous != descriptor) {
            throw new IllegalStateException("Duplicate programmatic render descriptor for "
                + descriptor.machine());
        }
    }

    public static void replaceAll(Map<ResourceLocation, MachineRenderDescriptor> descriptors) {
        DESCRIPTORS.clear();
        DESCRIPTORS.putAll(descriptors);
    }

    @Nullable
    public static MachineRenderDescriptor get(ResourceLocation machine) {
        MachineRenderDescriptor json = DESCRIPTORS.get(machine);
        return json != null ? json : PROGRAMMATIC.get(machine);
    }

    /** Merged view; JSON entries take precedence. */
    public static Map<ResourceLocation, MachineRenderDescriptor> all() {
        Map<ResourceLocation, MachineRenderDescriptor> merged =
            new java.util.HashMap<>(PROGRAMMATIC);
        merged.putAll(DESCRIPTORS);
        return Map.copyOf(merged);
    }

    public static int size() {
        return all().size();
    }

    public static int programmaticCount() {
        return PROGRAMMATIC.size();
    }
}
