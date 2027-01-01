package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationController;

/** Maps descriptor modes to composable built-in controllers. */
public final class BuiltInControllers {

    private BuiltInControllers() {}

    public static AnimationController create(AnimationGroupSpec spec) {
        return switch (spec.mode()) {
            case CONTINUOUS -> new ContinuousRotationController(spec);
            case PROGRESS -> new ProgressTranslationController(spec);
            case DOOR -> new DoorRotationController(spec);
            case OSCILLATE -> new OscillateTranslationController(spec);
            case OSCILLATE_ROT -> new OscillatingRotationController(spec);
            case LID -> new LidTranslationController(spec);
            case FLUID -> new FluidFillController(spec);
            case CONDITIONAL -> new ConditionalGroupController(spec.group());
            case CUSTOM -> new CustomGroupController(spec);
        };
    }
}
