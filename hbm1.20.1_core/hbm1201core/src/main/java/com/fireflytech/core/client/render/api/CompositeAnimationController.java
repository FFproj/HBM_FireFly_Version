package com.fireflytech.core.client.render.api;

import com.fireflytech.core.api.render.MachineRenderState;

import java.util.List;
import java.util.Objects;

/** Runs controllers in list order; draw order is controller order. */
public final class CompositeAnimationController implements AnimationController {

    private final List<AnimationController> controllers;

    public CompositeAnimationController(List<AnimationController> controllers) {
        this.controllers = List.copyOf(controllers);
    }

    public List<AnimationController> controllers() {
        return controllers;
    }

    @Override
    public void render(AnimationContext context) {
        for (AnimationController controller : controllers) {
            Objects.requireNonNull(controller, "controller").render(context);
        }
    }

    @Override
    public void tick(MachineRenderState state) {
        for (AnimationController controller : controllers) {
            controller.tick(state);
        }
    }
}
