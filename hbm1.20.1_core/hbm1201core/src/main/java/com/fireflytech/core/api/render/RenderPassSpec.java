package com.fireflytech.core.api.render;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * One render pass. Multiple passes may target the same group (fusion plasma: main/glow/sparkle),
 * ordered by {@link #order()} and then by list position. {@code visibleIf} is a semantic predicate
 * key (e.g. {@code working}, {@code !working}, {@code connected}).
 *
 * <p>{@code colorState}/{@code alphaState}/{@code uvScrollState}/{@code pulseState} name scalar
 * state keys resolved through {@link MachineRenderState#scalar(String)}; the engine owns the
 * actual animation curve.
 */
public record RenderPassSpec(
    String group,
    RenderBlend blend,
    RenderLighting lighting,
    boolean cull,
    boolean emissive,
    boolean depthWrite,
    int order,
    @Nullable String colorState,
    @Nullable String alphaState,
    @Nullable String uvScrollState,
    @Nullable String pulseState,
    @Nullable ResourceLocation renderType,
    @Nullable String visibleIf,
    float red,
    float green,
    float blue,
    float alpha
) {

    public RenderPassSpec {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(blend, "blend");
        Objects.requireNonNull(lighting, "lighting");
    }
}
