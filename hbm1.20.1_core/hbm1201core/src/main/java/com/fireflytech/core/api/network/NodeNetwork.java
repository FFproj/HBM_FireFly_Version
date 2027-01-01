package com.fireflytech.core.api.network;

import net.minecraft.core.BlockPos;

/**
 * A node network: positions registered as either conduits (connectivity only) or terminals
 * (capability-bearing cells). Implementations live in {@code common/network/nodes}.
 *
 * <p>All methods are called on the server thread. Registration is idempotent per position.
 */
public interface NodeNetwork {

    NetworkKey key();

    /**
     * Register a node. {@code owner} is the identity used to merge several cells that delegate to
     * one storage/tank (e.g. ports of a multiblock machine point at the master cell); pass the
     * node's own position for ordinary terminals and conduits.
     */
    void register(BlockPos pos, boolean conduit, BlockPos owner);

    /** Unregister a node; returns true if it was present. */
    boolean unregister(BlockPos pos);

    boolean isRegistered(BlockPos pos);

    int nodeCount();

    /** Drop every node and cached component. Called on world unload. */
    void clear();
}
