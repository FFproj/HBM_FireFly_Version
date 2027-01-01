package com.fireflytech.core.api.render;

import java.util.List;
import java.util.Objects;

/**
 * Static pose used for the item form of a machine. The item model must be generated from the same
 * model/groups as the placed form; {@code groups} is empty for "every static group".
 *
 * <p>{@code pose} is one of {@code static}, {@code inventory} or {@code none}. It mirrors the old
 * {@code ItemRenderBase.renderInventory/renderCommon} split without carrying GL calls.
 */
public record ItemPoseSpec(String pose, List<String> groups) {

    public static final ItemPoseSpec STATIC_ALL = new ItemPoseSpec("static", List.of());

    public ItemPoseSpec {
        Objects.requireNonNull(pose, "pose");
        groups = List.copyOf(groups);
    }
}
