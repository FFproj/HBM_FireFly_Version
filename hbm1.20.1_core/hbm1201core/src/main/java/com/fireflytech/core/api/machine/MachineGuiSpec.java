package com.fireflytech.core.api.machine;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Declarative GUI description for a kit machine (分析/241 §3.4). The default
 * {@code CoreMachineMenu}/{@code CoreMachineScreen} render it. A spec that needs its own menu uses
 * {@link MachineSpec#customMenu()} instead (the API still never references client-only classes).
 * Buttons are declared here and handled by {@link MachineGuiButtonHandler}.
 *
 * <p>A spec declares only geometry and semantics. Slot contents, energy, progress and tanks are
 * read from the behaviour/host at runtime and synced through {@code ContainerData}; the client
 * never reads a block entity.
 */
public final class MachineGuiSpec {

    private final int width;
    private final int height;
    @Nullable private final ResourceLocation texture;
    @Nullable private final Component title;
    private final int playerInventoryY;
    private final List<SlotSpec> slots;
    private final List<TankSpec> tanks;
    @Nullable private final BarSpec energy;
    @Nullable private final BarSpec progress;
    private final List<ButtonSpec> buttons;

    private MachineGuiSpec(int width, int height, @Nullable ResourceLocation texture,
                           @Nullable Component title, int playerInventoryY,
                           List<SlotSpec> slots, List<TankSpec> tanks,
                           @Nullable BarSpec energy, @Nullable BarSpec progress,
                           List<ButtonSpec> buttons) {
        this.width = width;
        this.height = height;
        this.texture = texture;
        this.title = title;
        this.playerInventoryY = playerInventoryY;
        this.slots = List.copyOf(slots);
        this.tanks = List.copyOf(tanks);
        this.energy = energy;
        this.progress = progress;
        this.buttons = List.copyOf(buttons);
    }

    public static Builder builder(int width, int height) {
        return new Builder(width, height);
    }

    /** Safe empty spec used when a menu is opened without one (should not happen). */
    public static MachineGuiSpec fallback() {
        return builder(176, 166).build();
    }

    public int width() { return width; }
    public int height() { return height; }
    @Nullable public ResourceLocation texture() { return texture; }
    @Nullable public Component title() { return title; }
    public int playerInventoryY() { return playerInventoryY; }
    public List<SlotSpec> slots() { return slots; }
    public List<TankSpec> tanks() { return tanks; }
    @Nullable public BarSpec energyBar() { return energy; }
    @Nullable public BarSpec progressBar() { return progress; }
    public List<ButtonSpec> buttons() { return buttons; }

    public static final class Builder {

        private final int width;
        private final int height;
        @Nullable private ResourceLocation texture;
        @Nullable private Component title;
        private int playerInventoryY = -1;
        private final List<SlotSpec> slots = new ArrayList<>();
        private final List<TankSpec> tanks = new ArrayList<>();
        private final List<ButtonSpec> buttons = new ArrayList<>();
        @Nullable private BarSpec energy;
        @Nullable private BarSpec progress;

        private Builder(int width, int height) {
            this.width = width;
            this.height = height;
        }

        /** Optional 256x256 sheet; null draws a flat panel with the default slot frames. */
        public Builder texture(ResourceLocation texture) {
            this.texture = texture;
            return this;
        }

        public Builder title(Component title) {
            this.title = title;
            return this;
        }

        /** Main inventory row; defaults to {@code height - 82} (the old 176x166 layout). */
        public Builder playerInventoryY(int y) {
            this.playerInventoryY = y;
            return this;
        }

        public Builder slot(int index, int x, int y, SlotKind kind) {
            slots.add(new SlotSpec(index, x, y, Objects.requireNonNull(kind, "kind")));
            return this;
        }

        public Builder tank(int tankIndex, int x, int y, int width, int height, TankRole role) {
            tanks.add(new TankSpec(tankIndex, x, y, width, height,
                Objects.requireNonNull(role, "role")));
            return this;
        }

        public Builder energyBar(BarSpec bar) {
            this.energy = bar;
            return this;
        }

        public Builder progressBar(BarSpec bar) {
            this.progress = bar;
            return this;
        }

        /** Declarative button; presses reach {@link MachineGuiButtonHandler}. */
        public Builder button(ButtonSpec button) {
            buttons.add(Objects.requireNonNull(button, "button"));
            return this;
        }

        public MachineGuiSpec build() {
            int invY = playerInventoryY >= 0 ? playerInventoryY : Math.max(0, height - 82);
            return new MachineGuiSpec(width, height, texture, title, invY, slots, tanks,
                energy, progress, buttons);
        }
    }
}
