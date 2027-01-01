package com.fireflytech.core.common.network.nodes;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.server.level.ServerLevel;

/** Domain settlement for one node graph (energy, fluid, item, connectivity). */
@FunctionalInterface
@ApiStatus.Internal
public interface SettleStrategy {

    void settle(ServerLevel level, NodeGraph graph);
}
