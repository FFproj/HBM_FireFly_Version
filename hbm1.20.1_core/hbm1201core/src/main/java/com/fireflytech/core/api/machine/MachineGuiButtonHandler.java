package com.fireflytech.core.api.machine;

/**
 * Behaviour-side handling for declarative GUI buttons (分析/241 P3 收尾). The server calls
 * {@link #onGuiButton} when the player presses a {@link ButtonSpec}; {@link #guiButtonState}
 * supplies the mirrored 0/1 value drawn by {@link ButtonStyle#TOGGLE} buttons.
 *
 * <p>Both methods run on the logical side that owns the data: the server menu evaluates the state
 * suppliers, the client menu only reads the mirrored data slots (same convention as
 * {@code MenuDataBuilder}).
 */
public interface MachineGuiButtonHandler {

    /** Handle a button press; return {@code true} when the press was applied. */
    boolean onGuiButton(MachineHost host, int buttonId);

    /** Current state of a toggle button: 0 = off, non-zero = on. */
    default int guiButtonState(MachineHost host, int buttonId) {
        return 0;
    }
}
