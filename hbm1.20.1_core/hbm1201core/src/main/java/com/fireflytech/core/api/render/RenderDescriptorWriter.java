package com.fireflytech.core.api.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.Locale;
import java.util.Map;

/**
 * Serializes a {@link MachineRenderDescriptor} back to the schema-v1 JSON the client loader and the
 * audit understand (分析/241 §6). Used by datagen for code-authored descriptors.
 */
public final class RenderDescriptorWriter {

    private RenderDescriptorWriter() {
    }

    public static JsonObject toJson(MachineRenderDescriptor d) {
        JsonObject root = new JsonObject();
        root.addProperty("schema_version", d.schemaVersion());
        root.addProperty("machine", d.machine().toString());
        root.addProperty("backend", d.backend().name());
        if (d.model() != null) root.addProperty("model", d.model().toString());
        root.addProperty("anchor", d.anchor().name());
        if (d.anchorCell() != null) {
            JsonArray cell = new JsonArray();
            cell.add(d.anchorCell().getX());
            cell.add(d.anchorCell().getY());
            cell.add(d.anchorCell().getZ());
            root.add("anchor_cell", cell);
        }

        JsonObject materials = new JsonObject();
        for (Map.Entry<String, MaterialSpec> entry : d.materials().entrySet()) {
            JsonObject material = new JsonObject();
            material.addProperty("texture", entry.getValue().texture().toString());
            if (entry.getValue().renderType() != null) {
                material.addProperty("render_type", entry.getValue().renderType().toString());
            }
            material.addProperty("cull", entry.getValue().cull());
            materials.add(entry.getKey(), material);
        }
        root.add("materials", materials);

        JsonArray statics = new JsonArray();
        for (String group : d.staticGroups()) statics.add(group);
        root.add("static_groups", statics);

        JsonArray animated = new JsonArray();
        for (AnimationGroupSpec spec : d.animatedGroups()) {
            JsonObject group = new JsonObject();
            group.addProperty("group", spec.group());
            if (spec.parent() != null) group.addProperty("parent", spec.parent());
            JsonArray pivot = new JsonArray();
            pivot.add(spec.pivotX());
            pivot.add(spec.pivotY());
            pivot.add(spec.pivotZ());
            group.add("pivot", pivot);
            if (spec.axis() != null) {
                group.addProperty("axis", spec.axis().name().toLowerCase(Locale.ROOT));
            }
            group.addProperty("mode", spec.mode().name().toLowerCase(Locale.ROOT));
            if (spec.stateKey() != null) group.addProperty("state", spec.stateKey());
            group.addProperty("speed", spec.speed());
            group.addProperty("distance", spec.distance());
            group.addProperty("phase", spec.phase());
            group.addProperty("offset", spec.offset());
            if (spec.controller() != null) {
                group.addProperty("controller", spec.controller().toString());
            }
            if (spec.visibleIf() != null) group.addProperty("visible_if", spec.visibleIf());
            animated.add(group);
        }
        root.add("animated_groups", animated);

        JsonArray passes = new JsonArray();
        for (RenderPassSpec pass : d.passes()) {
            JsonObject out = new JsonObject();
            out.addProperty("group", pass.group());
            out.addProperty("blend", pass.blend().name());
            out.addProperty("lighting", pass.lighting().name());
            out.addProperty("cull", pass.cull());
            out.addProperty("emissive", pass.emissive());
            out.addProperty("depth_write", pass.depthWrite());
            out.addProperty("order", pass.order());
            if (pass.colorState() != null) out.addProperty("color_state", pass.colorState());
            if (pass.alphaState() != null) out.addProperty("alpha_state", pass.alphaState());
            if (pass.uvScrollState() != null) out.addProperty("uv_scroll_state", pass.uvScrollState());
            if (pass.pulseState() != null) out.addProperty("pulse_state", pass.pulseState());
            if (pass.renderType() != null) out.addProperty("render_type", pass.renderType().toString());
            if (pass.visibleIf() != null) out.addProperty("visible_if", pass.visibleIf());
            JsonArray color = new JsonArray();
            color.add(pass.red());
            color.add(pass.green());
            color.add(pass.blue());
            out.add("color", color);
            out.addProperty("alpha", pass.alpha());
            passes.add(out);
        }
        root.add("passes", passes);

        if (d.itemModel() != null) root.addProperty("item_model", d.itemModel().toString());
        JsonObject pose = new JsonObject();
        pose.addProperty("pose", d.itemPose().pose());
        JsonArray poseGroups = new JsonArray();
        for (String group : d.itemPose().groups()) poseGroups.add(group);
        pose.add("groups", poseGroups);
        root.add("item_pose", pose);

        if (d.renderer() != null) root.addProperty("renderer", d.renderer().toString());

        DisplayItemSpec display = d.displayItem();
        if (display != null) {
            JsonObject item = new JsonObject();
            JsonArray translation = new JsonArray();
            translation.add(display.x());
            translation.add(display.y());
            translation.add(display.z());
            item.add("translation", translation);
            JsonArray rotation = new JsonArray();
            rotation.add(display.rotationX());
            rotation.add(display.rotationY());
            rotation.add(display.rotationZ());
            item.add("rotation", rotation);
            item.addProperty("scale", display.scale());
            root.add("display_item", item);
        }
        return root;
    }
}
