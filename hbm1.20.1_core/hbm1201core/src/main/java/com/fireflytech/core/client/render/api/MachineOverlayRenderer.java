package com.fireflytech.core.client.render.api;

/**
 * Optional client-side overlay drawn after a machine's descriptor groups. Used for procedural
 * effects that are not OBJ groups (the forcefield's wireframe sphere); registered by machine id in
 * {@link MachineRenderRegistry#registerOverlay}. The default BER still owns the static/animated
 * descriptor groups, so an overlay does not need a descriptor with animated groups.
 */
@FunctionalInterface
public interface MachineOverlayRenderer {

    void render(AnimationContext context);
}
