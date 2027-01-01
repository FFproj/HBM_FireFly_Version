package com.fireflytech.core.api.machine;

import net.minecraft.network.chat.Component;

/**
 * Structured status plus the text shown to the player (分析/242 §1.1). The text defaults to the
 * shared translation key and can be overridden by a machine.
 */
public record MachineStatusLine(MachineStatus status, Component text) {

    public static MachineStatusLine of(MachineStatus status) {
        return new MachineStatusLine(status, Component.translatable(status.translationKey()));
    }
}
