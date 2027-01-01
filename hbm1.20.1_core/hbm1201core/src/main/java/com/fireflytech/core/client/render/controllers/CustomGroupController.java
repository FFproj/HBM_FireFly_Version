package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.api.MachineRenderRegistry;
import org.jetbrains.annotations.Nullable;

/** Lazy adapter from descriptor {@code controller: id} to an addon AnimationController. */
public final class CustomGroupController implements AnimationController {

    private final AnimationGroupSpec spec;
    @Nullable
    private AnimationController delegate;
    private boolean resolved;

    public CustomGroupController(AnimationGroupSpec spec) {
        this.spec = spec;
    }

    @Override
    public void render(AnimationContext context) {
        if (!resolved) {
            resolved = true;
            delegate = spec.controller() == null
                ? null : MachineRenderRegistry.createController(spec.controller());
        }
        if (delegate != null) delegate.render(context);
    }
}
