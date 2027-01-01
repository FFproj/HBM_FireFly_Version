package com.fireflytech.core.api.energy;

/**
 * Energy cable tiers. This is a throughput cap only: no voltage, no per-block loss and no
 * explosion (see D3). A component's total transfer per tick is capped by the smallest tier among
 * its conduits (the "weakest link" model).
 */
public enum CableTier {
    LV(1_000L),
    MV(4_000L),
    HV(16_000L),
    EV(64_000L);

    private final long transferPerTick;

    CableTier(long transferPerTick) {
        this.transferPerTick = transferPerTick;
    }

    /** FE/t cap contributed by one cable of this tier. */
    public long transferPerTick() {
        return transferPerTick;
    }
}
