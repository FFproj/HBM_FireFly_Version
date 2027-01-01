package com.fireflytech.core.api.machine;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Declarative description of one addon machine (D1, 分析/241). A spec is collected by a
 * {@link MachineKit} and registered as a block, block item and behaviour factory.
 *
 * <p>GUI/render declarations are added in later stages; this class stays additive so existing
 * addon code keeps compiling.
 */
public final class MachineSpec {

    private final String id;
    private final MachineDefinition definition;

    @Nullable
    private final Supplier<MachineBehavior> behaviorFactory;
    private final MachineShapeProvider shape;
    private final MachineFaceSpec faces;
    @Nullable
    private final BlockBehaviour.Properties properties;
    @Nullable
    private final ResourceLocation creativeTab;
    @Nullable
    private final MachineGuiSpec gui;
    @Nullable
    private final MachineMenuFactory customMenu;
    @Nullable
    private final com.fireflytech.core.api.render.MachineRenderSpec render;
    @Nullable
    private final String displayName;

    private MachineSpec(String id, MachineDefinition definition,
                        @Nullable Supplier<MachineBehavior> behaviorFactory,
                        MachineShapeProvider shape,
                        MachineFaceSpec faces,
                        @Nullable BlockBehaviour.Properties properties,
                        @Nullable ResourceLocation creativeTab,
                        @Nullable MachineGuiSpec gui,
                        @Nullable MachineMenuFactory customMenu,
                        @Nullable com.fireflytech.core.api.render.MachineRenderSpec render,
                        @Nullable String displayName) {
        this.id = id;
        this.definition = definition;
        this.behaviorFactory = behaviorFactory;
        this.shape = shape;
        this.faces = faces;
        this.properties = properties;
        this.creativeTab = creativeTab;
        this.gui = gui;
        this.customMenu = customMenu;
        this.render = render;
        this.displayName = displayName;
    }

    public static Builder of(String id, MachineDefinition definition) {
        return new Builder(id, definition);
    }

    /** Registry path of the block/item inside the kit's modid, e.g. {@code my_machine}. */
    public String id() {
        return id;
    }

    public MachineDefinition definition() {
        return definition;
    }

    /** Factory for the per-block-entity behaviour, or {@code null} for a passive machine. */
    @Nullable
    public Supplier<MachineBehavior> behaviorFactory() {
        return behaviorFactory;
    }

    public boolean hasBehavior() {
        return behaviorFactory != null;
    }

    /** Collision/targeting shape; defaults to a full cube. */
    public MachineShapeProvider shape() {
        return shape;
    }

    /** Static per-face connection boundary; runtime player config can only narrow it (P2b). */
    public MachineFaceSpec faces() {
        return faces;
    }

    /** Block properties, or {@code null} to use the kit's machine defaults. */
    @Nullable
    public BlockBehaviour.Properties properties() {
        return properties;
    }

    /** Creative tab to place the item in; {@code null} means the kit's default tab. */
    @Nullable
    public ResourceLocation creativeTab() {
        return creativeTab;
    }

    /** Declarative GUI, or {@code null} for a GUI-less machine. */
    @Nullable
    public MachineGuiSpec gui() {
        return gui;
    }

    /**
     * Fully custom menu, or {@code null} for machines without a menu. Takes precedence over
     * {@link #gui()}; the kit registers a dedicated menu type exposed by
     * {@link MachineHandle#customMenuType()}.
     */
    @Nullable
    public MachineMenuFactory customMenu() {
        return customMenu;
    }

    /** Code-authored render descriptor, or {@code null} to use JSON assets only. */
    @Nullable
    public com.fireflytech.core.api.render.MachineRenderSpec render() {
        return render;
    }

    /** English display name used by datagen, or {@code null} to derive one from the id. */
    @Nullable
    public String displayName() {
        return displayName;
    }

    public static final class Builder {

        private final String id;
        private final MachineDefinition definition;

        @Nullable
        private Supplier<MachineBehavior> behaviorFactory;
        private MachineShapeProvider shape = facing -> net.minecraft.world.phys.shapes.Shapes.block();
        private MachineFaceSpec faces = MachineFaceSpec.ALL;
        @Nullable
        private BlockBehaviour.Properties properties;
        @Nullable
        private ResourceLocation creativeTab;
        @Nullable
        private MachineGuiSpec gui;
        @Nullable
        private MachineMenuFactory customMenu;
        @Nullable
        private com.fireflytech.core.api.render.MachineRenderSpec render;
        @Nullable
        private String displayName;

        private Builder(String id, MachineDefinition definition) {
            this.id = id;
            this.definition = definition;
        }

        public Builder behavior(Supplier<MachineBehavior> factory) {
            this.behaviorFactory = Objects.requireNonNull(factory, "factory");
            return this;
        }

        public Builder shape(MachineShapeProvider shape) {
            this.shape = Objects.requireNonNull(shape, "shape");
            return this;
        }

        /**
         * Static per-face connection rules, e.g. only the four horizontal faces accept cables:
         * {@code faces(MachineFaceSpec.builder()
         *     .deny(Direction.DOWN, MachineCapability.ENERGY)
         *     .deny(Direction.UP, MachineCapability.ENERGY)
         *     .build())}.
         */
        public Builder faces(MachineFaceSpec faces) {
            this.faces = Objects.requireNonNull(faces, "faces");
            return this;
        }

        public Builder properties(BlockBehaviour.Properties properties) {
            this.properties = Objects.requireNonNull(properties, "properties");
            return this;
        }

        public Builder creativeTab(ResourceLocation tab) {
            this.creativeTab = Objects.requireNonNull(tab, "tab");
            return this;
        }

        /** Declarative GUI rendered by the core menu/screen (分析/241 P3). */
        public Builder gui(MachineGuiSpec gui) {
            this.gui = Objects.requireNonNull(gui, "gui");
            return this;
        }

        /**
         * Replaces the declarative menu with a custom one (分析/241 P3 收尾). The kit registers a
         * menu type per spec; register the matching screen in the addon's client setup with
         * {@code MenuScreens.register(handle.customMenuType().get(), MyScreen::new)}.
         */
        public Builder customMenu(MachineMenuFactory factory) {
            this.customMenu = Objects.requireNonNull(factory, "factory");
            return this;
        }

        /** Code-authored render descriptor registered by the kit's client hook (分析/241 P4). */
        public Builder render(com.fireflytech.core.api.render.MachineRenderSpec render) {
            this.render = Objects.requireNonNull(render, "render");
            return this;
        }

        /** English display name for datagen; defaults to a title-cased id. */
        public Builder displayName(String name) {
            this.displayName = Objects.requireNonNull(name, "displayName");
            return this;
        }

        public MachineSpec build() {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(definition, "definition");
            if (!ResourceLocation.isValidPath(id)) {
                throw new IllegalArgumentException("Invalid machine id '" + id
                    + "' (expected a lowercase registry path without namespace)");
            }
            if (!id.equals(definition.id())) {
                throw new IllegalArgumentException("Machine id '" + id
                    + "' must match definition id '" + definition.id() + "'");
            }
            return new MachineSpec(id, definition, behaviorFactory, shape, faces, properties,
                creativeTab, gui, customMenu, render, displayName);
        }
    }
}
