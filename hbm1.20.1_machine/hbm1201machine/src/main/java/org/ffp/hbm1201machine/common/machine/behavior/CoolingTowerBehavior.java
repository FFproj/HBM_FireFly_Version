package org.ffp.hbm1201machine.common.machine.behavior;

/**
 * Cooling towers (old {@code TileEntityTowerSmall} / {@code TileEntityTowerLarge}).
 *
 * <p>Both are plain condensers with a much larger shell: spent steam in, water out, 1:1, no FE and
 * no menu — the only differences are the tank sizes (the old configurable defaults, 1,000 mB for
 * the small tower and 10,000 mB for the large one). The conversion loop, saving and the status
 * lines are inherited from {@link CondenserBehavior}.
 *
 * <p>Not ported yet: the old client particle plume (`ClientConfig.COOLING_TOWER_PARTICLES`) and the
 * sound events.
 */
public final class CoolingTowerBehavior extends CondenserBehavior {

    public static final String TOWER_SMALL = "machine_tower_small";
    public static final String TOWER_LARGE = "machine_tower_large";

    public static final int SMALL_TANK = 1_000;
    public static final int LARGE_TANK = 10_000;

    public CoolingTowerBehavior(int tankSize) {
        super(tankSize, tankSize);
    }
}
