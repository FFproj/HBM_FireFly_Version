package org.ffp.hbm1201machine.common.missile;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.item.ItemMissile;
import org.ffp.hbm1201machine.common.item.ItemMissile.MissileFormFactor;
import org.ffp.hbm1201machine.common.item.ItemMissile.MissileFuel;
import org.ffp.hbm1201machine.common.item.ItemMissile.MissileTier;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code ModItems}' pre-assembled missiles and their warhead/assembly items (M1b).
 * Identities, tiers and fuels match 1.0.27; launching needs the entity batch (M3).
 */
public final class MissileItems {

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, Hbm1201machine.MODID);
    public static final List<RegistryObject<Item>> ALL = new ArrayList<>();
    /** Items the old creative tab showed (test/custom were hidden there). */
    public static final List<RegistryObject<Item>> VISIBLE = new ArrayList<>();

    private MissileItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    public static final RegistryObject<Item> WARHEAD_GENERIC_SMALL = simple("warhead_generic_small", 64, true);
    public static final RegistryObject<Item> WARHEAD_GENERIC_MEDIUM = simple("warhead_generic_medium", 64, true);
    public static final RegistryObject<Item> WARHEAD_GENERIC_LARGE = simple("warhead_generic_large", 64, true);
    public static final RegistryObject<Item> WARHEAD_INCENDIARY_SMALL = simple("warhead_incendiary_small", 64, true);
    public static final RegistryObject<Item> WARHEAD_INCENDIARY_MEDIUM = simple("warhead_incendiary_medium", 64, true);
    public static final RegistryObject<Item> WARHEAD_INCENDIARY_LARGE = simple("warhead_incendiary_large", 64, true);
    public static final RegistryObject<Item> WARHEAD_CLUSTER_SMALL = simple("warhead_cluster_small", 64, true);
    public static final RegistryObject<Item> WARHEAD_CLUSTER_MEDIUM = simple("warhead_cluster_medium", 64, true);
    public static final RegistryObject<Item> WARHEAD_CLUSTER_LARGE = simple("warhead_cluster_large", 64, true);
    public static final RegistryObject<Item> WARHEAD_BUSTER_SMALL = simple("warhead_buster_small", 64, true);
    public static final RegistryObject<Item> WARHEAD_BUSTER_MEDIUM = simple("warhead_buster_medium", 64, true);
    public static final RegistryObject<Item> WARHEAD_BUSTER_LARGE = simple("warhead_buster_large", 64, true);
    public static final RegistryObject<Item> WARHEAD_NUCLEAR = simple("warhead_nuclear", 64, true);
    public static final RegistryObject<Item> WARHEAD_MIRV = simple("warhead_mirv", 64, true);
    public static final RegistryObject<Item> WARHEAD_VOLCANO = simple("warhead_volcano", 64, true);
    public static final RegistryObject<Item> MISSILE_ASSEMBLY = simple("missile_assembly", 1, true);
    public static final RegistryObject<Item> MISSILE_LAMBDA = simple("missile_lambda", 1, true);
    public static final RegistryObject<Item> MISSILE_KIT = simple("missile_kit", 1, true);
    // M1c intermediates: old parts-tab items needed by the assembly recipes.
    public static final RegistryObject<Item> SEG_10 = simple("seg_10", 64, true);
    public static final RegistryObject<Item> SEG_15 = simple("seg_15", 64, true);
    public static final RegistryObject<Item> SEG_20 = simple("seg_20", 64, true);
    public static final RegistryObject<Item> NEUTRON_REFLECTOR =
        simple("neutron_reflector", 64, true);
    public static final RegistryObject<Item> BALL_TNT = simple("ball_tnt", 64, true);
    public static final RegistryObject<Item> BALL_TATB = simple("ball_tatb", 64, true);
    // M2b-2 solid fuel: old rocket_fuel (launch table) and its solid_fuel feedstock.
    public static final RegistryObject<Item> SOLID_FUEL = simple("solid_fuel", 64, true);
    public static final RegistryObject<Item> ROCKET_FUEL = simple("rocket_fuel", 64, true);
    // Presto logs and balefire variants (old FuelHandler burn table).
    public static final RegistryObject<Item> SOLID_FUEL_BF = simple("solid_fuel_bf", 64, true);
    public static final RegistryObject<Item> SOLID_FUEL_PRESTO = simple("solid_fuel_presto", 64, true);
    public static final RegistryObject<Item> SOLID_FUEL_PRESTO_TRIPLET =
        simple("solid_fuel_presto_triplet", 64, true);
    public static final RegistryObject<Item> SOLID_FUEL_PRESTO_BF =
        simple("solid_fuel_presto_bf", 64, true);
    public static final RegistryObject<Item> SOLID_FUEL_PRESTO_TRIPLET_BF =
        simple("solid_fuel_presto_triplet_bf", 64, true);
    // Generic missile construction components (old arc-welder intermediates).
    public static final RegistryObject<Item> FUEL_TANK_SMALL = simple("fuel_tank_small", 64, true);
    public static final RegistryObject<Item> FUEL_TANK_MEDIUM = simple("fuel_tank_medium", 64, true);
    public static final RegistryObject<Item> FUEL_TANK_LARGE = simple("fuel_tank_large", 64, true);
    public static final RegistryObject<Item> THRUSTER_SMALL = simple("thruster_small", 64, true);
    public static final RegistryObject<Item> THRUSTER_MEDIUM = simple("thruster_medium", 64, true);
    public static final RegistryObject<Item> THRUSTER_LARGE = simple("thruster_large", 64, true);
    public static final RegistryObject<Item> MISSILE_CUSTOM = custom("missile_custom");
    public static final RegistryObject<Item> MISSILE_GENERIC = missile("missile_generic", MissileFormFactor.V2, MissileTier.TIER1, null, true);
    public static final RegistryObject<Item> MISSILE_ANTI_BALLISTIC = missile("missile_anti_ballistic", MissileFormFactor.ABM, MissileTier.TIER1, null, true);
    public static final RegistryObject<Item> MISSILE_INCENDIARY = missile("missile_incendiary", MissileFormFactor.V2, MissileTier.TIER1, null, true);
    public static final RegistryObject<Item> MISSILE_CLUSTER = missile("missile_cluster", MissileFormFactor.V2, MissileTier.TIER1, null, true);
    public static final RegistryObject<Item> MISSILE_BUSTER = missile("missile_buster", MissileFormFactor.V2, MissileTier.TIER1, null, true);
    public static final RegistryObject<Item> MISSILE_DECOY = missile("missile_decoy", MissileFormFactor.V2, MissileTier.TIER1, null, true);
    public static final RegistryObject<Item> MISSILE_STRONG = missile("missile_strong", MissileFormFactor.STRONG, MissileTier.TIER2, null, true);
    public static final RegistryObject<Item> MISSILE_INCENDIARY_STRONG = missile("missile_incendiary_strong", MissileFormFactor.STRONG, MissileTier.TIER2, null, true);
    public static final RegistryObject<Item> MISSILE_CLUSTER_STRONG = missile("missile_cluster_strong", MissileFormFactor.STRONG, MissileTier.TIER2, null, true);
    public static final RegistryObject<Item> MISSILE_BUSTER_STRONG = missile("missile_buster_strong", MissileFormFactor.STRONG, MissileTier.TIER2, null, true);
    public static final RegistryObject<Item> MISSILE_EMP_STRONG = missile("missile_emp_strong", MissileFormFactor.STRONG, MissileTier.TIER2, null, true);
    public static final RegistryObject<Item> MISSILE_BURST = missile("missile_burst", MissileFormFactor.HUGE, MissileTier.TIER3, null, true);
    public static final RegistryObject<Item> MISSILE_INFERNO = missile("missile_inferno", MissileFormFactor.HUGE, MissileTier.TIER3, null, true);
    public static final RegistryObject<Item> MISSILE_RAIN = missile("missile_rain", MissileFormFactor.HUGE, MissileTier.TIER3, null, true);
    public static final RegistryObject<Item> MISSILE_DRILL = missile("missile_drill", MissileFormFactor.HUGE, MissileTier.TIER3, null, true);
    public static final RegistryObject<Item> MISSILE_NUCLEAR = missile("missile_nuclear", MissileFormFactor.ATLAS, MissileTier.TIER4, null, true);
    public static final RegistryObject<Item> MISSILE_NUCLEAR_CLUSTER = missile("missile_nuclear_cluster", MissileFormFactor.ATLAS, MissileTier.TIER4, null, true);
    public static final RegistryObject<Item> MISSILE_VOLCANO = missile("missile_volcano", MissileFormFactor.ATLAS, MissileTier.TIER4, null, true);
    public static final RegistryObject<Item> MISSILE_DOOMSDAY = missile("missile_doomsday", MissileFormFactor.ATLAS, MissileTier.TIER4, null, true);
    public static final RegistryObject<Item> MISSILE_DOOMSDAY_RUSTED = missile("missile_doomsday_rusted", MissileFormFactor.ATLAS, MissileTier.TIER4, null, false);
    public static final RegistryObject<Item> MISSILE_TAINT = missile("missile_taint", MissileFormFactor.MICRO, MissileTier.TIER0, null, true);
    public static final RegistryObject<Item> MISSILE_MICRO = missile("missile_micro", MissileFormFactor.MICRO, MissileTier.TIER0, null, true);
    public static final RegistryObject<Item> MISSILE_BHOLE = missile("missile_bhole", MissileFormFactor.MICRO, MissileTier.TIER0, null, true);
    public static final RegistryObject<Item> MISSILE_SCHRABIDIUM = missile("missile_schrabidium", MissileFormFactor.MICRO, MissileTier.TIER0, null, true);
    public static final RegistryObject<Item> MISSILE_EMP = missile("missile_emp", MissileFormFactor.MICRO, MissileTier.TIER0, null, true);
    public static final RegistryObject<Item> MISSILE_SHUTTLE = missile("missile_shuttle", MissileFormFactor.OTHER, MissileTier.TIER3, MissileFuel.KEROSENE_PEROXIDE, true);
    public static final RegistryObject<Item> MISSILE_STEALTH = missile("missile_stealth", MissileFormFactor.STRONG, MissileTier.TIER1, null, true);
    public static final RegistryObject<Item> MISSILE_TEST = missile("missile_test", MissileFormFactor.MICRO, MissileTier.TIER0, null, true);

    private static RegistryObject<Item> custom(String name) {
        RegistryObject<Item> entry = ITEMS.register(name,
            () -> new org.ffp.hbm1201machine.common.item.ItemCustomMissile(
                new Item.Properties().stacksTo(1)));
        ALL.add(entry);
        return entry;
    }

    private static RegistryObject<Item> simple(String name, int stack, boolean visible) {
        RegistryObject<Item> entry = ITEMS.register(name,
            () -> new Item(new Item.Properties().stacksTo(stack)));
        ALL.add(entry);
        if (visible) VISIBLE.add(entry);
        return entry;
    }

    private static RegistryObject<Item> missile(String name, MissileFormFactor form,
                                                MissileTier tier, MissileFuel fuel,
                                                boolean launchable) {
        RegistryObject<Item> entry = ITEMS.register(name, () -> {
            ItemMissile item = new ItemMissile(new Item.Properties().stacksTo(1), form, tier, fuel);
            if (!launchable) item.notLaunchable();
            return item;
        });
        ALL.add(entry);
        if (!name.equals("missile_test")) VISIBLE.add(entry);
        return entry;
    }
}
