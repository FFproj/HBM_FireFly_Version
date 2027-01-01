package com.fireflytech.core.common.network.nodes;

import org.jetbrains.annotations.ApiStatus;

/**
 * Reusable per-network settlement buffers. One instance per strategy; {@link #clear()} resets
 * counts but keeps the arrays/sets so the tick path does not allocate.
 */
@ApiStatus.Internal
public abstract class SettlementScratch {

    public abstract void clear();
}
