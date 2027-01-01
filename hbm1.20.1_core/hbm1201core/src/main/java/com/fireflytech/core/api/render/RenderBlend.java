package com.fireflytech.core.api.render;

/** Render pass blend mode, mirroring the old renderer's GL state choices. */
public enum RenderBlend {
    OPAQUE,
    CUTOUT,
    TRANSLUCENT,
    /** src-alpha / one, used by fusion plasma and other additive glows. */
    ADDITIVE
}
