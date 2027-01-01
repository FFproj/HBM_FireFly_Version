package org.ffp.hbm1201machine.common.init;

import java.util.Set;

/**
 * Which old HBM multiblocks gave <em>every</em> dummy cell an inventory proxy.
 *
 * <p>Most machine blocks returned {@code TileEntityProxyCombo().inventory()} for every non-core
 * meta, so a hopper could attach to any shell cell. A few (the arc furnace, the fluid tank, the
 * pump) only gave item/fluid proxies to the {@code extra} port cells (meta 6-11); ordinary fill
 * cells had no tile entity at all. This set encodes the first group; machines not listed expose
 * item automation only on their declared port cells (plus the master).
 *
 * <p>Reference: {@code _old-hbm-src/.../blocks/machine/*#createNewTileEntity}.
 */
public final class MachineProxyInventory {

    private static final Set<String> ALL_CELLS = Set.of(
        "furnace_iron",
        "furnace_steel",
        "heater_firebox",
        "machine_wood_burner"
    );

    private MachineProxyInventory() {}

    public static boolean onAllCells(String machine) {
        return ALL_CELLS.contains(machine);
    }
}
