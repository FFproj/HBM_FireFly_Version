package com.fireflytech.core.api.rbmk;

import net.minecraft.server.level.ServerLevel;

/**
 * Per-tick data handed to {@link RbmkColumn#onReactorTick}. The context is reused for every
 * column of one reactor in the same tick; implementations must not store it.
 */
public record RbmkTickContext(ServerLevel level, long gameTime, int reactorTick, RbmkRules rules) {
}
