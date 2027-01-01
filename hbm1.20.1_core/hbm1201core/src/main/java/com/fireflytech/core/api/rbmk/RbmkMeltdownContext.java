package com.fireflytech.core.api.rbmk;

import net.minecraft.server.level.ServerLevel;

/** Data handed to {@link RbmkColumn#onMeltdown}. */
public record RbmkMeltdownContext(ServerLevel level, RbmkReactorView reactor,
                                  RbmkMeltdownCause cause) {
}
