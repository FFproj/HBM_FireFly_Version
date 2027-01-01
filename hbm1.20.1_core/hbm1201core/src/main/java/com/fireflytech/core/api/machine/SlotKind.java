package com.fireflytech.core.api.machine;

/**
 * Semantic slot role in a declarative GUI (分析/241 §3.4). The default menu binds all kinds to the
 * behaviour's {@link MachineBehavior#menuInventory()}; {@link #OUTPUT} additionally refuses player
 * inserts, matching the old machine GUIs.
 */
public enum SlotKind {
    NORMAL,
    INPUT,
    OUTPUT,
    BATTERY,
    FILTER,
    UPGRADE;

    public boolean playerCanInsert() {
        return this != OUTPUT;
    }
}
