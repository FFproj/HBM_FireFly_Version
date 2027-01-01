package com.fireflytech.core.api.rbmk;

/**
 * A console/gauge/graph column that observes one reactor. Instruments run after the columns have
 * ticked, so they always see the current tick's totals. They must be cheap: heavy UI data belongs
 * in {@link RbmkReactorSnapshot}s generated every few ticks.
 */
public interface RbmkInstrument {

    /** Called once per reactor tick with the live view. */
    void update(RbmkReactorView view);
}
