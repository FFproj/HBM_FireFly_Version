package org.ffp.hbm1201resource.common.item;

import java.util.List;

/** Generated M5 battery items — do not edit by hand. */
public final class LegacyBatteryData {

    public record Info(String id, String name, long capacity, long maxReceive, long maxExtract, boolean selfCharging, boolean creative) {}

    public static final List<Info> ALL = List.of(
        new Info("battery_redstone", "Redstone Battery", 1800000L, 1000L, 100L, false, false),
        new Info("battery_lead", "Lead-Acid Battery", 18000000L, 10000L, 1000L, false, false),
        new Info("battery_lithium", "Lithium-Ion Battery", 180000000L, 100000L, 10000L, false, false),
        new Info("battery_sodium", "Sodium-Iron Battery", 900000000L, 500000L, 50000L, false, false),
        new Info("battery_schrabidium", "Schrabidium Battery", 4500000000L, 2500000L, 250000L, false, false),
        new Info("battery_quantum", "Quantum Battery", 18000000000L, 10000000L, 1000000L, false, false),
        new Info("capacitor_copper", "Copper Capacitor", 600000L, 1000L, 1000L, false, false),
        new Info("capacitor_gold", "Gold Capacitor", 6000000L, 10000L, 10000L, false, false),
        new Info("capacitor_niobium", "Niobium Capacitor", 60000000L, 100000L, 100000L, false, false),
        new Info("capacitor_tantalum", "Tantalum Capacitor", 300000000L, 500000L, 500000L, false, false),
        new Info("capacitor_bismuth", "Bismuth Capacitor", 1500000000L, 2500000L, 2500000L, false, false),
        new Info("capacitor_spark", "Spark Capacitor", 6000000000L, 10000000L, 10000000L, false, false),
        new Info("battery_sc_empty", "Empty Self-Charging Battery", 0L, 0L, 0L, true, false),
        new Info("battery_sc_waste", "Spent Fuel Self-Charging Battery", 150L, 0L, 150L, true, false),
        new Info("battery_sc_ra226", "Radium-226 Self-Charging Battery", 200L, 0L, 200L, true, false),
        new Info("battery_sc_tc99", "Technetium-99 Self-Charging Battery", 500L, 0L, 500L, true, false),
        new Info("battery_sc_co60", "Cobalt-60 Self-Charging Battery", 750L, 0L, 750L, true, false),
        new Info("battery_sc_pu238", "Plutonium-238 Self-Charging Battery", 1000L, 0L, 1000L, true, false),
        new Info("battery_sc_po210", "Polonium-210 Self-Charging Battery", 1250L, 0L, 1250L, true, false),
        new Info("battery_sc_au198", "Gold-198 Self-Charging Battery", 1500L, 0L, 1500L, true, false),
        new Info("battery_sc_pb209", "Lead-209 Self-Charging Battery", 2000L, 0L, 2000L, true, false),
        new Info("battery_sc_am241", "Americium-241 Self-Charging Battery", 2500L, 0L, 2500L, true, false),
        new Info("battery_creative", "Infinite Battery", 9007199254740991L, 9007199254740991L, 9007199254740991L, false, true),
        new Info("battery_potato", "Potato Battery", 1000L, 0L, 100L, false, false),
        new Info("battery_potatos", "PotatOS", 500000L, 0L, 100L, false, false)
    );


    private LegacyBatteryData() {}
}
