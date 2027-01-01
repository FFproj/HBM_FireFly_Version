package com.fireflytech.core.api.render;

/** How a machine is rendered. Chosen per machine, never inferred at runtime. */
public enum RenderBackend {
    /** All geometry is baked into the chunk block model. */
    STATIC,
    /** All geometry is rendered per-frame by the generic BER. */
    BER,
    /** Static groups chunk-baked, animated/dynamic groups by BER. Recommended default. */
    HYBRID,
    /** Simple vanilla cube model, no BER. */
    VANILLA_CUBE,
    /** Content module supplies its own renderer (e.g. batched RBMK). */
    CUSTOM
}
