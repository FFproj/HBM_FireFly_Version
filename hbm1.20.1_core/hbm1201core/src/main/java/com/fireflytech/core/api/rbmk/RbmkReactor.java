package com.fireflytech.core.api.rbmk;

/**
 * A live reactor. Obtained from {@link RbmkReactors#find(net.minecraft.world.level.Level,
 * net.minecraft.core.BlockPos)}. Exposes a read-only view plus the few write operations the core
 * permits (mark dirty, control-rod insertion, meltdown). Flux and heat arrays are deliberately
 * never exposed.
 */
public interface RbmkReactor {

    /** Read-only live state. */
    RbmkReactorView view();

    /** Fresh snapshot; callers should not call this every tick for large reactors. */
    RbmkReactorSnapshot snapshot();

    /** Forces topology/column cache rebuild on the next tick. */
    void markDirty();

    /** Triggers a meltdown unless the {@link RbmkEvents.Meltdown} event cancels it. */
    void meltdown(RbmkMeltdownCause cause);

    /** Drives every control rod to full insertion; the rods still move at their own speed. */
    default void scram() {
        for (RbmkColumn column : view().columns()) {
            if (column instanceof RbmkControlRod rod) rod.setTarget(1.0D);
        }
    }

    /** Insertion of the first control rod at x/z, or 0. */
    double insertion(int x, int z);

    /**
     * Sets every control rod at x/z.
     *
     * @return true when at least one rod was found
     */
    boolean setInsertion(int x, int z, double value);
}
