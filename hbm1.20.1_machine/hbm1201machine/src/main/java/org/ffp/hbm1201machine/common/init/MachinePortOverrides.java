package org.ffp.hbm1201machine.common.init;

import java.util.Set;

/**
 * Manual port-model overrides that intentionally differ from the extracted old data.
 *
 * <p>{@code anyShellConducts}: the old port table only exposes a few cells (e.g. the pump's four
 * bottom edge centres). Those cells are hard to find in game, so cables/pipes placed against the
 * visible shell appeared dead. For these machines every non-port shell cell registers as a
 * connectivity-only conduit; the old port cells stay terminals and carry the capability. The net
 * therefore reaches the machine from any shell cell, while the storage itself is still exposed
 * only at the declared ports.
 */
public final class MachinePortOverrides {

    private static final Set<String> ANY_SHELL_CONDUCTS = Set.of(
        "pump_electric"
    );

    private MachinePortOverrides() {
    }

    public static boolean anyShellConducts(String machine) {
        return ANY_SHELL_CONDUCTS.contains(machine);
    }
}
