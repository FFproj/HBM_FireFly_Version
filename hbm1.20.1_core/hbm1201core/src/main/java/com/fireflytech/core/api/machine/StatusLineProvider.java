package com.fireflytech.core.api.machine;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Machines expose their live state through this provider (分析/232, moved to core in 分析/242
 * §1.1). The server reads the lines while a player looks at the block and pushes them to the
 * client look overlay. Lines may contain {@code §} formatting codes.
 *
 * <p>{@link #statusLine(MachineHost)} carries the structured state for GUIs/comparators; it is
 * optional so existing text-only providers keep working.
 */
public interface StatusLineProvider {

    /** Lines shown under the machine title; return an empty list to show nothing. */
    List<String> statusLines(MachineHost host);

    /** Structured state, or {@code null} when this provider only offers text. */
    @Nullable
    default MachineStatusLine statusLine(MachineHost host) {
        return null;
    }
}
