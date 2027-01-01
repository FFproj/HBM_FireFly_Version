package org.ffp.hbm1201resource.common.item;

import java.util.List;

/** Generated M5 machine upgrades — do not edit by hand. */
public final class LegacyUpgradeData {

    public record Info(String id, String name, String type, int tier, int stackSize) {}

    public static final List<Info> ALL = List.of(
        new Info("upgrade_speed_1", "Speed Upgrade Mk.I", "SPEED", 1, 1),
        new Info("upgrade_speed_2", "Speed Upgrade Mk.II", "SPEED", 2, 1),
        new Info("upgrade_speed_3", "Speed Upgrade Mk.III", "SPEED", 3, 1),
        new Info("upgrade_effect_1", "Effectiveness Upgrade Mk.I", "EFFECT", 1, 1),
        new Info("upgrade_effect_2", "Effectiveness Upgrade Mk.II", "EFFECT", 2, 1),
        new Info("upgrade_effect_3", "Effectiveness Upgrade Mk.III", "EFFECT", 3, 1),
        new Info("upgrade_power_1", "Power Saving Upgrade Mk.I", "POWER", 1, 1),
        new Info("upgrade_power_2", "Power Saving Upgrade Mk.II", "POWER", 2, 1),
        new Info("upgrade_power_3", "Power Saving Upgrade Mk.III", "POWER", 3, 1),
        new Info("upgrade_fortune_1", "Fortune Upgrade Mk.I", "FORTUNE", 1, 1),
        new Info("upgrade_fortune_2", "Fortune Upgrade Mk.II", "FORTUNE", 2, 1),
        new Info("upgrade_fortune_3", "Fortune Upgrade Mk.III", "FORTUNE", 3, 1),
        new Info("upgrade_afterburn_1", "Afterburner Upgrade Mk.I", "AFTERBURN", 1, 1),
        new Info("upgrade_afterburn_2", "Afterburner Upgrade Mk.II", "AFTERBURN", 2, 1),
        new Info("upgrade_afterburn_3", "Afterburner Upgrade Mk.III", "AFTERBURN", 3, 1),
        new Info("upgrade_overdrive_1", "Overdrive Upgrade Mk.I", "OVERDRIVE", 1, 1),
        new Info("upgrade_overdrive_2", "Overdrive Upgrade Mk.II", "OVERDRIVE", 2, 1),
        new Info("upgrade_overdrive_3", "Overdrive Upgrade Mk.III", "OVERDRIVE", 3, 1),
        new Info("upgrade_stack_1", "Stack Ejection Upgrade Mk.I", "STACK", 1, 1),
        new Info("upgrade_stack_2", "Stack Ejection Upgrade Mk.II", "STACK", 2, 1),
        new Info("upgrade_stack_3", "Stack Ejection Upgrade Mk.III", "STACK", 3, 1),
        new Info("upgrade_ejector_1", "Ejection Speed Upgrade Mk.I", "EJECTOR", 1, 1),
        new Info("upgrade_ejector_2", "Ejection Speed Upgrade Mk.II", "EJECTOR", 2, 1),
        new Info("upgrade_ejector_3", "Ejection Speed Upgrade Mk.III", "EJECTOR", 3, 1),
        new Info("upgrade_radius", "Emitter Radius Upgrade", "RADIUS", 0, 16),
        new Info("upgrade_health", "Emitter Health Upgrade", "HEALTH", 0, 16),
        new Info("upgrade_smelter", "Smelter Upgrade", "SMELTER", 0, 1),
        new Info("upgrade_shredder", "Shredder Upgrade", "SHREDDER", 0, 1),
        new Info("upgrade_centrifuge", "Centrifuge Upgrade", "CENTRIFUGE", 0, 1),
        new Info("upgrade_crystallizer", "Crystallizer Upgrade", "CRYSTALLIZER", 0, 1),
        new Info("upgrade_nullifier", "Scrap Destroyer Upgrade", "NULLIFIER", 0, 1),
        new Info("upgrade_screm", "Screaming Scientist Upgrade", "SCREM", 0, 1),
        new Info("upgrade_gc_speed", "Gas Centrifuge Overclocking Upgrade", "GC_SPEED", 0, 1),
        new Info("upgrade_5g", "5G Radiation Emitter Upgrade", "5G", 0, 1),
        new Info("upgrade_muffler", "Muffler", "MUFFLER", 0, 1),
        new Info("upgrade_template", "Machine Upgrade Template", "TEMPLATE", 0, 1)
    );


    private LegacyUpgradeData() {}
}
