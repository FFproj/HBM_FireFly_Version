package com.fireflytech.core.api.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * Read-only reactor state. Everything in this interface is safe to read from a column, an
 * instrument, a control logic or another mod; write operations live on {@link RbmkReactor}.
 */
public interface RbmkReactorView {

    Level level();

    /** Inclusive bounds of the reactor. */
    BlockPos min();

    BlockPos max();

    /** All loaded columns, in deterministic x/z/y order. */
    Collection<RbmkColumn> columns();

    /** Columns sharing the given x/z, bottom to top. */
    Collection<RbmkColumn> columnsAt(int x, int z);

    @Nullable
    RbmkColumn column(BlockPos pos);

    /** Total flux currently carried by the reactor graph. */
    double totalFlux();

    /** Total stored heat across all columns. */
    double totalHeat();

    /** Highest single-column heat. */
    double maxHeat();

    double averageHeat();

    int columnCount();

    int fuelRodCount();

    /** True when the reactor has self-sustaining flux. */
    boolean critical();

    /**
     * Doubling period in ticks from the last reactivity change, or {@code 0} when unknown. Kept
     * for the console's period graph; R1 computes it from the flux history.
     */
    double periodTicks();

    RbmkReactorStatus status();
}
