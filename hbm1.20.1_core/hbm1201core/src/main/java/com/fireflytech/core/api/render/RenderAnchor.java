package com.fireflytech.core.api.render;

/** Where an animated renderer is anchored. */
public enum RenderAnchor {
    /** One BER on the master block entity. */
    MASTER,
    /** Renderer attached to a specific shell cell. */
    CELL,
    /** Independent per-block renderer (e.g. RBMK columns). */
    BLOCK
}
