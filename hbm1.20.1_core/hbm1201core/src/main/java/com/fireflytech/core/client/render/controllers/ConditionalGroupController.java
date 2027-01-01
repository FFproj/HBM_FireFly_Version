package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.TransformController;

/** Visibility-only group; the standard renderer checks {@code visible_if} before this runs. */
public final class ConditionalGroupController implements TransformController {

    private final String group;

    public ConditionalGroupController(String group) {
        this.group = group;
    }

    @Override
    public String group() {
        return group;
    }

    @Override
    public void applyTransform(AnimationContext context) {
        // No transform.
    }
}
