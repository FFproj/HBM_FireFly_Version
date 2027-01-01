package com.fireflytech.core.api.render;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stable, data-only render description for one machine. This is the single source of truth for
 * backend, model, groups, materials, render passes and item pose; static loaders, the BER runtime
 * and the asset audit all read the same object.
 *
 * <p>Fields are additive-only within a schema version. Unknown fields in JSON are ignored with a
 * warning; an unknown {@code schema_version} is rejected.
 */
public record MachineRenderDescriptor(
    int schemaVersion,
    ResourceLocation machine,
    RenderBackend backend,
    @Nullable ResourceLocation model,
    RenderAnchor anchor,
    @Nullable BlockPos anchorCell,
    Map<String, MaterialSpec> materials,
    List<String> staticGroups,
    List<AnimationGroupSpec> animatedGroups,
    List<RenderPassSpec> passes,
    @Nullable ResourceLocation itemModel,
    ItemPoseSpec itemPose,
    @Nullable ResourceLocation renderer,
    @Nullable DisplayItemSpec displayItem
) {

    public static final int SCHEMA_VERSION = 1;

    public MachineRenderDescriptor {
        Objects.requireNonNull(machine, "machine");
        Objects.requireNonNull(backend, "backend");
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(itemPose, "itemPose");
        // Preserve declaration order so descriptor JSON and datagen are reproducible.
        materials = Collections.unmodifiableMap(new LinkedHashMap<>(materials));
        staticGroups = List.copyOf(staticGroups);
        animatedGroups = List.copyOf(animatedGroups);
        passes = List.copyOf(passes);
    }

    public boolean isStaticGroup(String group) {
        return staticGroups.contains(group);
    }

    public boolean isAnimatedGroup(String group) {
        for (AnimationGroupSpec spec : animatedGroups) {
            if (spec.group().equals(group)) return true;
        }
        return false;
    }

    /** Animated group by name, or {@code null}. Only used while compiling controllers once. */
    @Nullable
    public AnimationGroupSpec animatedGroup(String group) {
        for (AnimationGroupSpec spec : animatedGroups) {
            if (spec.group().equals(group)) return spec;
        }
        return null;
    }
}
