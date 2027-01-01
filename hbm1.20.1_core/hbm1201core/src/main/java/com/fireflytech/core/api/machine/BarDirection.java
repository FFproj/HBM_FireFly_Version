package com.fireflytech.core.api.machine;

/**
 * Fill direction of an energy/progress bar; the default renderer clamps the fill.
 *
 * <p>{@link #UP} grows from the bottom, {@link #DOWN} from the top, {@link #LEFT} from the left
 * edge and {@link #RIGHT} from the right edge.
 */
public enum BarDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT
}
