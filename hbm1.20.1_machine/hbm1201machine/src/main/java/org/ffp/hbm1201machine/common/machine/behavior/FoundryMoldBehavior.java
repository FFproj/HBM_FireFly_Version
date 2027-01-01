package org.ffp.hbm1201machine.common.machine.behavior;

/** Foundry mold block (old {@code TileEntityFoundryMold}): small molds, pour or side flow. */
public final class FoundryMoldBehavior extends FoundryCastingBehavior {

    public static final String MACHINE = "foundry_mold";

    @Override
    public boolean largeMold() {
        return false;
    }
}
