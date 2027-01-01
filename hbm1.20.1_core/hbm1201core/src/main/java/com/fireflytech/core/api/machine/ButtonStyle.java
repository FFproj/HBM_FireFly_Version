package com.fireflytech.core.api.machine;

/**
 * Rendering/interaction style of a declarative GUI button (分析/241 P3 收尾). {@link #TOGGLE}
 * buttons receive a 0/1 state from {@link MachineGuiButtonHandler#guiButtonState} and draw it as an
 * on/off control; {@link #BUTTON} is a momentary action.
 */
public enum ButtonStyle {
    BUTTON,
    TOGGLE
}
