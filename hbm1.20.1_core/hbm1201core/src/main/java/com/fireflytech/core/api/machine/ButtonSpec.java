package com.fireflytech.core.api.machine;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * One button in a declarative GUI (分析/241 P3 收尾). The id is sent to
 * {@link MachineGuiButtonHandler#onGuiButton}; for {@link ButtonStyle#TOGGLE} the current 0/1 state
 * comes from {@link MachineGuiButtonHandler#guiButtonState}.
 *
 * <p>{@code label} is the default caption. A toggle may optionally supply {@code onLabel} /
 * {@code offLabel}; when absent the same label is drawn with the on/off background colour.
 */
public record ButtonSpec(int id, int x, int y, int width, int height, Component label,
                         ButtonStyle style, @Nullable Component tooltip,
                         @Nullable Component onLabel, @Nullable Component offLabel) {

    public ButtonSpec {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(style, "style");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Button " + id + " has a non-positive size");
        }
    }

    /** Momentary button with a static caption. */
    public static ButtonSpec button(int id, int x, int y, int width, int height, Component label) {
        return new ButtonSpec(id, x, y, width, height, label, ButtonStyle.BUTTON,
            null, null, null);
    }

    /** On/off button whose 0/1 state comes from the behaviour. */
    public static ButtonSpec toggle(int id, int x, int y, int width, int height, Component label) {
        return new ButtonSpec(id, x, y, width, height, label, ButtonStyle.TOGGLE,
            null, null, null);
    }

    public ButtonSpec withTooltip(Component tooltip) {
        return new ButtonSpec(id, x, y, width, height, label, style,
            Objects.requireNonNull(tooltip, "tooltip"), onLabel, offLabel);
    }

    /** Optional captions for the on/off states (only used by {@link ButtonStyle#TOGGLE}). */
    public ButtonSpec withStateLabels(Component onLabel, Component offLabel) {
        return new ButtonSpec(id, x, y, width, height, label, style, tooltip,
            Objects.requireNonNull(onLabel, "onLabel"), Objects.requireNonNull(offLabel, "offLabel"));
    }

    /** Caption drawn for the given toggle state. */
    public Component labelFor(int state) {
        if (state != 0 && onLabel != null) return onLabel;
        if (state == 0 && offLabel != null) return offLabel;
        return label;
    }
}
