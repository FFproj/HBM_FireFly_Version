package com.fireflytech.core.api.render;

/** Built-in animation families. CUSTOM means a registered AnimationController handles the group. */
public enum AnimationMode {
    /** Continuous rotation, driven by working/speed state. */
    CONTINUOUS,
    /** Progress-driven translation/rotation (0..1 over duration). */
    PROGRESS,
    /** Interpolated door/lid open state. */
    DOOR,
    /** Dynamic fluid surface/texture. */
    FLUID,
    /** Visibility-only group (fire/plasma/indicator): no transform, selected by {@code visible_if}. */
    CONDITIONAL,
    /** Sinusoidal translation along the axis (piston/oscillating arm). */
    OSCILLATE,
    /** Sinusoidal rotation around the pivot (swinging cable/radar). */
    OSCILLATE_ROT,
    /** Lid-driven translation along the axis, smoothed toward the semantic lid value. */
    LID,
    /** Content-provided controller. */
    CUSTOM
}
