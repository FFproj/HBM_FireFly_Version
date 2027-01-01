package com.fireflytech.core.api.machine;

/** One GUI slot: behaviour-inventory index plus panel coordinates (分析/241 §3.4). */
public record SlotSpec(int index, int x, int y, SlotKind kind) {
}
