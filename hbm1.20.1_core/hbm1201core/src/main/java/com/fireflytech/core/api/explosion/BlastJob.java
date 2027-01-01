package com.fireflytech.core.api.explosion;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/**
 * One paced blast instance. The core scheduler starts it, ticks it once per server tick, and
 * finishes/cancels it. Custom shapes only need to implement this contract.
 *
 * <p>State that must survive a restart goes into {@link #save()}; the scheduler stores the
 * returned tag and calls {@link #load(CompoundTag)} on the recreated job. The world position and
 * spec are stored by the scheduler, so they do not need to be duplicated here.</p>
 */
public interface BlastJob {

    /** Called once right after creation (not after a reload). */
    void start(ServerLevel level);

    /** Advances one tick; return true when the blast is complete. */
    boolean tick(ServerLevel level);

    /** Crater complete; cleanup and aftermath go here. */
    default void finish(ServerLevel level) {
    }

    /** Aborted by a command; release tickets/resources. */
    default void cancel(ServerLevel level) {
    }

    default CompoundTag save() {
        return new CompoundTag();
    }

    default void load(CompoundTag tag) {
    }
}
