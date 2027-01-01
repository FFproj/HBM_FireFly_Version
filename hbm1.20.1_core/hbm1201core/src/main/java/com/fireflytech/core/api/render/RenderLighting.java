package com.fireflytech.core.api.render;

/** Lighting mode for a render pass. */
public enum RenderLighting {
    /** Sample the block lightmap at the rendered position (default). */
    BLOCK,
    /** Fullbright/emissive, no lightmap. */
    FULLBRIGHT,
    /** No lighting term (plasma glow, screens). */
    NONE
}
