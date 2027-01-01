package com.fireflytech.core.client.render.api;

/**
 * Built-in controller that can apply only its transform. The standard renderer composes these in a
 * transform tree (parent -> child) and renders each group's geometry after the transform. CUSTOM
 * controllers own their whole transform+draw sequence and therefore cannot act as parents.
 */
public interface TransformController extends AnimationController {

    String group();

    void applyTransform(AnimationContext context);

    @Override
    default void render(AnimationContext context) {
        context.pushPose();
        try {
            applyTransform(context);
            context.renderGroup(group());
        } finally {
            context.popPose();
        }
    }
}
