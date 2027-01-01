package com.fireflytech.core.client.render.api;

import com.fireflytech.core.api.render.MachineRenderState;

/**
 * Composable animation unit. Renderers combine controllers instead of subclassing one renderer per
 * animation. Controllers are stateless singletons where possible; per-entity caches belong to the
 * renderer/engine and must be cleared on removal/unload.
 */
public interface AnimationController {

    void render(AnimationContext context);

    default void tick(MachineRenderState state) {
    }
}
