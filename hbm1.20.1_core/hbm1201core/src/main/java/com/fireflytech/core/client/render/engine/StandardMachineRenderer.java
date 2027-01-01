package com.fireflytech.core.client.render.engine;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.api.render.MachineRenderDescriptor;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.api.TransformController;
import com.fireflytech.core.client.render.controllers.BuiltInControllers;
import com.fireflytech.core.client.render.controllers.ControllerUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default renderer: composable controllers in a transform tree. A parent group's transform is
 * inherited by its children; each group's geometry is drawn after its own transform. CUSTOM
 * controllers own their transform+draw sequence and are treated as leaves (the validator rejects
 * CUSTOM parents).
 */
public final class StandardMachineRenderer {

    private static final class GroupNode {
        final AnimationGroupSpec spec;
        final AnimationController controller;
        final List<GroupNode> children = new ArrayList<>();

        GroupNode(AnimationGroupSpec spec, AnimationController controller) {
            this.spec = spec;
            this.controller = controller;
        }
    }

    private final List<GroupNode> roots;

    public StandardMachineRenderer(MachineRenderDescriptor descriptor) {
        Map<String, GroupNode> nodes = new LinkedHashMap<>();
        for (AnimationGroupSpec spec : descriptor.animatedGroups()) {
            nodes.put(spec.group(), new GroupNode(spec, BuiltInControllers.create(spec)));
        }
        List<GroupNode> rootList = new ArrayList<>();
        for (GroupNode node : nodes.values()) {
            String parent = node.spec.parent();
            GroupNode parentNode = parent == null ? null : nodes.get(parent);
            if (parentNode == null) rootList.add(node);
            else parentNode.children.add(node);
        }
        this.roots = List.copyOf(rootList);
    }

    public void render(AnimationContext context) {
        for (GroupNode node : roots) renderNode(node, context);
    }

    private void renderNode(GroupNode node, AnimationContext context) {
        if (!ControllerUtil.visible(node.spec.visibleIf(), context.state())) return;
        if (node.controller instanceof TransformController transform) {
            context.pushPose();
            try {
                transform.applyTransform(context);
                context.renderGroup(node.spec.group());
                for (GroupNode child : node.children) renderNode(child, context);
            } finally {
                context.popPose();
            }
        } else {
            // CUSTOM owns its own transform; validator rejects CUSTOM as a parent.
            node.controller.render(context);
            for (GroupNode child : node.children) renderNode(child, context);
        }
    }
}
