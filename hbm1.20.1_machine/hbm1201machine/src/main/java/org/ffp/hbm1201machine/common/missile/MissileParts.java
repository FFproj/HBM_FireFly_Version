package org.ffp.hbm1201machine.common.missile;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.item.ItemMissilePart;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.FuelType;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.PartSize;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.Rarity;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.WarheadType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Old {@code ModItems}' 61 custom-missile parts. Stats are copied verbatim from 1.0.27 so the
 * assembly maths can be ported one-to-one later; the items themselves are inert until the
 * missile entity/assembly batch lands.
 *
 * <p>Every item is built inside its {@link DeferredRegister} supplier: constructing an
 * {@code Item} eagerly in a static initializer throws "Registry is already frozen" once Forge
 * has frozen the item registry.</p>
 */
public final class MissileParts {

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, Hbm1201machine.MODID);
    public static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    public record Meta(Rarity rarity, String author, String title, String witty) {}

    private MissileParts() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    public static final RegistryObject<Item> MP_THRUSTER_10_KEROSENE = thruster("mp_thruster_10_kerosene", FuelType.KEROSENE, 1F, 1.5F, PartSize.SIZE_10, 10F, null);
    public static final RegistryObject<Item> MP_THRUSTER_10_SOLID = thruster("mp_thruster_10_solid", FuelType.SOLID, 1F, 1.5F, PartSize.SIZE_10, 15F, null);
    public static final RegistryObject<Item> MP_THRUSTER_10_XENON = thruster("mp_thruster_10_xenon", FuelType.XENON, 1F, 1.5F, PartSize.SIZE_10, 5F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_KEROSENE = thruster("mp_thruster_15_kerosene", FuelType.KEROSENE, 1F, 7.5F, PartSize.SIZE_15, 15F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_KEROSENE_DUAL = thruster("mp_thruster_15_kerosene_dual", FuelType.KEROSENE, 1F, 2.5F, PartSize.SIZE_15, 15F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_KEROSENE_TRIPLE = thruster("mp_thruster_15_kerosene_triple", FuelType.KEROSENE, 1F, 5F, PartSize.SIZE_15, 15F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_SOLID = thruster("mp_thruster_15_solid", FuelType.SOLID, 1F, 5F, PartSize.SIZE_15, 20F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_SOLID_HEXDECUPLE = thruster("mp_thruster_15_solid_hexdecuple", FuelType.SOLID, 1F, 5F, PartSize.SIZE_15, 25F, meta(Rarity.UNCOMMON, null, null, null));
    public static final RegistryObject<Item> MP_THRUSTER_15_HYDROGEN = thruster("mp_thruster_15_hydrogen", FuelType.HYDROGEN, 1F, 7.5F, PartSize.SIZE_15, 20F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_HYDROGEN_DUAL = thruster("mp_thruster_15_hydrogen_dual", FuelType.HYDROGEN, 1F, 2.5F, PartSize.SIZE_15, 15F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_BALEFIRE_SHORT = thruster("mp_thruster_15_balefire_short", FuelType.BALEFIRE, 1F, 5F, PartSize.SIZE_15, 25F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_BALEFIRE = thruster("mp_thruster_15_balefire", FuelType.BALEFIRE, 1F, 5F, PartSize.SIZE_15, 25F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_BALEFIRE_LARGE = thruster("mp_thruster_15_balefire_large", FuelType.BALEFIRE, 1F, 7.5F, PartSize.SIZE_15, 35F, null);
    public static final RegistryObject<Item> MP_THRUSTER_15_BALEFIRE_LARGE_RAD = thruster("mp_thruster_15_balefire_large_rad", FuelType.BALEFIRE, 1F, 7.5F, PartSize.SIZE_15, 35F, meta(Rarity.UNCOMMON, "The Master", null, null));
    public static final RegistryObject<Item> MP_THRUSTER_20_KEROSENE = thruster("mp_thruster_20_kerosene", FuelType.KEROSENE, 1F, 100F, PartSize.SIZE_20, 30F, null);
    public static final RegistryObject<Item> MP_THRUSTER_20_KEROSENE_DUAL = thruster("mp_thruster_20_kerosene_dual", FuelType.KEROSENE, 1F, 100F, PartSize.SIZE_20, 30F, null);
    public static final RegistryObject<Item> MP_THRUSTER_20_KEROSENE_TRIPLE = thruster("mp_thruster_20_kerosene_triple", FuelType.KEROSENE, 1F, 100F, PartSize.SIZE_20, 30F, null);
    public static final RegistryObject<Item> MP_THRUSTER_20_SOLID = thruster("mp_thruster_20_solid", FuelType.SOLID, 1F, 100F, PartSize.SIZE_20, 35F, meta(null, null, null, "It's basically just a big hole at the end of the fuel tank."));
    public static final RegistryObject<Item> MP_THRUSTER_20_SOLID_MULTI = thruster("mp_thruster_20_solid_multi", FuelType.SOLID, 1F, 100F, PartSize.SIZE_20, 35F, null);
    public static final RegistryObject<Item> MP_THRUSTER_20_SOLID_MULTIER = thruster("mp_thruster_20_solid_multier", FuelType.SOLID, 1F, 100F, PartSize.SIZE_20, 35F, meta(null, null, null, "Did I miscount? Hope not."));
    public static final RegistryObject<Item> MP_STABILITY_10_FLAT = fins("mp_stability_10_flat", 0.5F, PartSize.SIZE_10, 10F, null);
    public static final RegistryObject<Item> MP_STABILITY_10_CRUISE = fins("mp_stability_10_cruise", 0.25F, PartSize.SIZE_10, 5F, null);
    public static final RegistryObject<Item> MP_STABILITY_10_SPACE = fins("mp_stability_10_space", 0.35F, PartSize.SIZE_10, 5F, meta(Rarity.COMMON, null, null, "Standing there alone, the ship is waiting / All systems are go, are you sure?"));
    public static final RegistryObject<Item> MP_STABILITY_15_FLAT = fins("mp_stability_15_flat", 0.5F, PartSize.SIZE_15, 10F, null);
    public static final RegistryObject<Item> MP_STABILITY_15_THIN = fins("mp_stability_15_thin", 0.35F, PartSize.SIZE_15, 5F, null);
    public static final RegistryObject<Item> MP_STABILITY_15_SOYUZ = fins("mp_stability_15_soyuz", 0.25F, PartSize.SIZE_15, 15F, meta(Rarity.COMMON, null, null, "Союз!"));
    public static final RegistryObject<Item> MP_STABILITY_20_FLAT = fins("mp_stability_20_flat", 0.5F, PartSize.SIZE_20, null, null);
    public static final RegistryObject<Item> MP_FUSELAGE_10_KEROSENE = fuselage("mp_fuselage_10_kerosene", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, meta(null, "Hoboy", null, null));
    public static final RegistryObject<Item> MP_FUSELAGE_10_SOLID = fuselage("mp_fuselage_10_solid", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 25F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_10_XENON = fuselage("mp_fuselage_10_xenon", FuelType.XENON, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_10_LONG_KEROSENE = fuselage("mp_fuselage_10_long_kerosene", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, meta(null, "Hoboy", null, null));
    public static final RegistryObject<Item> MP_FUSELAGE_10_LONG_SOLID = fuselage("mp_fuselage_10_long_solid", FuelType.SOLID, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_10_15_KEROSENE = fuselage("mp_fuselage_10_15_kerosene", FuelType.KEROSENE, 10000F, PartSize.SIZE_10, PartSize.SIZE_15, 40F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_10_15_SOLID = fuselage("mp_fuselage_10_15_solid", FuelType.SOLID, 10000F, PartSize.SIZE_10, PartSize.SIZE_15, 40F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_10_15_HYDROGEN = fuselage("mp_fuselage_10_15_hydrogen", FuelType.HYDROGEN, 10000F, PartSize.SIZE_10, PartSize.SIZE_15, 40F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_10_15_BALEFIRE = fuselage("mp_fuselage_10_15_balefire", FuelType.BALEFIRE, 10000F, PartSize.SIZE_10, PartSize.SIZE_15, 40F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_15_KEROSENE = fuselage("mp_fuselage_15_kerosene", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, meta(null, "Hoboy", null, null));
    public static final RegistryObject<Item> MP_FUSELAGE_15_SOLID = fuselage("mp_fuselage_15_solid", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_15_HYDROGEN = fuselage("mp_fuselage_15_hydrogen", FuelType.HYDROGEN, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_15_BALEFIRE = fuselage("mp_fuselage_15_balefire", FuelType.BALEFIRE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 75F, null);
    public static final RegistryObject<Item> MP_FUSELAGE_15_20_KEROSENE = fuselage("mp_fuselage_15_20_kerosene", FuelType.KEROSENE, 20000, PartSize.SIZE_15, PartSize.SIZE_20, 70F, meta(null, "Hoboy", null, null));
    public static final RegistryObject<Item> MP_FUSELAGE_15_20_SOLID = fuselage("mp_fuselage_15_20_solid", FuelType.SOLID, 20000, PartSize.SIZE_15, PartSize.SIZE_20, 70F, null);
    public static final RegistryObject<Item> MP_WARHEAD_10_HE = warhead("mp_warhead_10_he", WarheadType.HE, 15F, 1.5F, PartSize.SIZE_10, 5F, null);
    public static final RegistryObject<Item> MP_WARHEAD_10_INCENDIARY = warhead("mp_warhead_10_incendiary", WarheadType.INC, 15F, 1.5F, PartSize.SIZE_10, 5F, null);
    public static final RegistryObject<Item> MP_WARHEAD_10_BUSTER = warhead("mp_warhead_10_buster", WarheadType.BUSTER, 5F, 1.5F, PartSize.SIZE_10, 5F, null);
    public static final RegistryObject<Item> MP_WARHEAD_10_NUCLEAR = warhead("mp_warhead_10_nuclear", WarheadType.NUCLEAR, 35F, 1.5F, PartSize.SIZE_10, 10F, meta(null, null, "Tater Tot", null));
    public static final RegistryObject<Item> MP_WARHEAD_10_NUCLEAR_LARGE = warhead("mp_warhead_10_nuclear_large", WarheadType.NUCLEAR, 75F, 2.5F, PartSize.SIZE_10, 15F, meta(null, null, "Chernobyl Boris", null));
    public static final RegistryObject<Item> MP_WARHEAD_10_TAINT = warhead("mp_warhead_10_taint", WarheadType.TAINT, 15F, 1.5F, PartSize.SIZE_10, 20F, meta(Rarity.UNCOMMON, null, null, "Eat my taint! Bureaucracy is dead and we killed it!"));
    public static final RegistryObject<Item> MP_WARHEAD_10_CLOUD = warhead("mp_warhead_10_cloud", WarheadType.CLOUD, 15F, 1.5F, PartSize.SIZE_10, 20F, meta(Rarity.RARE, null, null, null));
    public static final RegistryObject<Item> MP_WARHEAD_15_HE = warhead("mp_warhead_15_he", WarheadType.HE, 50F, 2.5F, PartSize.SIZE_15, 10F, null);
    public static final RegistryObject<Item> MP_WARHEAD_15_INCENDIARY = warhead("mp_warhead_15_incendiary", WarheadType.INC, 35F, 2.5F, PartSize.SIZE_15, 10F, null);
    public static final RegistryObject<Item> MP_WARHEAD_15_NUCLEAR = warhead("mp_warhead_15_nuclear", WarheadType.NUCLEAR, 125F, 5F, PartSize.SIZE_15, 15F, meta(null, null, "Auntie Bertha", null));
    public static final RegistryObject<Item> MP_WARHEAD_15_BOXCAR = warhead("mp_warhead_15_boxcar", WarheadType.TX, 250F, 7.5F, PartSize.SIZE_15, 35F, meta(Rarity.LEGENDARY, null, null, "?!?!"));
    public static final RegistryObject<Item> MP_WARHEAD_15_N2 = warhead("mp_warhead_15_n2", WarheadType.N2, 100F, 5F, PartSize.SIZE_15, 20F, meta(Rarity.RARE, null, null, "[screams geometrically]"));
    public static final RegistryObject<Item> MP_WARHEAD_15_BALEFIRE = warhead("mp_warhead_15_balefire", WarheadType.BALEFIRE, 100F, 7.5F, PartSize.SIZE_15, 15F, meta(Rarity.LEGENDARY, "VT-6/24", null, "Hightower, never forgetti."));
    public static final RegistryObject<Item> MP_WARHEAD_15_TURBINE = warhead("mp_warhead_15_turbine", WarheadType.TURBINE, 200F, 5F, PartSize.SIZE_15, 250F, meta(Rarity.SEWS_CLOTHES_AND_SUCKS_HORSE_COCK, null, null, null));
    public static final RegistryObject<Item> MP_CHIP_1 = chip("mp_chip_1", 0.1F, null);
    public static final RegistryObject<Item> MP_CHIP_2 = chip("mp_chip_2", 0.05F, null);
    public static final RegistryObject<Item> MP_CHIP_3 = chip("mp_chip_3", 0.01F, null);
    public static final RegistryObject<Item> MP_CHIP_4 = chip("mp_chip_4", 0.005F, null);
    public static final RegistryObject<Item> MP_CHIP_5 = chip("mp_chip_5", 0.0F, null);

    private static RegistryObject<Item> add(String name, Supplier<ItemMissilePart> factory) {
        RegistryObject<Item> entry = ITEMS.register(name, factory::get);
        ALL.add(entry);
        return entry;
    }

    private static Meta meta(Rarity rarity, String author, String title, String witty) {
        return new Meta(rarity, author, title, witty);
    }

    private static RegistryObject<Item> chip(String name, float inaccuracy, Meta meta) {
        return add(name, () ->
            apply(new ItemMissilePart(new Item.Properties()).chip(inaccuracy), meta));
    }

    private static RegistryObject<Item> warhead(String name, WarheadType type, float punch,
                                                float weight, PartSize size, Float health,
                                                Meta meta) {
        return add(name, () -> {
            ItemMissilePart item = new ItemMissilePart(new Item.Properties())
                .warhead(type, punch, weight, size);
            if (health != null) item.health(health);
            return apply(item, meta);
        });
    }

    private static RegistryObject<Item> fuselage(String name, FuelType fuel, float amount,
                                                 PartSize top, PartSize bottom, Float health,
                                                 Meta meta) {
        return add(name, () -> {
            ItemMissilePart item = new ItemMissilePart(new Item.Properties())
                .fuselage(fuel, amount, top, bottom);
            if (health != null) item.health(health);
            return apply(item, meta);
        });
    }

    private static RegistryObject<Item> fins(String name, float inaccuracy, PartSize size,
                                             Float health, Meta meta) {
        return add(name, () -> {
            ItemMissilePart item = new ItemMissilePart(new Item.Properties())
                .fins(inaccuracy, size);
            if (health != null) item.health(health);
            return apply(item, meta);
        });
    }

    private static RegistryObject<Item> thruster(String name, FuelType fuel, float consumption,
                                                 float lift, PartSize size, Float health,
                                                 Meta meta) {
        return add(name, () -> {
            ItemMissilePart item = new ItemMissilePart(new Item.Properties())
                .thruster(fuel, consumption, lift, size);
            if (health != null) item.health(health);
            return apply(item, meta);
        });
    }

    private static ItemMissilePart apply(ItemMissilePart item, Meta meta) {
        if (meta != null) {
            item.meta(meta.rarity(), meta.author(), meta.title(), meta.witty());
        }
        return item;
    }
}
