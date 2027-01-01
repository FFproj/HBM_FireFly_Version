package com.fireflytech.core.api.render;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Code-authored render descriptor for kit machines (分析/241 §3.5). The builder produces the same
 * {@link MachineRenderDescriptor} the JSON loader produces, so the static model loader, BER and
 * asset pipeline see one schema.
 *
 * <p>Controller <em>factories</em> stay out of this API (they reference client classes); an addon
 * registers them through {@code MachineRenderRegistry.registerController} and references the id
 * here with {@link #controller(String, ResourceLocation, float, float, float)}.
 */
public final class MachineRenderSpec {

    private final ResourceLocation model;
    @Nullable private final ResourceLocation mtl;
    private final Map<String, MaterialSpec> materials;
    private final RenderBackend backend;
    private final RenderAnchor anchor;
    @Nullable private final BlockPos anchorCell;
    private final List<String> staticGroups;
    private final List<AnimationGroupSpec> animatedGroups;
    @Nullable private final ResourceLocation itemModel;
    private final ItemPoseSpec itemPose;
    @Nullable private final DisplayItemSpec displayItem;
    @Nullable private final ResourceLocation renderer;
    private final List<RenderPassSpec> passes;

    private MachineRenderSpec(ResourceLocation model, @Nullable ResourceLocation mtl,
                              Map<String, MaterialSpec> materials, RenderBackend backend,
                              RenderAnchor anchor, @Nullable BlockPos anchorCell,
                              List<String> staticGroups,
                              List<AnimationGroupSpec> animatedGroups,
                              @Nullable ResourceLocation itemModel, ItemPoseSpec itemPose,
                              @Nullable DisplayItemSpec displayItem,
                              @Nullable ResourceLocation renderer,
                              List<RenderPassSpec> passes) {
        this.model = model;
        this.mtl = mtl;
        // Keep declaration order: datagen and the "first material" defaults must be deterministic.
        this.materials = Collections.unmodifiableMap(new LinkedHashMap<>(materials));
        this.backend = backend;
        this.anchor = anchor;
        this.anchorCell = anchorCell;
        this.staticGroups = List.copyOf(staticGroups);
        this.animatedGroups = List.copyOf(animatedGroups);
        this.itemModel = itemModel;
        this.itemPose = itemPose;
        this.displayItem = displayItem;
        this.renderer = renderer;
        this.passes = List.copyOf(passes);
    }

    public static Builder builder() {
        return new Builder();
    }

    public ResourceLocation model() { return model; }
    @Nullable public ResourceLocation mtl() { return mtl; }
    public Map<String, MaterialSpec> materials() { return materials; }
    public RenderBackend backend() { return backend; }
    public List<String> staticGroups() { return staticGroups; }
    public List<AnimationGroupSpec> animatedGroups() { return animatedGroups; }
    @Nullable public ResourceLocation itemModel() { return itemModel; }
    public ItemPoseSpec itemPose() { return itemPose; }

    /** Builds and validates the descriptor for a machine id (namespace:id from the kit). */
    public MachineRenderDescriptor toDescriptor(ResourceLocation machine) {
        MachineRenderDescriptor descriptor = new MachineRenderDescriptor(
            MachineRenderDescriptor.SCHEMA_VERSION, machine, backend, model, anchor, anchorCell,
            materials, staticGroups, animatedGroups, passes, itemModel, itemPose, renderer,
            displayItem);
        List<String> problems = RenderDescriptorValidator.validate(descriptor);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("Invalid render spec for " + machine + ": "
                + String.join("; ", problems));
        }
        return descriptor;
    }

    public static final class Builder {

        private ResourceLocation model;
        @Nullable private ResourceLocation mtl;
        private final Map<String, MaterialSpec> materials = new LinkedHashMap<>();
        private RenderBackend backend = RenderBackend.HYBRID;
        private RenderAnchor anchor = RenderAnchor.MASTER;
        @Nullable private BlockPos anchorCell;
        private final List<String> staticGroups = new ArrayList<>();
        private final List<AnimationGroupSpec> animatedGroups = new ArrayList<>();
        @Nullable private ResourceLocation itemModel;
        private ItemPoseSpec itemPose = ItemPoseSpec.STATIC_ALL;
        @Nullable private DisplayItemSpec displayItem;
        @Nullable private ResourceLocation renderer;
        private final List<RenderPassSpec> passes = new ArrayList<>();

        private Builder() {
        }

        public Builder model(ResourceLocation obj) {
            this.model = Objects.requireNonNull(obj, "model");
            return this;
        }

        public Builder mtl(@Nullable ResourceLocation mtl) {
            this.mtl = mtl;
            return this;
        }

        /** Convenience for the common single-material model ({@code base}). */
        public Builder texture(ResourceLocation texture) {
            return material("base", texture, "cutout", true);
        }

        public Builder material(String name, ResourceLocation texture, String renderType,
                                boolean cull) {
            ResourceLocation type = renderType == null || renderType.isBlank()
                ? null : new ResourceLocation(renderType);
            materials.put(name, new MaterialSpec(name, texture, type, cull));
            return this;
        }

        public Builder backend(RenderBackend backend) {
            this.backend = Objects.requireNonNull(backend, "backend");
            return this;
        }

        public Builder anchor(RenderAnchor anchor) {
            this.anchor = Objects.requireNonNull(anchor, "anchor");
            return this;
        }

        public Builder anchorCell(BlockPos cell) {
            this.anchorCell = cell;
            return this;
        }

        public Builder staticGroup(String... groups) {
            for (String group : groups) {
                if (group != null && !group.isBlank()) staticGroups.add(group);
            }
            return this;
        }

        /** Raw animated group (use the helpers below for the built-in modes). */
        public Builder animated(AnimationGroupSpec spec) {
            animatedGroups.add(Objects.requireNonNull(spec, "spec"));
            return this;
        }

        public Builder rotate(String group, Direction.Axis axis, String stateKey, float speed,
                              float pivotX, float pivotY, float pivotZ) {
            return animated(new AnimationGroupSpec(group, null, pivotX, pivotY, pivotZ, axis,
                AnimationMode.CONTINUOUS, stateKey, speed, 0.0F, 0.0F, 0.0F, null, null));
        }

        public Builder oscillate(String group, Direction.Axis axis, String stateKey,
                                 float distance, float phase,
                                 float pivotX, float pivotY, float pivotZ) {
            return animated(new AnimationGroupSpec(group, null, pivotX, pivotY, pivotZ, axis,
                AnimationMode.OSCILLATE, stateKey, 1.0F, distance, phase, 0.0F, null, null));
        }

        public Builder door(String group, String stateKey,
                            float pivotX, float pivotY, float pivotZ) {
            return animated(new AnimationGroupSpec(group, null, pivotX, pivotY, pivotZ,
                Direction.Axis.Y, AnimationMode.DOOR, stateKey, 1.0F, 0.0F, 0.0F, 0.0F, null,
                null));
        }

        public Builder fluidFill(String group) {
            return animated(new AnimationGroupSpec(group, null, 0.0F, 0.0F, 0.0F, null,
                AnimationMode.FLUID, "fill", 1.0F, 0.0F, 0.0F, 0.0F, null, null));
        }

        public Builder progressTranslate(String group, Direction.Axis axis, float distance,
                                         float pivotX, float pivotY, float pivotZ) {
            return animated(new AnimationGroupSpec(group, null, pivotX, pivotY, pivotZ, axis,
                AnimationMode.PROGRESS, "progress", 1.0F, distance, 0.0F, 0.0F, null, null));
        }

        public Builder conditional(String group, String visibleIf) {
            return animated(new AnimationGroupSpec(group, null, 0.0F, 0.0F, 0.0F, null,
                AnimationMode.CONDITIONAL, null, 1.0F, 0.0F, 0.0F, 0.0F, null, visibleIf));
        }

        public Builder controller(String group, ResourceLocation controllerId,
                                  float pivotX, float pivotY, float pivotZ) {
            return animated(new AnimationGroupSpec(group, null, pivotX, pivotY, pivotZ, null,
                AnimationMode.CUSTOM, null, 1.0F, 0.0F, 0.0F, 0.0F, controllerId, null));
        }

        /** Sets the parent of an already-added animated group (nested matrices). */
        public Builder parent(String group, String parentGroup) {
            for (int i = 0; i < animatedGroups.size(); i++) {
                AnimationGroupSpec spec = animatedGroups.get(i);
                if (!spec.group().equals(group)) continue;
                animatedGroups.set(i, new AnimationGroupSpec(spec.group(), parentGroup,
                    spec.pivotX(), spec.pivotY(), spec.pivotZ(), spec.axis(), spec.mode(),
                    spec.stateKey(), spec.speed(), spec.distance(), spec.phase(), spec.offset(),
                    spec.controller(), spec.visibleIf()));
            }
            return this;
        }

        public Builder itemModel(ResourceLocation model) {
            this.itemModel = model;
            return this;
        }

        public Builder itemPose(ItemPoseSpec pose) {
            this.itemPose = Objects.requireNonNull(pose, "pose");
            return this;
        }

        public Builder displayItem(DisplayItemSpec spec) {
            this.displayItem = spec;
            return this;
        }

        public Builder renderer(ResourceLocation renderer) {
            this.renderer = renderer;
            return this;
        }

        public Builder pass(RenderPassSpec pass) {
            passes.add(Objects.requireNonNull(pass, "pass"));
            return this;
        }

        public MachineRenderSpec build() {
            if (model == null) {
                throw new IllegalStateException("render spec requires a model");
            }
            return new MachineRenderSpec(model, mtl, materials, backend, anchor, anchorCell,
                staticGroups, animatedGroups, itemModel, itemPose, displayItem, renderer,
                passes);
        }
    }
}
