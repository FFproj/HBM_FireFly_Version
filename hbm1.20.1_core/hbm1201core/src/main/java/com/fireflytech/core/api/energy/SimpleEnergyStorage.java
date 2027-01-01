package com.fireflytech.core.api.energy;

/**
 * Default concrete {@link HbmEnergyStorage}: a long-backed {@link EnergyStorage64} exposed with
 * the same {@code int} constructor as before, so existing machines keep their signature while
 * their buffer silently gains 64-bit headroom. Machines with custom logic implement the
 * interface directly.
 */
public class SimpleEnergyStorage extends EnergyStorage64 {

    public SimpleEnergyStorage(int capacity, int maxReceive, int maxExtract) {
        super(capacity, maxReceive, maxExtract);
    }
}
