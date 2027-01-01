package com.fireflytech.core.api.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Schema-level validation shared by the client loader and the asset audit. */
public final class RenderDescriptorValidator {

    private RenderDescriptorValidator() {}

    public static List<String> validate(MachineRenderDescriptor d) {
        List<String> problems = new ArrayList<>();
        if (d.schemaVersion() != MachineRenderDescriptor.SCHEMA_VERSION) {
            problems.add("unsupported schema_version " + d.schemaVersion());
        }

        RenderBackend backend = d.backend();
        if (backend != RenderBackend.VANILLA_CUBE && backend != RenderBackend.CUSTOM
            && d.model() == null) {
            problems.add("model is required for backend " + backend);
        }
        if (backend == RenderBackend.CUSTOM && d.renderer() == null) {
            problems.add("renderer is required for backend CUSTOM");
        }
        if (backend != RenderBackend.VANILLA_CUBE && d.materials().isEmpty()) {
            problems.add("at least one material is required for backend " + backend);
        }
        if (backend == RenderBackend.BER && !d.staticGroups().isEmpty()) {
            problems.add("backend BER must not list static_groups; move them to the model or use HYBRID");
        }
        if (backend == RenderBackend.STATIC && !d.animatedGroups().isEmpty()) {
            problems.add("backend STATIC must not list animated_groups; use HYBRID");
        }
        if (backend == RenderBackend.STATIC && !d.passes().isEmpty()) {
            problems.add("backend STATIC must not list passes; passes are a BER concept");
        }
        if (backend == RenderBackend.HYBRID) {
            if (d.animatedGroups().isEmpty()) {
                problems.add("backend HYBRID requires animated_groups");
            }
            if (d.staticGroups().isEmpty()) {
                problems.add("backend HYBRID requires static_groups");
            }
        }
        if (d.anchor() != RenderAnchor.CELL && d.anchorCell() != null) {
            problems.add("anchor_cell is only valid for anchor CELL");
        }
        if (d.anchor() == RenderAnchor.CELL && d.anchorCell() == null) {
            problems.add("anchor_cell is required for anchor CELL");
        }

        Set<String> groups = new HashSet<>();
        for (String group : d.staticGroups()) {
            if (group == null || group.isBlank()) problems.add("blank static group");
            else if (!groups.add(group)) problems.add("duplicate group " + group);
        }
        Set<String> animated = new HashSet<>();
        for (AnimationGroupSpec spec : d.animatedGroups()) {
            if (spec.group().isBlank()) problems.add("blank animated group");
            else if (!groups.add(spec.group())) problems.add("duplicate group " + spec.group());
            else animated.add(spec.group());

            if (spec.mode() == AnimationMode.CUSTOM && spec.controller() == null) {
                problems.add("controller required for CUSTOM group " + spec.group());
            }
            if (spec.mode() == AnimationMode.CONDITIONAL
                && (spec.visibleIf() == null || spec.visibleIf().isBlank())) {
                problems.add("visible_if required for CONDITIONAL group " + spec.group());
            }
            if ((spec.mode() == AnimationMode.CONTINUOUS || spec.mode() == AnimationMode.PROGRESS
                || spec.mode() == AnimationMode.DOOR || spec.mode() == AnimationMode.OSCILLATE
                || spec.mode() == AnimationMode.OSCILLATE_ROT || spec.mode() == AnimationMode.LID)
                && spec.axis() == null) {
                problems.add("axis required for group " + spec.group());
            }
            if ((spec.mode() == AnimationMode.PROGRESS || spec.mode() == AnimationMode.DOOR)
                && (spec.stateKey() == null || spec.stateKey().isBlank())) {
                problems.add("state key required for " + spec.mode() + " group " + spec.group());
            }
        }
        Map<String, AnimationGroupSpec> byGroup = new HashMap<>();
        for (AnimationGroupSpec spec : d.animatedGroups()) byGroup.put(spec.group(), spec);
        for (AnimationGroupSpec spec : d.animatedGroups()) {
            if (spec.parent() == null) continue;
            AnimationGroupSpec parent = byGroup.get(spec.parent());
            if (parent == null) {
                problems.add("unknown animated parent " + spec.parent() + " for group " + spec.group());
                continue;
            }
            if (parent.mode() == AnimationMode.CUSTOM) {
                problems.add("CUSTOM group " + parent.group() + " cannot be a parent of " + spec.group());
            }
            Set<String> chain = new HashSet<>();
            String cursor = spec.group();
            while (cursor != null) {
                if (!chain.add(cursor)) {
                    problems.add("parent cycle at group " + cursor);
                    break;
                }
                AnimationGroupSpec next = byGroup.get(cursor);
                cursor = next == null ? null : next.parent();
            }
        }

        for (RenderPassSpec pass : d.passes()) {
            if (pass.group().isBlank()) problems.add("blank pass group");
            else if (!groups.contains(pass.group())) {
                problems.add("pass targets unknown group " + pass.group());
            }
            checkStateKey(problems, pass.colorState(), "color_state", pass.group());
            checkStateKey(problems, pass.alphaState(), "alpha_state", pass.group());
            checkStateKey(problems, pass.uvScrollState(), "uv_scroll_state", pass.group());
            checkStateKey(problems, pass.pulseState(), "pulse_state", pass.group());
            if (pass.alpha() < 0.0F || pass.alpha() > 1.0F) {
                problems.add("pass alpha out of range for group " + pass.group());
            }
            if (pass.red() < 0.0F || pass.red() > 1.0F
                || pass.green() < 0.0F || pass.green() > 1.0F
                || pass.blue() < 0.0F || pass.blue() > 1.0F) {
                problems.add("pass color out of range for group " + pass.group());
            }
        }

        for (MaterialSpec material : d.materials().values()) {
            if (material.texture() == null) problems.add("material " + material.name() + " has no texture");
        }
        switch (d.itemPose().pose()) {
            case "static", "inventory", "none" -> { }
            default -> problems.add("unknown item_pose " + d.itemPose().pose());
        }
        return problems;
    }

    private static void checkStateKey(List<String> problems, String key, String field, String group) {
        if (key != null && key.isBlank()) {
            problems.add("blank " + field + " for pass group " + group);
        }
    }
}
