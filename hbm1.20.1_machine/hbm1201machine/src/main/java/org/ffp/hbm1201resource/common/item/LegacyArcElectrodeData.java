package org.ffp.hbm1201resource.common.item;

import java.util.List;

/** Generated arc-furnace electrodes (fresh + burnt) — do not edit by hand. */
public final class LegacyArcElectrodeData {

    public record Info(String id, String burntId, String type, int maxDurability, String name, String burntName) {}

    public static final List<Info> ALL = List.of(
        new Info("arc_electrode_graphite", "arc_electrode_burnt_graphite", "graphite", 10, "Graphite Electrode", "Molten Graphite Electrode"),
        new Info("arc_electrode_lanthanium", "arc_electrode_burnt_lanthanium", "lanthanium", 100, "Lanthanium Electrode", "Molten Lanthanium Electrode"),
        new Info("arc_electrode_desh", "arc_electrode_burnt_desh", "desh", 500, "Desh Electrode", "Molten Desh Electrode"),
        new Info("arc_electrode_saturnite", "arc_electrode_burnt_saturnite", "saturnite", 1500, "Saturnite Electrode", "Molten Saturnite Electrode")
    );

    private LegacyArcElectrodeData() {}
}
