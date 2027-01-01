package com.fireflytech.core.api.network;

import net.minecraft.core.BlockPos;

/**
 * Marker for a block entity whose inventory participates in the item network (N1). The routing
 * mode, filter and throughput API will be added together with {@code ItemNetwork}; this type only
 * fixes the contract's package and identity now.
 */
public interface ItemEndpoint {

    /** Position used as the endpoint's network node (usually the block's own position). */
    BlockPos networkPosition();
}
