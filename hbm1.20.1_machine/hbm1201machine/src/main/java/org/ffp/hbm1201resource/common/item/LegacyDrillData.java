package org.ffp.hbm1201resource.common.item;

import java.util.List;

/** Generated M5 drillbits — do not edit by hand. */
public final class LegacyDrillData {

    public record Info(String id, String name, double speed, int tier, int fortune, boolean vein, boolean silk) {}

    public static final List<Info> ALL = List.of(
        new Info("drillbit_steel", "Steel Drillbit", 1D, 1, 0, false, false),
        new Info("drillbit_steel_diamond", "Steel Drillbit (Diamond-Tipped)", 1D, 1, 2, false, true),
        new Info("drillbit_hss", "High-Speed Steel Drillbit", 1.2D, 2, 0, true, false),
        new Info("drillbit_hss_diamond", "High-Speed Steel Drillbit (Diamond-Tipped)", 1.2D, 2, 3, true, true),
        new Info("drillbit_desh", "Desh Drillbit", 1.5D, 3, 1, true, true),
        new Info("drillbit_desh_diamond", "Desh Drillbit (Diamond-Tipped)", 1.5D, 3, 4, true, true),
        new Info("drillbit_tcalloy", "Technetium Steel Drillbit", 2D, 4, 1, true, true),
        new Info("drillbit_tcalloy_diamond", "Technetium Steel Drillbit (Diamond-Tipped)", 2D, 4, 4, true, true),
        new Info("drillbit_ferro", "Ferrouranium Drillbit", 2.5D, 5, 1, true, true),
        new Info("drillbit_ferro_diamond", "Ferrouranium Drillbit (Diamond-Tipped)", 2.5D, 5, 4, true, true)
    );


    private LegacyDrillData() {}
}
