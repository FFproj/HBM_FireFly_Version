package org.ffp.hbm1201nuclear.common.init;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;
import net.minecraft.world.item.Items;
import org.ffp.hbm1201nuclear.common.item.DeadExplosiveItem;
import org.ffp.hbm1201nuclear.common.item.DeadmanDetonatorItem;
import org.ffp.hbm1201nuclear.common.item.DefuserItem;
import org.ffp.hbm1201nuclear.common.item.DemonCoreItem;
import org.ffp.hbm1201nuclear.common.item.DetonatorItem;
import org.ffp.hbm1201nuclear.common.item.IgniterItem;
import org.ffp.hbm1201nuclear.common.item.KitItem;
import org.ffp.hbm1201nuclear.common.item.LaserDetonatorItem;
import org.ffp.hbm1201nuclear.common.item.MultiDetonatorItem;
import com.fireflytech.core.api.hazard.ProtectionClass;
import org.ffp.hbm1201nuclear.common.item.BismuthArmorItem;
import org.ffp.hbm1201nuclear.common.item.DosimeterItem;
import org.ffp.hbm1201nuclear.common.item.FueledArmorItem;
import org.ffp.hbm1201nuclear.common.item.GasMaskFilterItem;
import org.ffp.hbm1201nuclear.common.item.GasMaskItem;
import org.ffp.hbm1201nuclear.common.item.GeigerCounterItem;
import org.ffp.hbm1201nuclear.common.item.HazmatArmorMaterial;
import org.ffp.hbm1201nuclear.common.item.IodinePillItem;
import org.ffp.hbm1201nuclear.common.item.JetpackItem;
import org.ffp.hbm1201nuclear.common.item.LegacyArmorItem;
import org.ffp.hbm1201nuclear.common.item.PollutionDetectorItem;
import org.ffp.hbm1201nuclear.common.item.PoweredArmorItem;
import org.ffp.hbm1201nuclear.common.item.RadAwayItem;
import org.ffp.hbm1201nuclear.common.item.RadXItem;
import org.ffp.hbm1201nuclear.common.item.SetBonusArmorItem;
import org.ffp.hbm1201nuclear.common.item.ZirnoxRodItem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Item registry for the nuclear module. */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, Hbm1201nuclear.MODID);

    private static Item.Properties basic() {
        return new Item.Properties();
    }

    private static Item.Properties single() {
        return new Item.Properties().stacksTo(1);
    }

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder()
            .nutrition(nutrition).saturationMod(saturation).build());
    }

    // --- kit helpers (contents resolve lazily, so cross-module items are safe) ---
    private static Supplier<ItemStack> stack(RegistryObject<? extends Item> item) {
        return () -> new ItemStack(item.get());
    }

    private static Supplier<ItemStack> stack(RegistryObject<? extends Item> item, int count) {
        return () -> new ItemStack(item.get(), count);
    }

    private static Supplier<ItemStack> stack(Item item, int count) {
        return () -> new ItemStack(item, count);
    }

    private static Supplier<ItemStack> resourceStack(String id, int count) {
        return () -> new ItemStack(
            org.ffp.hbm1201resource.common.init.ModItems.LEGACY_M2_ITEMS.get(id).get(), count);
    }

    private static List<Supplier<Item>> hazmat(RegistryObject<Item> helmet,
                                               RegistryObject<Item> chest,
                                               RegistryObject<Item> legs,
                                               RegistryObject<Item> boots) {
        return List.of(() -> helmet.get(), () -> chest.get(), () -> legs.get(), () -> boots.get());
    }

    public static final RegistryObject<Item> GEIGER_COUNTER = ITEMS.register("geiger_counter", GeigerCounterItem::new);

    // --- ZIRNOX rods (old ItemZirnoxRod.EnumZirnoxType: maxLife, heat, breeding, depleted) ---
    public static final RegistryObject<Item> ROD_ZIRNOX_EMPTY = ITEMS.register("rod_zirnox_empty", () -> new Item(basic()));
    public static final RegistryObject<Item> ROD_ZIRNOX_NATURAL_URANIUM_FUEL =
        rod("rod_zirnox_natural_uranium_fuel", 250_000, 30, false, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_URANIUM_FUEL =
        rod("rod_zirnox_uranium_fuel", 200_000, 50, false, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_TH232 =
        rod("rod_zirnox_th232", 20_000, 0, true, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_THORIUM_FUEL =
        rod("rod_zirnox_thorium_fuel", 200_000, 40, false, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_MOX_FUEL =
        rod("rod_zirnox_mox_fuel", 165_000, 75, false, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_PLUTONIUM_FUEL =
        rod("rod_zirnox_plutonium_fuel", 175_000, 65, false, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_U233_FUEL =
        rod("rod_zirnox_u233_fuel", 150_000, 100, false, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_U235_FUEL =
        rod("rod_zirnox_u235_fuel", 165_000, 85, false, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_LES_FUEL =
        rod("rod_zirnox_les_fuel", 150_000, 150, false, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_LITHIUM =
        rod("rod_zirnox_lithium", 20_000, 0, true, false);
    public static final RegistryObject<Item> ROD_ZIRNOX_ZFB_MOX =
        rod("rod_zirnox_zfb_mox", 50_000, 35, false, false);

    public static final RegistryObject<Item> ROD_ZIRNOX_NATURAL_URANIUM_FUEL_DEPLETED =
        rod("rod_zirnox_natural_uranium_fuel_depleted", 0, 0, false, true);
    public static final RegistryObject<Item> ROD_ZIRNOX_URANIUM_FUEL_DEPLETED =
        rod("rod_zirnox_uranium_fuel_depleted", 0, 0, false, true);
    public static final RegistryObject<Item> ROD_ZIRNOX_THORIUM_FUEL_DEPLETED =
        rod("rod_zirnox_thorium_fuel_depleted", 0, 0, false, true);
    public static final RegistryObject<Item> ROD_ZIRNOX_MOX_FUEL_DEPLETED =
        rod("rod_zirnox_mox_fuel_depleted", 0, 0, false, true);
    public static final RegistryObject<Item> ROD_ZIRNOX_PLUTONIUM_FUEL_DEPLETED =
        rod("rod_zirnox_plutonium_fuel_depleted", 0, 0, false, true);
    public static final RegistryObject<Item> ROD_ZIRNOX_U233_FUEL_DEPLETED =
        rod("rod_zirnox_u233_fuel_depleted", 0, 0, false, true);
    public static final RegistryObject<Item> ROD_ZIRNOX_U235_FUEL_DEPLETED =
        rod("rod_zirnox_u235_fuel_depleted", 0, 0, false, true);
    public static final RegistryObject<Item> ROD_ZIRNOX_LES_FUEL_DEPLETED =
        rod("rod_zirnox_les_fuel_depleted", 0, 0, false, true);
    public static final RegistryObject<Item> ROD_ZIRNOX_ZFB_MOX_DEPLETED =
        rod("rod_zirnox_zfb_mox_depleted", 0, 0, false, true);
    /** Breeding product of the lithium rod. */
    public static final RegistryObject<Item> ROD_ZIRNOX_TRITIUM =
        rod("rod_zirnox_tritium", 0, 0, false, true);

    // --- ZIRNOX meltdown debris (old debris_* items) ---
    public static final RegistryObject<Item> DEBRIS_METAL = ITEMS.register("debris_metal", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_ELEMENT = ITEMS.register("debris_element", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_SHRAPNEL = ITEMS.register("debris_shrapnel", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_GRAPHITE = ITEMS.register("debris_graphite", () -> new Item(basic()));
    /** Old RBMK fuel scrap (only dropped by RBMK fuel debris). */
    public static final RegistryObject<Item> DEBRIS_FUEL = ITEMS.register("debris_fuel", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_CONCRETE = ITEMS.register("debris_concrete", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_EXCHANGER = ITEMS.register("debris_exchanger", () -> new Item(basic()));

    // Hidden items used only by ZirnoxDebrisRenderer for the six debris OBJ models.
    public static final RegistryObject<Item> DEBRIS_METAL_MODEL = ITEMS.register("debris_metal_model", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_ELEMENT_MODEL = ITEMS.register("debris_element_model", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_SHRAPNEL_MODEL = ITEMS.register("debris_shrapnel_model", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_GRAPHITE_MODEL = ITEMS.register("debris_graphite_model", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_CONCRETE_MODEL = ITEMS.register("debris_concrete_model", () -> new Item(basic()));
    public static final RegistryObject<Item> DEBRIS_EXCHANGER_MODEL = ITEMS.register("debris_exchanger_model", () -> new Item(basic()));

    // --- Little Boy components (old boy_shielding/target/bullet/propellant/igniter, stack 1) ---
    public static final RegistryObject<Item> BOY_SHIELDING =
        ITEMS.register("boy_shielding", () -> new Item(single()));
    public static final RegistryObject<Item> BOY_TARGET =
        ITEMS.register("boy_target", () -> new Item(single()));
    public static final RegistryObject<Item> BOY_BULLET =
        ITEMS.register("boy_bullet", () -> new Item(single()));
    public static final RegistryObject<Item> BOY_PROPELLANT =
        ITEMS.register("boy_propellant", () -> new Item(single()));
    public static final RegistryObject<Item> BOY_IGNITER =
        ITEMS.register("boy_igniter", () -> new Item(single()));

    // --- Tsar Bomba components (old explosive_lenses/man_core/tsar_core, stack 1) ---
    public static final RegistryObject<Item> EXPLOSIVE_LENSES =
        ITEMS.register("explosive_lenses", () -> new Item(single()));
    public static final RegistryObject<Item> MAN_CORE =
        ITEMS.register("man_core", () -> new Item(single()));
    public static final RegistryObject<Item> TSAR_CORE =
        ITEMS.register("tsar_core", () -> new Item(single()));
    /** Old {@code ItemN2}: one of the twelve charges of the N² Mine. */
    public static final RegistryObject<Item> N2_CHARGE =
        ITEMS.register("n2_charge", () -> new Item(single()));

    // --- Gadget / Fat Man components (old early_explosive_lenses, gadget_wireing, gadget_core,
    //     man_igniter; stack 1). The old decorative gadget_explosive/gadget_explosive8/
    //     man_explosive/man_explosive8 stay inert placeholders: neither bomb consumes them.
    public static final RegistryObject<Item> EARLY_EXPLOSIVE_LENSES =
        ITEMS.register("early_explosive_lenses", () -> new Item(single()));
    public static final RegistryObject<Item> GADGET_WIREING =
        ITEMS.register("gadget_wireing", () -> new Item(single()));
    public static final RegistryObject<Item> GADGET_CORE =
        ITEMS.register("gadget_core", () -> new Item(single()));
    public static final RegistryObject<Item> MAN_IGNITER =
        ITEMS.register("man_igniter", () -> new Item(single()));

    // --- Ivy Mike deuterium stage (old mike_core/mike_deut/mike_cooling_unit, stack 1) ---
    public static final RegistryObject<Item> MIKE_CORE =
        ITEMS.register("mike_core", () -> new Item(single()));
    public static final RegistryObject<Item> MIKE_DEUT =
        ITEMS.register("mike_deut", () -> new Item(single()));
    public static final RegistryObject<Item> MIKE_COOLING_UNIT =
        ITEMS.register("mike_cooling_unit", () -> new Item(single()));

    // --- F.L.E.I.J.A. components (old fleija_igniter/fleija_propellant/fleija_core, stack 1) ---
    public static final RegistryObject<Item> FLEIJA_IGNITER =
        ITEMS.register("fleija_igniter", () -> new Item(single()));
    public static final RegistryObject<Item> FLEIJA_PROPELLANT =
        ITEMS.register("fleija_propellant", () -> new Item(single()));
    public static final RegistryObject<Item> FLEIJA_CORE =
        ITEMS.register("fleija_core", () -> new Item(single()));

    // --- Blue Rinse components (old solinium_igniter/solinium_propellant/solinium_core) ---
    public static final RegistryObject<Item> SOLINIUM_IGNITER =
        ITEMS.register("solinium_igniter", () -> new Item(single()));
    public static final RegistryObject<Item> SOLINIUM_PROPELLANT =
        ITEMS.register("solinium_propellant", () -> new Item(single()));
    public static final RegistryObject<Item> SOLINIUM_CORE =
        ITEMS.register("solinium_core", () -> new Item(single()));

    /** Old {@code egg_balefire}: the Balefire bomb's core; the battery is a legacy item. */
    public static final RegistryObject<Item> EGG_BALEFIRE =
        ITEMS.register("egg_balefire", () -> new Item(single()));
    public static final RegistryObject<Item> EGG_BALEFIRE_SHARD =
        ITEMS.register("egg_balefire_shard",
            () -> new Item(new Item.Properties().stacksTo(16)));
    /** Old {@code demon_core_open}: closes itself once it rests on the ground. */
    public static final RegistryObject<Item> DEMON_CORE_OPEN =
        ITEMS.register("demon_core_open", DemonCoreItem::new);
    public static final RegistryObject<Item> DEMON_CORE_CLOSED =
        ITEMS.register("demon_core_closed", () -> new Item(single()));

    /** Old {@code ItemDetonator}: link with shift-right-click, detonate with right-click. */
    public static final RegistryObject<Item> DETONATOR =
        ITEMS.register("detonator", DetonatorItem::new);
    /** Old {@code ItemMultiDetonator}: link many positions, fire them together. */
    public static final RegistryObject<Item> DETONATOR_MULTI =
        ITEMS.register("detonator_multi", MultiDetonatorItem::new);
    /** Old {@code ItemLaserDetonator}: aim and click, 500-block ray. */
    public static final RegistryObject<Item> DETONATOR_LASER =
        ITEMS.register("detonator_laser", LaserDetonatorItem::new);
    /** Old {@code detonator_deadman}: fires when dropped or when its carrier dies. */
    public static final RegistryObject<Item> DETONATOR_DEADMAN =
        ITEMS.register("detonator_deadman", DeadmanDetonatorItem::new);
    /** Old {@code detonator_de}: a dead man's explosive, detonates when dropped. */
    public static final RegistryObject<Item> DETONATOR_DE =
        ITEMS.register("detonator_de", DeadExplosiveItem::new);
    /** Old {@code igniter}: the prototype warhead's firing handle. */
    public static final RegistryObject<Item> IGNITER =
        ITEMS.register("igniter", IgniterItem::new);

    // --- breeding rods (old rod/rod_dual/rod_quad shells and their filled variants) ---
    /**
     * Old {@code rod_empty}: 16 per craft from steel plates and lead plates. The RBMK fuel rod
     * chain consumes four of these to build one {@link #ROD_QUAD_EMPTY}.
     */
    public static final RegistryObject<Item> ROD_EMPTY =
        ITEMS.register("rod_empty", () -> new Item(basic()));
    /** Old {@code rod_dual_empty}: two {@link #ROD_EMPTY}. */
    public static final RegistryObject<Item> ROD_DUAL_EMPTY =
        ITEMS.register("rod_dual_empty", () -> new Item(basic()));
    /** Old {@code rod_quad_empty}: four {@link #ROD_EMPTY} (or two dual shells). */
    public static final RegistryObject<Item> ROD_QUAD_EMPTY =
        ITEMS.register("rod_quad_empty", () -> new Item(basic()));

    public static final RegistryObject<Item> ROD_QUAD_URANIUM =
        ITEMS.register("rod_quad_uranium", () -> new Item(basic()));
    public static final RegistryObject<Item> ROD_QUAD_LEAD =
        ITEMS.register("rod_quad_lead", () -> new Item(basic()));
    public static final RegistryObject<Item> ROD_QUAD_NP237 =
        ITEMS.register("rod_quad_np237", () -> new Item(basic()));

    // --- block items (same registry id as the block, different registry) ---
    public static final RegistryObject<BlockItem> NUCLEAR_BOMB = ITEMS.register("nuclear_bomb",
        () -> new BlockItem(ModBlocks.NUCLEAR_BOMB.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_BOY = ITEMS.register("nuke_boy",
        () -> new BlockItem(ModBlocks.NUKE_BOY.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_GADGET = ITEMS.register("nuke_gadget",
        () -> new BlockItem(ModBlocks.NUKE_GADGET.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_MAN = ITEMS.register("nuke_man",
        () -> new BlockItem(ModBlocks.NUKE_MAN.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_MIKE = ITEMS.register("nuke_mike",
        () -> new BlockItem(ModBlocks.NUKE_MIKE.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_FLEIJA = ITEMS.register("nuke_fleija",
        () -> new BlockItem(ModBlocks.NUKE_FLEIJA.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_SOLINIUM =
        ITEMS.register("nuke_solinium",
            () -> new BlockItem(ModBlocks.NUKE_SOLINIUM.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_TSAR = ITEMS.register("nuke_tsar",
        () -> new BlockItem(ModBlocks.NUKE_TSAR.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_N2 = ITEMS.register("nuke_n2",
        () -> new BlockItem(ModBlocks.NUKE_N2.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_FSTBMB = ITEMS.register("nuke_fstbmb",
        () -> new BlockItem(ModBlocks.NUKE_FSTBMB.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_CUSTOM = ITEMS.register("nuke_custom",
        () -> new BlockItem(ModBlocks.NUKE_CUSTOM.get(), basic()));
    public static final RegistryObject<BlockItem> BOMB_MULTI = ITEMS.register("bomb_multi",
        () -> new BlockItem(ModBlocks.BOMB_MULTI.get(), basic()));
    public static final RegistryObject<BlockItem> NUKE_PROTOTYPE = ITEMS.register("nuke_prototype",
        () -> new BlockItem(ModBlocks.NUKE_PROTOTYPE.get(), basic()));
    public static final RegistryObject<BlockItem> CRASHED_BALEFIRE =
        ITEMS.register("crashed_balefire",
            () -> new BlockItem(ModBlocks.CRASHED_BALEFIRE.get(), basic()));
    public static final RegistryObject<BlockItem> CRASHED_BOMB_CONVENTIONAL =
        ITEMS.register("crashed_bomb_conventional",
            () -> new BlockItem(ModBlocks.CRASHED_BOMB_CONVENTIONAL.get(), basic()));
    public static final RegistryObject<BlockItem> CRASHED_BOMB_NUKE =
        ITEMS.register("crashed_bomb_nuke",
            () -> new BlockItem(ModBlocks.CRASHED_BOMB_NUKE.get(), basic()));
    public static final RegistryObject<BlockItem> CRASHED_BOMB_SALTED =
        ITEMS.register("crashed_bomb_salted",
            () -> new BlockItem(ModBlocks.CRASHED_BOMB_SALTED.get(), basic()));

    // --- landmines / det cord / charge (P3) ------------------------------------
    public static final RegistryObject<BlockItem> MINE_AP = ITEMS.register("mine_ap",
        () -> new BlockItem(ModBlocks.MINE_AP.get(), basic()));
    public static final RegistryObject<BlockItem> MINE_HE = ITEMS.register("mine_he",
        () -> new BlockItem(ModBlocks.MINE_HE.get(), basic()));
    public static final RegistryObject<BlockItem> MINE_SHRAP = ITEMS.register("mine_shrap",
        () -> new BlockItem(ModBlocks.MINE_SHRAP.get(), basic()));
    public static final RegistryObject<BlockItem> MINE_FAT = ITEMS.register("mine_fat",
        () -> new BlockItem(ModBlocks.MINE_FAT.get(), basic()));
    public static final RegistryObject<BlockItem> MINE_NAVAL = ITEMS.register("mine_naval",
        () -> new BlockItem(ModBlocks.MINE_NAVAL.get(), basic()));
    /** Old {@code decon}: player decontaminator. */
    public static final RegistryObject<BlockItem> DECON = ITEMS.register("decon",
        () -> new BlockItem(ModBlocks.DECON.get(), basic()));
    /** Old {@code vending_machine}: token-operated dispenser. */
    public static final RegistryObject<BlockItem> VENDING_MACHINE = ITEMS.register("vending_machine",
        () -> new BlockItem(ModBlocks.VENDING_MACHINE.get(), basic()));
    /** Old {@code floodlight}: powered beam light. */
    public static final RegistryObject<BlockItem> FLOODLIGHT = ITEMS.register("floodlight",
        () -> new BlockItem(ModBlocks.FLOODLIGHT.get(), basic()));
    /** Old {@code piston_inserter}: redstone-pulsed inserter. */
    public static final RegistryObject<BlockItem> PISTON_INSERTER = ITEMS.register("piston_inserter",
        () -> new BlockItem(ModBlocks.PISTON_INSERTER.get(), basic()));
    /** Old {@code refueler}: jetpack filling pedestal. */
    public static final RegistryObject<BlockItem> REFUELER = ITEMS.register("refueler",
        () -> new BlockItem(ModBlocks.REFUELER.get(), basic()));
    /** Old {@code cargo_elevator}: toggleable lift platform. */
    public static final RegistryObject<BlockItem> CARGO_ELEVATOR = ITEMS.register("cargo_elevator",
        () -> new BlockItem(ModBlocks.CARGO_ELEVATOR.get(), basic()));

    /** Old {@code anvil_*}: block items for the 12 anvils. */
    public static final Map<String, RegistryObject<BlockItem>> ANVILS = registerAnvils();

    private static Map<String, RegistryObject<BlockItem>> registerAnvils() {
        Map<String, RegistryObject<BlockItem>> map = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, RegistryObject<Block>> entry : ModBlocks.ANVILS.entrySet()) {
            String id = "anvil_" + entry.getKey();
            map.put(entry.getKey(), ITEMS.register(id,
                () -> new BlockItem(entry.getValue().get(), basic())));
        }
        return map;
    }
    public static final RegistryObject<BlockItem> DET_CORD = ITEMS.register("det_cord",
        () -> new BlockItem(ModBlocks.DET_CORD.get(), basic()));
    public static final RegistryObject<BlockItem> DET_CHARGE = ITEMS.register("det_charge",
        () -> new BlockItem(ModBlocks.DET_CHARGE.get(), basic()));
    /** Old {@code det_nuke}: missile warhead charge. */
    public static final RegistryObject<BlockItem> DET_NUKE = ITEMS.register("det_nuke",
        () -> new BlockItem(ModBlocks.DET_NUKE.get(), basic()));
    public static final RegistryObject<BlockItem> DET_MINER = ITEMS.register("det_miner",
        () -> new BlockItem(ModBlocks.DET_MINER.get(), basic()));

    // --- P5 special warheads / barrels ----------------------------------------
    public static final RegistryObject<BlockItem> THERM_EXO = ITEMS.register("therm_exo",
        () -> new BlockItem(ModBlocks.THERM_EXO.get(), basic()));
    public static final RegistryObject<BlockItem> THERM_ENDO = ITEMS.register("therm_endo",
        () -> new BlockItem(ModBlocks.THERM_ENDO.get(), basic()));
    public static final RegistryObject<BlockItem> FLAME_WAR = ITEMS.register("flame_war",
        () -> new BlockItem(ModBlocks.FLAME_WAR.get(), basic()));
    public static final RegistryObject<BlockItem> FIREWORKS = ITEMS.register("fireworks",
        () -> new BlockItem(ModBlocks.FIREWORKS.get(), basic()));
    public static final RegistryObject<BlockItem> BARREL_RED = ITEMS.register("red_barrel",
        () -> new BlockItem(ModBlocks.BARREL_RED.get(), basic()));
    public static final RegistryObject<BlockItem> BARREL_PINK = ITEMS.register("pink_barrel",
        () -> new BlockItem(ModBlocks.BARREL_PINK.get(), basic()));
    public static final RegistryObject<BlockItem> BARREL_YELLOW = ITEMS.register("yellow_barrel",
        () -> new BlockItem(ModBlocks.BARREL_YELLOW.get(), basic()));
    public static final RegistryObject<BlockItem> BARREL_VITRIFIED =
        ITEMS.register("vitrified_barrel",
            () -> new BlockItem(ModBlocks.BARREL_VITRIFIED.get(), basic()));
    public static final RegistryObject<BlockItem> BARREL_LOX = ITEMS.register("lox_barrel",
        () -> new BlockItem(ModBlocks.BARREL_LOX.get(), basic()));
    public static final RegistryObject<BlockItem> BARREL_TAINT = ITEMS.register("taint_barrel",
        () -> new BlockItem(ModBlocks.BARREL_TAINT.get(), basic()));
    public static final RegistryObject<BlockItem> TAINT = ITEMS.register("taint",
        () -> new BlockItem(ModBlocks.TAINT.get(), basic()));
    public static final RegistryObject<BlockItem> TOXIC_BLOCK = ITEMS.register("toxic_block",
        () -> new BlockItem(ModBlocks.TOXIC_BLOCK.get(), basic()));
    public static final RegistryObject<BlockItem> GAS_RADON_DENSE =
        ITEMS.register("gas_radon_dense",
            () -> new BlockItem(ModBlocks.GAS_RADON_DENSE.get(), basic()));
    public static final RegistryObject<BlockItem> RESIDUE = ITEMS.register("residue",
        () -> new BlockItem(ModBlocks.RESIDUE.get(), basic()));
    public static final RegistryObject<BlockItem> VOLCANO_CORE = ITEMS.register("volcano_core",
        () -> new BlockItem(ModBlocks.VOLCANO_CORE.get(), basic()));
    public static final RegistryObject<BlockItem> VOLCANO_CORE_EXTINGUISHING =
        ITEMS.register("volcano_core_extinguishing",
            () -> new BlockItem(ModBlocks.VOLCANO_CORE_EXTINGUISHING.get(), basic()));
    public static final RegistryObject<BlockItem> VOLCANO_CORE_GROWING =
        ITEMS.register("volcano_core_growing",
            () -> new BlockItem(ModBlocks.VOLCANO_CORE_GROWING.get(), basic()));
    public static final RegistryObject<BlockItem> VOLCANO_CORE_GROWING_EXTINGUISHING =
        ITEMS.register("volcano_core_growing_extinguishing",
            () -> new BlockItem(ModBlocks.VOLCANO_CORE_GROWING_EXTINGUISHING.get(), basic()));
    public static final RegistryObject<BlockItem> VOLCANO_CORE_SMOLDERING =
        ITEMS.register("volcano_core_smoldering",
            () -> new BlockItem(ModBlocks.VOLCANO_CORE_SMOLDERING.get(), basic()));

    /** Old {@code defuser}: right-click a landmine to disarm it. */
    public static final RegistryObject<Item> DEFUSER =
        ITEMS.register("defuser", DefuserItem::new);
    /** Old {@code defuser_desh}: the desh version, same behaviour. */
    public static final RegistryObject<Item> DEFUSER_DESH =
        ITEMS.register("defuser_desh", DefuserItem::new);

    // --- custom nuke rods (old ItemCustomLore, stack size 1) -------------------
    public static final RegistryObject<Item> CUSTOM_TNT =
        ITEMS.register("custom_tnt", () -> new Item(single()));
    public static final RegistryObject<Item> CUSTOM_NUKE =
        ITEMS.register("custom_nuke", () -> new Item(single()));
    public static final RegistryObject<Item> CUSTOM_HYDRO =
        ITEMS.register("custom_hydro", () -> new Item(single()));
    public static final RegistryObject<Item> CUSTOM_AMAT =
        ITEMS.register("custom_amat", () -> new Item(single()));
    public static final RegistryObject<Item> CUSTOM_DIRTY =
        ITEMS.register("custom_dirty", () -> new Item(single()));
    public static final RegistryObject<Item> CUSTOM_SCHRAB =
        ITEMS.register("custom_schrab", () -> new Item(single()));
    public static final RegistryObject<Item> CUSTOM_SOL =
        ITEMS.register("custom_sol", () -> new Item(single()));
    public static final RegistryObject<Item> CUSTOM_EUPH =
        ITEMS.register("custom_euph", () -> new Item(single()));
    public static final RegistryObject<Item> CUSTOM_FALL =
        ITEMS.register("custom_fall", () -> new Item(single()));
    public static final RegistryObject<BlockItem> SELLAFIELD_SLAKED = blockItem(
        "sellafield_slaked", ModBlocks.SELLAFIELD_SLAKED);
    public static final RegistryObject<BlockItem> SELLAFIELD_0 = blockItem(
        "sellafield_0", ModBlocks.SELLAFIELD_0);
    public static final RegistryObject<BlockItem> SELLAFIELD_1 = blockItem(
        "sellafield_1", ModBlocks.SELLAFIELD_1);
    public static final RegistryObject<BlockItem> SELLAFIELD_2 = blockItem(
        "sellafield_2", ModBlocks.SELLAFIELD_2);
    public static final RegistryObject<BlockItem> SELLAFIELD_3 = blockItem(
        "sellafield_3", ModBlocks.SELLAFIELD_3);
    public static final RegistryObject<BlockItem> SELLAFIELD_4 = blockItem(
        "sellafield_4", ModBlocks.SELLAFIELD_4);
    public static final RegistryObject<BlockItem> SELLAFIELD_CORE = blockItem(
        "sellafield_core", ModBlocks.SELLAFIELD_CORE);
    public static final RegistryObject<BlockItem> SCHRABIDIUM_CLUSTER = blockItem(
        "block_schrabidium_cluster", ModBlocks.SCHRABIDIUM_CLUSTER);
    public static final RegistryObject<BlockItem> EUPHEMIUM_CLUSTER = blockItem(
        "block_euphemium_cluster", ModBlocks.EUPHEMIUM_CLUSTER);
    public static final RegistryObject<BlockItem> WASTE_EARTH =
        blockItem("waste_earth", ModBlocks.WASTE_EARTH);
    public static final RegistryObject<BlockItem> WASTE_MYCELIUM =
        blockItem("waste_mycelium", ModBlocks.WASTE_MYCELIUM);
    public static final RegistryObject<BlockItem> WASTE_LEAVES =
        blockItem("waste_leaves", ModBlocks.WASTE_LEAVES);
    public static final RegistryObject<BlockItem> WASTE_TRINITITE =
        blockItem("waste_trinitite", ModBlocks.WASTE_TRINITITE);
    public static final RegistryObject<BlockItem> WASTE_TRINITITE_RED =
        blockItem("waste_trinitite_red", ModBlocks.WASTE_TRINITITE_RED);
    public static final RegistryObject<BlockItem> WASTE_LOG =
        blockItem("waste_log", ModBlocks.WASTE_LOG);
    public static final RegistryObject<BlockItem> WASTE_PLANKS =
        blockItem("waste_planks", ModBlocks.WASTE_PLANKS);
    // Nuclear winter / impact wasteland (old burning_earth / frozen_* / impact_dirt / leaves_layer).
    public static final RegistryObject<BlockItem> BURNING_EARTH =
        blockItem("burning_earth", ModBlocks.BURNING_EARTH);
    public static final RegistryObject<BlockItem> FROZEN_GRASS =
        blockItem("frozen_grass", ModBlocks.FROZEN_GRASS);
    public static final RegistryObject<BlockItem> FROZEN_DIRT =
        blockItem("frozen_dirt", ModBlocks.FROZEN_DIRT);
    public static final RegistryObject<BlockItem> FROZEN_LOG =
        blockItem("frozen_log", ModBlocks.FROZEN_LOG);
    public static final RegistryObject<BlockItem> FROZEN_PLANKS =
        blockItem("frozen_planks", ModBlocks.FROZEN_PLANKS);
    public static final RegistryObject<BlockItem> IMPACT_DIRT =
        blockItem("impact_dirt", ModBlocks.IMPACT_DIRT);
    public static final RegistryObject<BlockItem> LEAVES_LAYER =
        blockItem("leaves_layer", ModBlocks.LEAVES_LAYER);
    public static final RegistryObject<BlockItem> BLOCK_FALLOUT =
        blockItem("block_fallout", ModBlocks.BLOCK_FALLOUT);
    public static final RegistryObject<BlockItem> SCORCHED_DEEPSLATE =
        blockItem("scorched_deepslate", ModBlocks.SCORCHED_DEEPSLATE);
    public static final RegistryObject<BlockItem> WASTE_DEEPSLATE =
        blockItem("waste_deepslate", ModBlocks.WASTE_DEEPSLATE);
    public static final RegistryObject<BlockItem> WASTE_TUFF =
        blockItem("waste_tuff", ModBlocks.WASTE_TUFF);
    public static final RegistryObject<BlockItem> TRINITITE_GLASS =
        blockItem("trinitite_glass", ModBlocks.TRINITITE_GLASS);
    public static final RegistryObject<BlockItem> ORE_SELLAFIELD_DIAMOND =
        blockItem("ore_sellafield_diamond", ModBlocks.ORE_SELLAFIELD_DIAMOND);
    public static final RegistryObject<BlockItem> ORE_SELLAFIELD_EMERALD =
        blockItem("ore_sellafield_emerald", ModBlocks.ORE_SELLAFIELD_EMERALD);
    public static final RegistryObject<BlockItem> ORE_SELLAFIELD_URANIUM =
        blockItem("ore_sellafield_uranium", ModBlocks.ORE_SELLAFIELD_URANIUM);
    public static final RegistryObject<BlockItem> ORE_SELLAFIELD_URANIUM_SCORCHED =
        blockItem("ore_sellafield_uranium_scorched", ModBlocks.ORE_SELLAFIELD_URANIUM_SCORCHED);
    public static final RegistryObject<BlockItem> ORE_SELLAFIELD_SCHRABIDIUM =
        blockItem("ore_sellafield_schrabidium", ModBlocks.ORE_SELLAFIELD_SCHRABIDIUM);
    public static final RegistryObject<BlockItem> ORE_SELLAFIELD_RADGEM =
        blockItem("ore_sellafield_radgem", ModBlocks.ORE_SELLAFIELD_RADGEM);
    public static final RegistryObject<BlockItem> SELLAFIELD_BEDROCK =
        blockItem("sellafield_bedrock", ModBlocks.SELLAFIELD_BEDROCK);
    public static final RegistryObject<BlockItem> BLOCK_CORIUM =
        blockItem("block_corium", ModBlocks.BLOCK_CORIUM);
    public static final RegistryObject<BlockItem> BLOCK_CORIUM_COBBLE =
        blockItem("block_corium_cobble", ModBlocks.BLOCK_CORIUM_COBBLE);

    /** Material -> molten ore BlockItem; existing five are reused, the rest are registered here. */
    public static final Map<String, RegistryObject<BlockItem>> SELLAFIELD_ORE_ITEMS =
        new LinkedHashMap<>();

    static {
        SELLAFIELD_ORE_ITEMS.put("diamond", ORE_SELLAFIELD_DIAMOND);
        SELLAFIELD_ORE_ITEMS.put("emerald", ORE_SELLAFIELD_EMERALD);
        SELLAFIELD_ORE_ITEMS.put("radgem", ORE_SELLAFIELD_RADGEM);
        SELLAFIELD_ORE_ITEMS.put("schrabidium", ORE_SELLAFIELD_SCHRABIDIUM);
        SELLAFIELD_ORE_ITEMS.put("uranium", ORE_SELLAFIELD_URANIUM);
        for (Map.Entry<String, RegistryObject<Block>> entry
                : ModBlocks.SELLAFIELD_ORES.entrySet()) {
            String material = entry.getKey();
            if (SELLAFIELD_ORE_ITEMS.containsKey(material)) continue;
            String id = "ore_sellafield_" + material;
            SELLAFIELD_ORE_ITEMS.put(material,
                ITEMS.register(id, () -> new BlockItem(entry.getValue().get(), basic())));
        }
    }

    // --- hazmat armor (old aMatHaz/aMatHaz2/aMatHaz3/aMatPaa) ---
    public static final ArmorMaterial HAZMAT_MATERIAL =
        new HazmatArmorMaterial("hazmat", 60, new int[]{2, 5, 4, 1}, 5);
    public static final ArmorMaterial HAZMAT_RED_MATERIAL =
        new HazmatArmorMaterial("hazmat_red", 60, new int[]{2, 5, 4, 1}, 5);
    public static final ArmorMaterial HAZMAT_GREY_MATERIAL =
        new HazmatArmorMaterial("hazmat_grey", 60, new int[]{2, 5, 4, 1}, 5);
    public static final ArmorMaterial HAZMAT_PAA_MATERIAL =
        new HazmatArmorMaterial("hazmat_paa", 75, new int[]{3, 8, 6, 3}, 25);

    // Old ArmorHazmatMask: gas masks with no blacklist (full hoods).
    public static final RegistryObject<Item> HAZMAT_HELMET = ITEMS.register("hazmat_helmet",
        () -> new GasMaskItem(HAZMAT_MATERIAL, ArmorItem.Type.HELMET, single(), null));
    public static final RegistryObject<Item> HAZMAT_PLATE =
        armor("hazmat_plate", HAZMAT_MATERIAL, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> HAZMAT_LEGS =
        armor("hazmat_legs", HAZMAT_MATERIAL, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> HAZMAT_BOOTS =
        armor("hazmat_boots", HAZMAT_MATERIAL, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> HAZMAT_HELMET_RED = ITEMS.register("hazmat_helmet_red",
        () -> new GasMaskItem(HAZMAT_RED_MATERIAL, ArmorItem.Type.HELMET, single(), null));
    public static final RegistryObject<Item> HAZMAT_PLATE_RED =
        armor("hazmat_plate_red", HAZMAT_RED_MATERIAL, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> HAZMAT_LEGS_RED =
        armor("hazmat_legs_red", HAZMAT_RED_MATERIAL, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> HAZMAT_BOOTS_RED =
        armor("hazmat_boots_red", HAZMAT_RED_MATERIAL, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> HAZMAT_HELMET_GREY = ITEMS.register("hazmat_helmet_grey",
        () -> new GasMaskItem(HAZMAT_GREY_MATERIAL, ArmorItem.Type.HELMET, single(), null));
    public static final RegistryObject<Item> HAZMAT_PLATE_GREY =
        armor("hazmat_plate_grey", HAZMAT_GREY_MATERIAL, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> HAZMAT_LEGS_GREY =
        armor("hazmat_legs_grey", HAZMAT_GREY_MATERIAL, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> HAZMAT_BOOTS_GREY =
        armor("hazmat_boots_grey", HAZMAT_GREY_MATERIAL, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> HAZMAT_PAA_HELMET =
        ITEMS.register("hazmat_paa_helmet",
            () -> new GasMaskItem(HAZMAT_PAA_MATERIAL, ArmorItem.Type.HELMET, single(), null));
    public static final RegistryObject<Item> HAZMAT_PAA_PLATE =
        armor("hazmat_paa_plate", HAZMAT_PAA_MATERIAL, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> HAZMAT_PAA_LEGS =
        armor("hazmat_paa_legs", HAZMAT_PAA_MATERIAL, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> HAZMAT_PAA_BOOTS =
        armor("hazmat_paa_boots", HAZMAT_PAA_MATERIAL, ArmorItem.Type.BOOTS);

    // --- old starter kits (ItemStarterKit): bomb + parts, optionally a hazmat suit ---
    private static final List<Supplier<Item>> HAZMAT_YELLOW =
        hazmat(HAZMAT_HELMET, HAZMAT_PLATE, HAZMAT_LEGS, HAZMAT_BOOTS);
    private static final List<Supplier<Item>> HAZMAT_RED =
        hazmat(HAZMAT_HELMET_RED, HAZMAT_PLATE_RED, HAZMAT_LEGS_RED, HAZMAT_BOOTS_RED);
    private static final List<Supplier<Item>> HAZMAT_GREY =
        hazmat(HAZMAT_HELMET_GREY, HAZMAT_PLATE_GREY, HAZMAT_LEGS_GREY, HAZMAT_BOOTS_GREY);
    private static final List<Supplier<Item>> NO_HAZMAT = List.of();

    public static final RegistryObject<Item> GADGET_KIT = ITEMS.register("gadget_kit",
        () -> new KitItem(List.of(stack(NUKE_GADGET), stack(EARLY_EXPLOSIVE_LENSES),
            stack(EARLY_EXPLOSIVE_LENSES), stack(EARLY_EXPLOSIVE_LENSES),
            stack(EARLY_EXPLOSIVE_LENSES), stack(GADGET_WIREING), stack(GADGET_CORE)),
            HAZMAT_YELLOW));
    public static final RegistryObject<Item> BOY_KIT = ITEMS.register("boy_kit",
        () -> new KitItem(List.of(stack(NUKE_BOY), stack(BOY_SHIELDING), stack(BOY_TARGET),
            stack(BOY_BULLET), stack(BOY_PROPELLANT), stack(BOY_IGNITER)), HAZMAT_YELLOW));
    public static final RegistryObject<Item> MAN_KIT = ITEMS.register("man_kit",
        () -> new KitItem(List.of(stack(NUKE_MAN), stack(EARLY_EXPLOSIVE_LENSES),
            stack(EARLY_EXPLOSIVE_LENSES), stack(EARLY_EXPLOSIVE_LENSES),
            stack(EARLY_EXPLOSIVE_LENSES), stack(MAN_IGNITER), stack(MAN_CORE)),
            HAZMAT_YELLOW));
    public static final RegistryObject<Item> MIKE_KIT = ITEMS.register("mike_kit",
        () -> new KitItem(List.of(stack(NUKE_MIKE), stack(EXPLOSIVE_LENSES),
            stack(EXPLOSIVE_LENSES), stack(EXPLOSIVE_LENSES), stack(EXPLOSIVE_LENSES),
            stack(MAN_CORE), stack(MIKE_CORE), stack(MIKE_DEUT), stack(MIKE_COOLING_UNIT)),
            HAZMAT_YELLOW));
    public static final RegistryObject<Item> TSAR_KIT = ITEMS.register("tsar_kit",
        () -> new KitItem(List.of(stack(NUKE_TSAR), stack(EXPLOSIVE_LENSES),
            stack(EXPLOSIVE_LENSES), stack(EXPLOSIVE_LENSES), stack(EXPLOSIVE_LENSES),
            stack(MAN_CORE), stack(TSAR_CORE)), HAZMAT_YELLOW));
    public static final RegistryObject<Item> FLEIJA_KIT = ITEMS.register("fleija_kit",
        () -> new KitItem(List.of(stack(NUKE_FLEIJA), stack(FLEIJA_IGNITER),
            stack(FLEIJA_IGNITER), stack(FLEIJA_PROPELLANT), stack(FLEIJA_PROPELLANT),
            stack(FLEIJA_PROPELLANT), stack(FLEIJA_CORE), stack(FLEIJA_CORE), stack(FLEIJA_CORE),
            stack(FLEIJA_CORE), stack(FLEIJA_CORE), stack(FLEIJA_CORE)), HAZMAT_GREY));
    public static final RegistryObject<Item> SOLINIUM_KIT = ITEMS.register("solinium_kit",
        () -> new KitItem(List.of(stack(NUKE_SOLINIUM), stack(SOLINIUM_IGNITER),
            stack(SOLINIUM_IGNITER), stack(SOLINIUM_IGNITER), stack(SOLINIUM_IGNITER),
            stack(SOLINIUM_PROPELLANT), stack(SOLINIUM_PROPELLANT), stack(SOLINIUM_PROPELLANT),
            stack(SOLINIUM_PROPELLANT), stack(SOLINIUM_CORE)), HAZMAT_RED));
    public static final RegistryObject<Item> MULTI_KIT = ITEMS.register("multi_kit",
        () -> new KitItem(List.of(stack(BOMB_MULTI, 6), stack(Items.TNT, 26),
            stack(Items.GUNPOWDER, 2), resourceStack("pellet_cluster", 2),
            resourceStack("powder_fire", 2), resourceStack("powder_poison", 2),
            resourceStack("pellet_gas", 2)), NO_HAZMAT));
    public static final RegistryObject<Item> CUSTOM_KIT = ITEMS.register("custom_kit",
        () -> new KitItem(List.of(stack(NUKE_CUSTOM), stack(CUSTOM_TNT, 6),
            stack(CUSTOM_NUKE, 4), stack(CUSTOM_HYDRO, 2), stack(CUSTOM_AMAT, 2),
            stack(CUSTOM_DIRTY, 3), stack(CUSTOM_SCHRAB, 1), stack(CUSTOM_FALL, 1)),
            NO_HAZMAT));
    public static final RegistryObject<Item> PROTOTYPE_KIT = ITEMS.register("prototype_kit",
        () -> new KitItem(List.of(stack(NUKE_PROTOTYPE), stack(IGNITER),
            stack(org.ffp.hbm1201resource.common.init.ModItems.CELL_SAS3, 4),
            stack(ROD_QUAD_URANIUM, 4), stack(ROD_QUAD_LEAD, 4), stack(ROD_QUAD_NP237, 2)),
            HAZMAT_GREY));

    // --- gas masks, filters and the old protection helmets ---
    // Materials follow the old EnumHelper.addArmorMaterial(name, durabilityFactor, {h,c,l,b}, ench):
    // iron 15, rag 150, asbestos 20, liquidator 750, schrabidium 100, euphemium 15,000,000.
    public static final ArmorMaterial MASK_MATERIAL =
        new HazmatArmorMaterial("mask", 15, new int[]{2, 6, 5, 2}, 9);
    public static final ArmorMaterial RAG_MATERIAL =
        new HazmatArmorMaterial("mask", 150, new int[]{1, 1, 1, 1}, 0);
    public static final ArmorMaterial ASBESTOS_MATERIAL =
        new HazmatArmorMaterial("asbestos", 20, new int[]{1, 4, 3, 1}, 5);
    public static final ArmorMaterial LIQUIDATOR_MATERIAL =
        new HazmatArmorMaterial("liquidator", 750, new int[]{3, 8, 6, 3}, 10);
    public static final ArmorMaterial SCHRABIDIUM_MATERIAL =
        new HazmatArmorMaterial("schrabidium", 100, new int[]{3, 8, 6, 3}, 50);
    public static final ArmorMaterial EUPHEMIUM_MATERIAL =
        new HazmatArmorMaterial("euphemium", 15_000_000, new int[]{3, 8, 6, 3}, 100);

    // Resource paths must be lowercase in 1.20.1 (ResourceLocation validation).
    private static final String GAS_MASK_TEXTURE =
        "hbm1201nuclear:textures/models/gas_mask_model.png";
    private static final String M65_TEXTURE =
        "hbm1201nuclear:textures/models/model_m65.png";
    private static final String M65_MONO_TEXTURE =
        "hbm1201nuclear:textures/models/model_m65_mono.png";
    private static final String GOGGLES_TEXTURE =
        "hbm1201nuclear:textures/models/goggles_model.png";
    private static final String LIQUIDATOR_LAYER =
        "hbm1201nuclear:textures/models/armor/liquidator_helmet_layer_1.png";

    /** Old {@code ArmorGasMask}: blacklist from {@code getBlacklist}; filters come from items. */
    public static final RegistryObject<Item> GAS_MASK = ITEMS.register("gas_mask",
        () -> new GasMaskItem(MASK_MATERIAL, ArmorItem.Type.HELMET, single(), GAS_MASK_TEXTURE,
            ProtectionClass.GAS_BLISTERING));
    public static final RegistryObject<Item> GAS_MASK_M65 = ITEMS.register("gas_mask_m65",
        () -> new GasMaskItem(MASK_MATERIAL, ArmorItem.Type.HELMET, single(), M65_TEXTURE,
            ProtectionClass.GAS_BLISTERING));
    public static final RegistryObject<Item> GAS_MASK_MONO = ITEMS.register("gas_mask_mono",
        () -> new GasMaskItem(MASK_MATERIAL, ArmorItem.Type.HELMET, single(), M65_MONO_TEXTURE,
            ProtectionClass.GAS_LUNG, ProtectionClass.GAS_BLISTERING,
            ProtectionClass.BACTERIA));

    public static final RegistryObject<Item> MASK_RAG = ITEMS.register("mask_rag",
        () -> new LegacyArmorItem(RAG_MATERIAL, ArmorItem.Type.HELMET, single(), null));
    public static final RegistryObject<Item> MASK_PISS = ITEMS.register("mask_piss",
        () -> new LegacyArmorItem(RAG_MATERIAL, ArmorItem.Type.HELMET, single(), null));

    public static final RegistryObject<Item> GAS_MASK_FILTER =
        ITEMS.register("gas_mask_filter", GasMaskFilterItem::new);
    public static final RegistryObject<Item> GAS_MASK_FILTER_MONO =
        ITEMS.register("gas_mask_filter_mono", GasMaskFilterItem::new);
    public static final RegistryObject<Item> GAS_MASK_FILTER_COMBO =
        ITEMS.register("gas_mask_filter_combo", GasMaskFilterItem::new);
    public static final RegistryObject<Item> GAS_MASK_FILTER_RAG =
        ITEMS.register("gas_mask_filter_rag", GasMaskFilterItem::new);
    public static final RegistryObject<Item> GAS_MASK_FILTER_PISS =
        ITEMS.register("gas_mask_filter_piss", GasMaskFilterItem::new);

    public static final RegistryObject<Item> GOGGLES = ITEMS.register("goggles",
        () -> new LegacyArmorItem(MASK_MATERIAL, ArmorItem.Type.HELMET, single(),
            GOGGLES_TEXTURE));
    public static final RegistryObject<Item> ASHGLASSES = ITEMS.register("ashglasses",
        () -> new LegacyArmorItem(MASK_MATERIAL, ArmorItem.Type.HELMET, single(),
            GOGGLES_TEXTURE));

    public static final RegistryObject<Item> LIQUIDATOR_HELMET = ITEMS.register("liquidator_helmet",
        () -> new GasMaskItem(LIQUIDATOR_MATERIAL, ArmorItem.Type.HELMET, single(),
            LIQUIDATOR_LAYER));

    public static final RegistryObject<Item> LIQUIDATOR_PLATE = ITEMS.register("liquidator_plate",
        () -> new LegacyArmorItem(LIQUIDATOR_MATERIAL, ArmorItem.Type.CHESTPLATE, single(), null));
    public static final RegistryObject<Item> LIQUIDATOR_LEGS = ITEMS.register("liquidator_legs",
        () -> new LegacyArmorItem(LIQUIDATOR_MATERIAL, ArmorItem.Type.LEGGINGS, single(), null));
    public static final RegistryObject<Item> LIQUIDATOR_BOOTS = ITEMS.register("liquidator_boots",
        () -> new LegacyArmorItem(LIQUIDATOR_MATERIAL, ArmorItem.Type.BOOTS, single(), null));

    public static final RegistryObject<Item> GAS_MASK_OLDE = ITEMS.register("gas_mask_olde",
        () -> new GasMaskItem(MASK_MATERIAL, ArmorItem.Type.HELMET, single(),
            "hbm1201nuclear:textures/models/armor/mask_olde_layer_1.png"));
    public static final RegistryObject<Item> MASK_OF_INFAMY = ITEMS.register("mask_of_infamy",
        () -> new LegacyArmorItem(MASK_MATERIAL, ArmorItem.Type.HELMET, single(),
            "hbm1201nuclear:textures/models/armor/mask_of_infamy_layer_1.png"));

    public static final ArmorMaterial WINGS_MATERIAL =
        new HazmatArmorMaterial("wings", 0, new int[]{0, 0, 0, 0}, 0);
    public static final RegistryObject<Item> WINGS_LIMP = ITEMS.register("wings_limp",
        () -> new LegacyArmorItem(WINGS_MATERIAL, ArmorItem.Type.CHESTPLATE, single(),
            "hbm1201nuclear:textures/models/armor/wings_limp_layer_1.png"));
    public static final RegistryObject<Item> WINGS_MURK = ITEMS.register("wings_murk",
        () -> new LegacyArmorItem(WINGS_MATERIAL, ArmorItem.Type.CHESTPLATE, single(),
            "hbm1201nuclear:textures/models/armor/wings_murk_layer_1.png"));

    // --- old ArmorFSB full sets: layer textures + full-set potion effects ---
    public static final ArmorMaterial STEEL_MATERIAL =
        new HazmatArmorMaterial("steel", 30, new int[]{3, 8, 6, 3}, 5);
    public static final ArmorMaterial TITANIUM_MATERIAL =
        new HazmatArmorMaterial("titanium", 25, new int[]{3, 8, 6, 3}, 9);
    public static final ArmorMaterial ALLOY_MATERIAL =
        new HazmatArmorMaterial("alloy", 40, new int[]{3, 8, 6, 3}, 12);
    public static final ArmorMaterial SECURITY_MATERIAL =
        new HazmatArmorMaterial("security", 100, new int[]{3, 8, 6, 3}, 15);
    public static final ArmorMaterial COBALT_MATERIAL =
        new HazmatArmorMaterial("cobalt", 70, new int[]{3, 8, 6, 3}, 60);
    public static final ArmorMaterial STARMETAL_MATERIAL =
        new HazmatArmorMaterial("starmetal", 150, new int[]{3, 8, 6, 3}, 100);
    public static final ArmorMaterial ROBES_MATERIAL =
        new HazmatArmorMaterial("robes", 15, new int[]{2, 5, 4, 1}, 12);
    public static final ArmorMaterial CMB_MATERIAL =
        new HazmatArmorMaterial("cmb", 60, new int[]{3, 8, 6, 3}, 50);
    public static final ArmorMaterial DNT_MATERIAL =
        new HazmatArmorMaterial("dnt", 3, new int[]{1, 1, 1, 1}, 0);
    public static final ArmorMaterial PAA_MATERIAL =
        new HazmatArmorMaterial("paa", 75, new int[]{3, 8, 6, 3}, 25);
    public static final ArmorMaterial ZIRCONIUM_MATERIAL =
        new HazmatArmorMaterial("zirconium", 1000, new int[]{2, 5, 3, 1}, 1000);

    public record ArmorSet(RegistryObject<Item> helmet, RegistryObject<Item> chest,
                           RegistryObject<Item> legs, RegistryObject<Item> boots) {}

    private static MobEffectInstance effect(MobEffect effect, int amplifier) {
        return new MobEffectInstance(effect, 20, amplifier);
    }

    private static MobEffectInstance effect(MobEffect effect, int amplifier, int duration) {
        return new MobEffectInstance(effect, duration, amplifier);
    }

    /**
     * Old {@code ArmorFSB} set: every piece shares the material; the chestplate applies the
     * effects while all four (or three, with {@code noHelmet}) are worn.
     */
    private static ArmorSet set(String name, ArmorMaterial material, boolean noHelmet,
                                boolean fallGuard, MobEffectInstance... effects) {
        return new ArmorSet(
            noHelmet ? null : piece(name, "helmet", material, ArmorItem.Type.HELMET,
                noHelmet, fallGuard, effects),
            piece(name, "plate", material, ArmorItem.Type.CHESTPLATE,
                noHelmet, fallGuard, effects),
            piece(name, "legs", material, ArmorItem.Type.LEGGINGS,
                noHelmet, fallGuard, effects),
            piece(name, "boots", material, ArmorItem.Type.BOOTS,
                noHelmet, fallGuard, effects));
    }

    private static RegistryObject<Item> piece(String set, String piece, ArmorMaterial material,
                                              ArmorItem.Type type, boolean noHelmet,
                                              boolean fallGuard, MobEffectInstance... effects) {
        return ITEMS.register(set + "_" + piece, () -> new SetBonusArmorItem(
            material, type, single(), null, noHelmet, fallGuard, effects));
    }

    public static final ArmorSet STEEL_SET = set("steel", STEEL_MATERIAL, false, false);
    public static final ArmorSet TITANIUM_SET = set("titanium", TITANIUM_MATERIAL, false, false);
    public static final ArmorSet ALLOY_SET = set("alloy", ALLOY_MATERIAL, false, false);
    public static final ArmorSet SECURITY_SET = set("security", SECURITY_MATERIAL, false, false);
    public static final ArmorSet COBALT_SET = set("cobalt", COBALT_MATERIAL, false, false);
    public static final ArmorSet STARMETAL_SET = set("starmetal", STARMETAL_MATERIAL, false, false);
    public static final ArmorSet ROBES_SET = set("robes", ROBES_MATERIAL, false, false);
    public static final ArmorSet CMB_SET = set("cmb", CMB_MATERIAL, false, false,
        effect(MobEffects.DIG_SPEED, 2), effect(MobEffects.MOVEMENT_SPEED, 2),
        effect(MobEffects.DAMAGE_BOOST, 4));
    public static final ArmorSet ASBESTOS_SET = set("asbestos", ASBESTOS_MATERIAL, false, false);
    public static final ArmorSet SCHRABIDIUM_SET =
        set("schrabidium", SCHRABIDIUM_MATERIAL, false, false,
            effect(MobEffects.DIG_SPEED, 2), effect(MobEffects.DAMAGE_BOOST, 2),
            effect(MobEffects.JUMP, 1), effect(MobEffects.MOVEMENT_SPEED, 2));
    public static final ArmorSet EUPHEMIUM_SET =
        set("euphemium", EUPHEMIUM_MATERIAL, false, true,
            effect(MobEffects.REGENERATION, 127), effect(MobEffects.DAMAGE_RESISTANCE, 127),
            effect(MobEffects.FIRE_RESISTANCE, 127), effect(MobEffects.SATURATION, 127));
    public static final ArmorSet DNT_SET = set("dnt", DNT_MATERIAL, false, false);
    public static final ArmorSet PAA_SET = set("paa", PAA_MATERIAL, true, false,
        effect(MobEffects.DIG_SPEED, 0));

    /** Old only registers the zirconium legs. */
    public static final RegistryObject<Item> ZIRCONIUM_LEGS = ITEMS.register("zirconium_legs",
        () -> new LegacyArmorItem(ZIRCONIUM_MATERIAL, ArmorItem.Type.LEGGINGS, single(), null));

    // --- old ArmorFSBPowered sets (batch B2a) ------------------------------------------------
    public static final ArmorMaterial T51_MATERIAL =
        new HazmatArmorMaterial("t51", 150, new int[]{3, 8, 6, 3}, 0);
    /** Old {@code aMatAJR} is shared by ajr/ajro/rpa/ncrpa, so mixing their pieces is a set. */
    public static final ArmorMaterial POWER_MATERIAL =
        new HazmatArmorMaterial("rpa", 150, new int[]{3, 8, 6, 3}, 0);
    public static final ArmorMaterial HEV_MATERIAL =
        new HazmatArmorMaterial("hev", 150, new int[]{3, 8, 6, 3}, 0);
    public static final ArmorMaterial ENVSUIT_MATERIAL =
        new HazmatArmorMaterial("envsuit", 150, new int[]{3, 8, 6, 3}, 10);
    public static final ArmorMaterial FAU_MATERIAL =
        new HazmatArmorMaterial("fau", 150, new int[]{3, 8, 6, 3}, 0);
    public static final ArmorMaterial DNS_MATERIAL =
        new HazmatArmorMaterial("dns", 150, new int[]{3, 8, 6, 3}, 0);

    private static ArmorSet powered(String name, ArmorMaterial material,
                                    PoweredArmorItem.Behavior behavior,
                                    int maxPower, int chargeRate, int consumption, int drain,
                                    MobEffectInstance... effects) {
        return new ArmorSet(
            poweredPiece(name, "helmet", material, ArmorItem.Type.HELMET, behavior,
                maxPower, chargeRate, consumption, drain, effects),
            poweredPiece(name, "plate", material, ArmorItem.Type.CHESTPLATE, behavior,
                maxPower, chargeRate, consumption, drain, effects),
            poweredPiece(name, "legs", material, ArmorItem.Type.LEGGINGS, behavior,
                maxPower, chargeRate, consumption, drain, effects),
            poweredPiece(name, "boots", material, ArmorItem.Type.BOOTS, behavior,
                maxPower, chargeRate, consumption, drain, effects));
    }

    private static RegistryObject<Item> poweredPiece(String set, String piece, ArmorMaterial material,
                                                     ArmorItem.Type type,
                                                     PoweredArmorItem.Behavior behavior,
                                                     int maxPower, int chargeRate, int consumption,
                                                     int drain, MobEffectInstance... effects) {
        return ITEMS.register(set + "_" + piece, () -> new PoweredArmorItem(
            material, type, false, behavior, maxPower, chargeRate, consumption, drain, effects));
    }

    public static final ArmorSet T51_SET = powered("t51", T51_MATERIAL,
        PoweredArmorItem.Behavior.NONE, 1_000_000, 10_000, 1_000, 5,
        effect(MobEffects.DAMAGE_BOOST, 0));
    public static final ArmorSet AJR_SET = powered("ajr", POWER_MATERIAL,
        PoweredArmorItem.Behavior.NONE, 2_500_000, 10_000, 2_000, 25,
        effect(MobEffects.JUMP, 0), effect(MobEffects.DAMAGE_BOOST, 0));
    public static final ArmorSet AJRO_SET = powered("ajro", POWER_MATERIAL,
        PoweredArmorItem.Behavior.NONE, 2_500_000, 10_000, 2_000, 25,
        effect(MobEffects.JUMP, 0), effect(MobEffects.DAMAGE_BOOST, 0));
    public static final ArmorSet RPA_SET = powered("rpa", POWER_MATERIAL,
        PoweredArmorItem.Behavior.NONE, 2_500_000, 10_000, 2_000, 25,
        effect(MobEffects.DAMAGE_BOOST, 3));
    public static final ArmorSet NCRPA_SET = powered("ncrpa", POWER_MATERIAL,
        PoweredArmorItem.Behavior.NCRPA, 2_500_000, 10_000, 2_000, 25,
        effect(MobEffects.DAMAGE_BOOST, 3));
    public static final ArmorSet HEV_SET = powered("hev", HEV_MATERIAL,
        PoweredArmorItem.Behavior.NONE, 1_000_000, 10_000, 2_500, 0,
        effect(MobEffects.MOVEMENT_SPEED, 1), effect(MobEffects.JUMP, 0));
    public static final ArmorSet ENVSUIT_SET = powered("envsuit", ENVSUIT_MATERIAL,
        PoweredArmorItem.Behavior.ENVSUIT, 100_000, 1_000, 250, 0,
        effect(MobEffects.MOVEMENT_SPEED, 1), effect(MobEffects.JUMP, 0));
    public static final ArmorSet FAU_SET = powered("fau", FAU_MATERIAL,
        PoweredArmorItem.Behavior.NONE, 10_000_000, 10_000, 2_500, 0,
        effect(MobEffects.JUMP, 1));
    public static final ArmorSet DNS_SET = powered("dns", DNS_MATERIAL,
        PoweredArmorItem.Behavior.DNS, 1_000_000_000, 1_000_000, 100_000, 115,
        effect(MobEffects.DAMAGE_BOOST, 9), effect(MobEffects.DIG_SPEED, 7),
        effect(MobEffects.JUMP, 2));

    // --- batch B2b-1: taurun / trenchmaster / steam suit / diesel suit ----------------------
    public static final ArmorMaterial TAURUN_MATERIAL =
        new HazmatArmorMaterial("taurun", 150, new int[]{3, 8, 6, 3}, 10);
    public static final ArmorMaterial TRENCHMASTER_MATERIAL =
        new HazmatArmorMaterial("trenchmaster", 150, new int[]{3, 8, 6, 3}, 0);
    public static final ArmorMaterial STEAMSUIT_MATERIAL =
        new HazmatArmorMaterial("steamsuit", 150, new int[]{3, 8, 6, 3}, 0);
    public static final ArmorMaterial DIESELSUIT_MATERIAL =
        new HazmatArmorMaterial("dieselsuit", 150, new int[]{3, 8, 6, 3}, 0);

    public static final ArmorSet TAURUN_SET = set("taurun", TAURUN_MATERIAL, false, false,
        effect(MobEffects.DAMAGE_BOOST, 0));
    public static final ArmorSet TRENCHMASTER_SET =
        set("trenchmaster", TRENCHMASTER_MATERIAL, false, false,
            effect(MobEffects.DAMAGE_BOOST, 2), effect(MobEffects.DIG_SPEED, 1),
            effect(MobEffects.JUMP, 1), effect(MobEffects.MOVEMENT_SPEED, 0));
    public static final ArmorSet STEAMSUIT_SET = fueled("steamsuit", STEAMSUIT_MATERIAL,
        resourceFluid("steam"), java.util.List.of(resourceFluid("steam")),
        64_000, 500, 50, 1, -0.025D, effect(MobEffects.DIG_SPEED, 4));
    public static final ArmorSet DIESELSUIT_SET = fueled("dieselsuit", DIESELSUIT_MATERIAL,
        resourceFluid("diesel"),
        java.util.List.of(resourceFluid("diesel"), resourceFluid("diesel_crack")),
        64_000, 500, 50, 1, 0.0D,
        effect(MobEffects.MOVEMENT_SPEED, 2), effect(MobEffects.JUMP, 2));

    /** The old resource module owns the fluid registry; resolve lazily at first use. */
    private static java.util.function.Supplier<net.minecraft.world.level.material.Fluid>
            resourceFluid(String path) {
        return () -> ForgeRegistries.FLUIDS.getValue(
            new net.minecraft.resources.ResourceLocation("hbm1201resource", path));
    }

    private static ArmorSet fueled(String name, ArmorMaterial material,
                                   java.util.function.Supplier<net.minecraft.world.level.material.Fluid>
                                       primary,
                                   java.util.List<java.util.function.Supplier<
                                       net.minecraft.world.level.material.Fluid>> accepted,
                                   int maxFuel, int fillRate, int consumption, int drain,
                                   double slowMultiplier, MobEffectInstance... effects) {
        return new ArmorSet(
            fueledPiece(name, "helmet", material, ArmorItem.Type.HELMET, primary, accepted,
                maxFuel, fillRate, consumption, drain, slowMultiplier, effects),
            fueledPiece(name, "plate", material, ArmorItem.Type.CHESTPLATE, primary, accepted,
                maxFuel, fillRate, consumption, drain, slowMultiplier, effects),
            fueledPiece(name, "legs", material, ArmorItem.Type.LEGGINGS, primary, accepted,
                maxFuel, fillRate, consumption, drain, slowMultiplier, effects),
            fueledPiece(name, "boots", material, ArmorItem.Type.BOOTS, primary, accepted,
                maxFuel, fillRate, consumption, drain, slowMultiplier, effects));
    }

    private static RegistryObject<Item> fueledPiece(
            String set, String piece, ArmorMaterial material, ArmorItem.Type type,
            java.util.function.Supplier<net.minecraft.world.level.material.Fluid> primary,
            java.util.List<java.util.function.Supplier<net.minecraft.world.level.material.Fluid>>
                accepted,
            int maxFuel, int fillRate, int consumption, int drain, double slowMultiplier,
            MobEffectInstance... effects) {
        return ITEMS.register(set + "_" + piece, () -> new FueledArmorItem(
            material, type, primary, accepted, maxFuel, fillRate, consumption, drain,
            slowMultiplier, effects));
    }

    /** Old {@code setRadResist} (per-slot weights) + {@code setHazardClass} (helmet only). */
    public static void registerPoweredArmor() {
        registerHazmat(T51_SET, 1.0D, false);
        registerHazmat(AJR_SET, 1.3D, true);
        registerHazmat(AJRO_SET, 1.3D, true);
        registerHazmat(RPA_SET, 2.0D, true);
        registerHazmat(NCRPA_SET, 1.7D, true);
        registerHazmat(HEV_SET, 2.3D, true);
        registerHazmat(ENVSUIT_SET, 1.0D, true);
        registerHazmat(FAU_SET, 4.0D, true);
        registerHazmat(DNS_SET, 5.0D, true);
    }

    /** Batch B2b-1: the old taurun/trenchmaster/steamsuit resistances; dieselsuit had none. */
    public static void registerB2b1Armor() {
        registerHazmat(TAURUN_SET, 0.125D, true);
        registerHazmat(TRENCHMASTER_SET, 1.0D, true);
        registerHazmat(STEAMSUIT_SET, 1.3D, true);
    }

    /** Batch B2b-2: old BJ had {@code setRadResist(1D)} + the full hazard package; bismuth none. */
    public static void registerB2b2Armor() {
        registerHazmat(BJ_SET, 1.0D, true);
        com.fireflytech.core.api.hazard.HazmatRegistry.register(BJ_PLATE_JETPACK.get(),
            1.0D * com.fireflytech.core.api.hazard.HazmatRegistry.CHEST);
    }

    // --- batch B2b-2: jetpacks, BJ (blackjack) and bismuth ----------------------------------
    /** Old {@code aMatBJ}: lunar cybernetics, 150 durability factor, 10M FE chestplate. */
    public static final ArmorMaterial BJ_MATERIAL =
        new HazmatArmorMaterial("bj", 150, new int[]{3, 8, 6, 3}, 0);
    /** Old {@code aMatBismuth}: starmetal-tier, enchantability 100. */
    public static final ArmorMaterial BISMUTH_MATERIAL =
        new HazmatArmorMaterial("bismuth", 100, new int[]{3, 8, 6, 3}, 100);
    /** Jetpacks are worn as a zero-defence chestplate until the armour-mod system lands. */
    public static final ArmorMaterial JETPACK_MATERIAL =
        new HazmatArmorMaterial("jetpack", 0, new int[]{0, 0, 0, 0}, 0);

    /** Old BJ cloned this list onto every piece; the chestplate applies it. */
    private static MobEffectInstance[] bjEffects() {
        return new MobEffectInstance[]{effect(MobEffects.MOVEMENT_SPEED, 1),
            effect(MobEffects.JUMP, 0), effect(MobEffects.SATURATION, 0)};
    }

    public static final ArmorSet BJ_SET = powered("bj", BJ_MATERIAL,
        PoweredArmorItem.Behavior.BJ, 10_000_000, 10_000, 1_000, 100, bjEffects());
    /** Old {@code ArmorBJJetpack}: the same chestplate plus the thrust/glider behaviour. */
    public static final RegistryObject<Item> BJ_PLATE_JETPACK = ITEMS.register("bj_plate_jetpack",
        () -> new PoweredArmorItem(BJ_MATERIAL, ArmorItem.Type.CHESTPLATE, false,
            PoweredArmorItem.Behavior.BJ, true, 10_000_000, 10_000, 1_000, 100, bjEffects()));

    /** Old bismuth effects were cloned onto all four pieces. */
    private static MobEffectInstance[] bismuthEffects() {
        return new MobEffectInstance[]{effect(MobEffects.JUMP, 6),
            effect(MobEffects.MOVEMENT_SPEED, 6), effect(MobEffects.REGENERATION, 1),
            effect(MobEffects.NIGHT_VISION, 0, 15 * 20)};
    }

    /** Old {@code ArmorBismuth}: {@code setDashCount(3)} on the helmet, read from the chestplate. */
    private static ArmorSet bismuthSet(String name, ArmorMaterial material, int dashCount) {
        MobEffectInstance[] effects = bismuthEffects();
        return new ArmorSet(
            ITEMS.register(name + "_helmet", () -> new BismuthArmorItem(
                material, ArmorItem.Type.HELMET, dashCount, effects)),
            ITEMS.register(name + "_plate", () -> new BismuthArmorItem(
                material, ArmorItem.Type.CHESTPLATE, dashCount, effects)),
            ITEMS.register(name + "_legs", () -> new BismuthArmorItem(
                material, ArmorItem.Type.LEGGINGS, dashCount, effects)),
            ITEMS.register(name + "_boots", () -> new BismuthArmorItem(
                material, ArmorItem.Type.BOOTS, dashCount, effects)));
    }

    public static final ArmorSet BISMUTH_SET = bismuthSet("bismuth", BISMUTH_MATERIAL, 3);

    // Old jetpack_fly / jetpack_vector / jetpack_boost / jetpack_break.
    private static RegistryObject<Item> jetpack(String name, JetpackItem.Kind kind, String fluid,
                                                int maxFuel) {
        return ITEMS.register(name, () -> new JetpackItem(
            JETPACK_MATERIAL, kind, resourceFluid(fluid),
            java.util.List.of(resourceFluid(fluid)), maxFuel, 10));
    }

    public static final RegistryObject<Item> JETPACK_FLY = jetpack("jetpack_fly",
        JetpackItem.Kind.REGULAR, "kerosene", 12_000);
    public static final RegistryObject<Item> JETPACK_VECTOR = jetpack("jetpack_vector",
        JetpackItem.Kind.VECTOR, "kerosene", 16_000);
    public static final RegistryObject<Item> JETPACK_BOOST = jetpack("jetpack_boost",
        JetpackItem.Kind.BOOSTER, "balefire", 32_000);
    public static final RegistryObject<Item> JETPACK_BREAK = jetpack("jetpack_break",
        JetpackItem.Kind.HOVER, "kerosene", 12_000);

    // --- batch B2c-1: headwear and jackets ---------------------------------------------------
    /** Old ArmorHat (nossy_hat): alloy helmet, +2 DT, deletes itself when dropped. */
    public static final RegistryObject<Item> NOSSY_HAT = ITEMS.register("nossy_hat",
        () -> new org.ffp.hbm1201nuclear.common.item.DamageThresholdArmorItem(
            ALLOY_MATERIAL, ArmorItem.Type.HELMET, single(), null, 2.0F, true, true));
    /** Old ArmorNo9: steel mining helmet, +0.5 DT, custom OBJ model, HUD-driven lamp. */
    public static final RegistryObject<Item> NO9 = ITEMS.register("no9",
        () -> new org.ffp.hbm1201nuclear.common.item.No9ArmorItem(
            STEEL_MATERIAL, single(), 0.5F));
    public static final RegistryObject<Item> JACKT = ITEMS.register("jackt",
        () -> new LegacyArmorItem(STEEL_MATERIAL, ArmorItem.Type.CHESTPLATE, single(),
            "hbm1201nuclear:textures/armor/jackt.png"));
    public static final RegistryObject<Item> JACKT2 = ITEMS.register("jackt2",
        () -> new LegacyArmorItem(STEEL_MATERIAL, ArmorItem.Type.CHESTPLATE, single(),
            "hbm1201nuclear:textures/armor/jackt2.png"));

    // --- batch B2d-1: armor table and the armor-mod grid -------------------------------------
    public static final RegistryObject<BlockItem> ARMOR_TABLE =
        blockItem("armor_table", ModBlocks.ARMOR_TABLE);

    private static RegistryObject<Item> mod(String name,
                                            java.util.function.Supplier<Item> supplier) {
        return ITEMS.register(name, supplier);
    }

    // Servos / pads
    public static final RegistryObject<Item> SERVO_SET =
        mod("servo_set", () -> new org.ffp.hbm1201nuclear.common.item.mods.ServoModItem(false));
    public static final RegistryObject<Item> SERVO_SET_DESH =
        mod("servo_set_desh", () -> new org.ffp.hbm1201nuclear.common.item.mods.ServoModItem(true));
    public static final RegistryObject<Item> PADS_RUBBER =
        mod("pads_rubber", () -> new org.ffp.hbm1201nuclear.common.item.mods.PadsModItem(
            0.5F, false));
    public static final RegistryObject<Item> PADS_SLIME =
        mod("pads_slime", () -> new org.ffp.hbm1201nuclear.common.item.mods.PadsModItem(
            0.25F, false));
    public static final RegistryObject<Item> PADS_STATIC =
        mod("pads_static", () -> new org.ffp.hbm1201nuclear.common.item.mods.PadsModItem(
            0.75F, true));

    // Cladding
    public static final RegistryObject<Item> CLADDING_PAINT =
        mod("cladding_paint", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .CladdingModItem(0.025D));
    public static final RegistryObject<Item> CLADDING_RUBBER =
        mod("cladding_rubber", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .CladdingModItem(0.005D));
    public static final RegistryObject<Item> CLADDING_LEAD =
        mod("cladding_lead", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .CladdingModItem(0.1D));
    public static final RegistryObject<Item> CLADDING_DESH =
        mod("cladding_desh", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .CladdingModItem(0.2D));
    public static final RegistryObject<Item> CLADDING_GHIORSIUM =
        mod("cladding_ghiorsium", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .CladdingModItem(0.5D));
    public static final RegistryObject<Item> CLADDING_IRON =
        mod("cladding_iron", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .IronCladdingModItem());
    public static final RegistryObject<Item> CLADDING_OBSIDIAN =
        mod("cladding_obsidian", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .ObsidianCladdingModItem());

    // Kevlar inserts
    private static RegistryObject<Item> insert(String name, int durability, float damage,
                                               float projectile, float explosion, float speed,
                                               boolean polonium, boolean era) {
        return mod(name, () -> new org.ffp.hbm1201nuclear.common.item.mods.InsertModItem(
            durability, damage, projectile, explosion, speed, polonium, era));
    }

    public static final RegistryObject<Item> INSERT_KEVLAR =
        insert("insert_kevlar", 1500, 1.0F, 0.9F, 1.0F, 1.0F, false, false);
    public static final RegistryObject<Item> INSERT_SAPI =
        insert("insert_sapi", 1750, 1.0F, 0.85F, 1.0F, 1.0F, false, false);
    public static final RegistryObject<Item> INSERT_ESAPI =
        insert("insert_esapi", 2000, 0.95F, 0.8F, 1.0F, 1.0F, false, false);
    public static final RegistryObject<Item> INSERT_XSAPI =
        insert("insert_xsapi", 2500, 0.9F, 0.75F, 1.0F, 1.0F, false, false);
    public static final RegistryObject<Item> INSERT_STEEL =
        insert("insert_steel", 1000, 1.0F, 0.95F, 0.75F, 0.95F, false, false);
    public static final RegistryObject<Item> INSERT_DU =
        insert("insert_du", 1500, 0.9F, 0.85F, 0.5F, 0.9F, false, false);
    public static final RegistryObject<Item> INSERT_POLONIUM =
        insert("insert_polonium", 500, 0.9F, 1.0F, 0.95F, 0.9F, true, false);
    public static final RegistryObject<Item> INSERT_GHIORSIUM =
        insert("insert_ghiorsium", 2000, 0.8F, 0.75F, 0.35F, 0.9F, false, false);
    public static final RegistryObject<Item> INSERT_ERA =
        insert("insert_era", 25, 0.5F, 1.0F, 0.25F, 1.0F, false, true);
    public static final RegistryObject<Item> INSERT_YHARONITE =
        insert("insert_yharonite", 9999, 0.01F, 1.0F, 1.0F, 1.0F, false, false);
    public static final RegistryObject<Item> INSERT_DOXIUM =
        insert("insert_doxium", 9999, 5.0F, 1.0F, 1.0F, 1.0F, false, false);

    // Extra utilities
    private static RegistryObject<Item> utility(String name,
                                                org.ffp.hbm1201nuclear.common.item.mods
                                                    .UtilityModItem.Utility utility) {
        return mod(name, () -> new org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem(
            utility));
    }

    public static final RegistryObject<Item> ARMOR_POLISH =
        utility("armor_polish", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem
            .Utility.POLISH);
    public static final RegistryObject<Item> BANDAID =
        utility("bandaid", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem.Utility.BANDAID);
    public static final RegistryObject<Item> SERUM =
        utility("serum", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem.Utility.SERUM);
    public static final RegistryObject<Item> QUARTZ_PLUTONIUM =
        utility("quartz_plutonium", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem
            .Utility.QUARTZ);
    public static final RegistryObject<Item> MORNING_GLORY =
        utility("morning_glory", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem
            .Utility.MORNING_GLORY);
    public static final RegistryObject<Item> INK =
        utility("ink", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem.Utility.INK);
    public static final RegistryObject<Item> BATHWATER =
        utility("bathwater", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem
            .Utility.BATHWATER);
    public static final RegistryObject<Item> BATHWATER_MK2 =
        utility("bathwater_mk2", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem
            .Utility.BATHWATER_MK2);
    public static final RegistryObject<Item> SPIDER_MILK =
        utility("spider_milk", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem
            .Utility.MILK);
    public static final RegistryObject<Item> WD40 =
        utility("wd40", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem.Utility.WD40);
    public static final RegistryObject<Item> CARD_QOS =
        utility("card_qos", org.ffp.hbm1201nuclear.common.item.mods.UtilityModItem
            .Utility.CARD_QOS);

    // Health
    private static RegistryObject<Item> heart(String name, float health) {
        return mod(name, () -> new org.ffp.hbm1201nuclear.common.item.mods.HealthModItem(health));
    }

    public static final RegistryObject<Item> HEART_PIECE = heart("heart_piece", 5.0F);
    public static final RegistryObject<Item> HEART_CONTAINER = heart("heart_container", 20.0F);
    public static final RegistryObject<Item> HEART_BOOSTER = heart("heart_booster", 40.0F);
    public static final RegistryObject<Item> HEART_FAB = heart("heart_fab", 60.0F);
    public static final RegistryObject<Item> BLACK_DIAMOND = heart("black_diamond", 40.0F);

    // Magnets / battery / night vision
    private static RegistryObject<Item> lodestone(String name, int range) {
        return mod(name, () -> new org.ffp.hbm1201nuclear.common.item.mods.LodestoneModItem(
            range));
    }

    public static final RegistryObject<Item> LODESTONE = lodestone("lodestone", 5);
    public static final RegistryObject<Item> HORSESHOE_MAGNET =
        lodestone("horseshoe_magnet", 8);
    public static final RegistryObject<Item> INDUSTRIAL_MAGNET =
        lodestone("industrial_magnet", 12);
    private static RegistryObject<Item> battery(String name, double multiplier) {
        return mod(name, () -> new org.ffp.hbm1201nuclear.common.item.mods.BatteryModItem(
            multiplier));
    }

    public static final RegistryObject<Item> ARMOR_BATTERY =
        battery("armor_battery", 1.25D);
    public static final RegistryObject<Item> ARMOR_BATTERY_MK2 =
        battery("armor_battery_mk2", 1.5D);
    public static final RegistryObject<Item> ARMOR_BATTERY_MK3 =
        battery("armor_battery_mk3", 2.0D);
    public static final RegistryObject<Item> NIGHT_VISION =
        mod("night_vision", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .NightVisionModItem());

    // --- batch B2d-2: attachment masks, shield, dash, revive and leftovers -------------------
    public static final RegistryObject<Item> ATTACHMENT_MASK =
        mod("attachment_mask", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .GasMaskAttachmentModItem(false));
    public static final RegistryObject<Item> ATTACHMENT_MASK_MONO =
        mod("attachment_mask_mono", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .GasMaskAttachmentModItem(true));
    public static final RegistryObject<Item> AUSTRALIUM_III =
        mod("australium_iii", () -> new org.ffp.hbm1201nuclear.common.item.mods
            .ShieldModItem(25.0F));
    public static final RegistryObject<Item> BOTTLED_CLOUD =
        mod("bottled_cloud", () -> new org.ffp.hbm1201nuclear.common.item.mods.CloudModItem());
    public static final RegistryObject<Item> MEDAL_LIQUIDATOR =
        mod("medal_liquidator", () -> new org.ffp.hbm1201nuclear.common.item.mods.MedalModItem());
    public static final RegistryObject<Item> SCRUMPY =
        mod("scrumpy", () -> new org.ffp.hbm1201nuclear.common.item.mods.ReviveModItem(1, false));
    public static final RegistryObject<Item> WILD_P =
        mod("wild_p", () -> new org.ffp.hbm1201nuclear.common.item.mods.ReviveModItem(3, false));
    public static final RegistryObject<Item> SHACKLES =
        mod("shackles", () -> new org.ffp.hbm1201nuclear.common.item.mods.ReviveModItem(0, true));
    public static final RegistryObject<Item> DEFUSER_GOLD =
        mod("defuser_gold", () -> new org.ffp.hbm1201nuclear.common.item.mods.DefuserModItem());

    private static void registerHazmat(ArmorSet set, double fullSet, boolean light) {
        com.fireflytech.core.api.hazard.HazmatRegistry.register(set.helmet().get(),
            fullSet * com.fireflytech.core.api.hazard.HazmatRegistry.HELMET);
        com.fireflytech.core.api.hazard.HazmatRegistry.register(set.chest().get(),
            fullSet * com.fireflytech.core.api.hazard.HazmatRegistry.CHEST);
        com.fireflytech.core.api.hazard.HazmatRegistry.register(set.legs().get(),
            fullSet * com.fireflytech.core.api.hazard.HazmatRegistry.LEGS);
        com.fireflytech.core.api.hazard.HazmatRegistry.register(set.boots().get(),
            fullSet * com.fireflytech.core.api.hazard.HazmatRegistry.BOOTS);

        ProtectionClass[] classes = light
            ? new ProtectionClass[]{ProtectionClass.PARTICLE_COARSE, ProtectionClass.PARTICLE_FINE,
                ProtectionClass.GAS_LUNG, ProtectionClass.BACTERIA,
                ProtectionClass.GAS_BLISTERING, ProtectionClass.GAS_MONOXIDE,
                ProtectionClass.LIGHT, ProtectionClass.SAND}
            : new ProtectionClass[]{ProtectionClass.PARTICLE_COARSE, ProtectionClass.PARTICLE_FINE,
                ProtectionClass.GAS_LUNG, ProtectionClass.BACTERIA,
                ProtectionClass.GAS_BLISTERING, ProtectionClass.GAS_MONOXIDE,
                ProtectionClass.SAND};
        com.fireflytech.core.api.hazard.ProtectionRegistry.register(set.helmet().get(), classes);
    }

    // --- treatment / measurement ---
    public static final RegistryObject<Item> RADAWAY = ITEMS.register("radaway", () -> new RadAwayItem(140));
    public static final RegistryObject<Item> RADAWAY_STRONG =
        ITEMS.register("radaway_strong", () -> new RadAwayItem(350));
    public static final RegistryObject<Item> RADAWAY_FLUSH =
        ITEMS.register("radaway_flush", () -> new RadAwayItem(500));
    public static final RegistryObject<Item> PILL_IODINE = ITEMS.register("pill_iodine", IodinePillItem::new);
    public static final RegistryObject<Item> RADX = ITEMS.register("radx", RadXItem::new);
    public static final RegistryObject<Item> DOSIMETER = ITEMS.register("dosimeter", DosimeterItem::new);
    public static final RegistryObject<Item> POLLUTION_DETECTOR =
        ITEMS.register("pollution_detector", PollutionDetectorItem::new);

    // --- fallout aftermath items (old ModItems.fallout / ModItems.cap_rad) -----
    /** Old {@code ModItems.fallout}: the item dropped by a broken fallout block. */
    public static final RegistryObject<Item> ITEM_FALLOUT =
        ITEMS.register("item_fallout", () -> new Item(basic()));
    /** Old {@code ModItems.cap_rad}: the glowing one's drop (also the old rad-bottle cap). */
    public static final RegistryObject<Item> CAP_RAD = ITEMS.register("cap_rad", () -> new Item(basic()));
    /** Old {@code ModItems.coin_token}: vending machine currency. */
    public static final RegistryObject<Item> COIN_TOKEN =
        ITEMS.register("coin_token", () -> new Item(basic()));

    private static RegistryObject<Item> armor(String name, ArmorMaterial material, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new ArmorItem(material, type, new Item.Properties()));
    }

    private static RegistryObject<BlockItem> blockItem(String name,
                                                       RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), basic()));
    }

    private static RegistryObject<Item> rod(String name, int maxLife, int heat, boolean breeding,
                                            boolean depleted) {
        return ITEMS.register(name, () -> new ZirnoxRodItem(
            new Item.Properties().stacksTo(1), maxLife, heat, breeding, depleted));
    }

    // --- ecology registration batch 851 -------------------------------------------------
    // Block items first, then the ecology-only items. Behavior and recipes arrive with the
    // ecology line batches; these entries exist so the content is registered and visible.
    public static final RegistryObject<BlockItem> DIRT_DEAD =
        blockItem("dirt_dead", ModBlocks.DIRT_DEAD);
    public static final RegistryObject<BlockItem> DIRT_OILY =
        blockItem("dirt_oily", ModBlocks.DIRT_OILY);
    public static final RegistryObject<BlockItem> PLANT_DEAD =
        blockItem("plant_dead", ModBlocks.PLANT_DEAD);
    public static final RegistryObject<BlockItem> PLANT_FLOWER =
        blockItem("plant_flower", ModBlocks.PLANT_FLOWER);
    public static final RegistryObject<BlockItem> PLANT_TALL =
        blockItem("plant_tall", ModBlocks.PLANT_TALL);
    public static final RegistryObject<BlockItem> PLANT_REEDS =
        blockItem("plant_reeds", ModBlocks.PLANT_REEDS);

    public static final RegistryObject<BlockItem> SCORCHED_AMETHYST_BLOCK =
        blockItem("scorched_amethyst_block", ModBlocks.SCORCHED_AMETHYST_BLOCK);
    public static final RegistryObject<BlockItem> WASTE_AMETHYST_BLOCK =
        blockItem("waste_amethyst_block", ModBlocks.WASTE_AMETHYST_BLOCK);
    public static final RegistryObject<BlockItem> RADIANT_AMETHYST_BLOCK =
        blockItem("radiant_amethyst_block", ModBlocks.RADIANT_AMETHYST_BLOCK);
    public static final RegistryObject<BlockItem> BUDDING_WASTE_AMETHYST =
        blockItem("budding_waste_amethyst", ModBlocks.BUDDING_WASTE_AMETHYST);
    public static final RegistryObject<BlockItem> BUDDING_RADIANT_AMETHYST =
        blockItem("budding_radiant_amethyst", ModBlocks.BUDDING_RADIANT_AMETHYST);
    public static final RegistryObject<BlockItem> WASTE_AMETHYST_CLUSTER =
        blockItem("waste_amethyst_cluster", ModBlocks.WASTE_AMETHYST_CLUSTER);
    public static final RegistryObject<BlockItem> RADIANT_AMETHYST_CLUSTER =
        blockItem("radiant_amethyst_cluster", ModBlocks.RADIANT_AMETHYST_CLUSTER);
    public static final RegistryObject<Item> RADIANT_AMETHYST_SHARD =
        ITEMS.register("radiant_amethyst_shard", () -> new Item(basic()));
    public static final RegistryObject<Item> WASTE_AMETHYST_SHARD =
        ITEMS.register("waste_amethyst_shard", () -> new Item(basic()));
    public static final RegistryObject<Item> RADIANT_LENS =
        ITEMS.register("radiant_lens", () -> new Item(basic()));
    public static final RegistryObject<Item> RESONANCE_CRYSTAL =
        ITEMS.register("resonance_crystal", () -> new Item(basic()));

    public static final RegistryObject<BlockItem> SCORCHED_CALCITE =
        blockItem("scorched_calcite", ModBlocks.SCORCHED_CALCITE);
    public static final RegistryObject<BlockItem> WASTE_CALCITE =
        blockItem("waste_calcite", ModBlocks.WASTE_CALCITE);
    public static final RegistryObject<BlockItem> SCORCHED_LIMESTONE =
        blockItem("scorched_limestone", ModBlocks.SCORCHED_LIMESTONE);
    public static final RegistryObject<BlockItem> WASTE_LIMESTONE =
        blockItem("waste_limestone", ModBlocks.WASTE_LIMESTONE);

    public static final RegistryObject<BlockItem> IRRADIATED_SCULK =
        blockItem("irradiated_sculk", ModBlocks.IRRADIATED_SCULK);
    public static final RegistryObject<BlockItem> IRRADIATED_SCULK_VEIN =
        blockItem("irradiated_sculk_vein", ModBlocks.IRRADIATED_SCULK_VEIN);
    public static final RegistryObject<BlockItem> IRRADIATED_SCULK_CATALYST =
        blockItem("irradiated_sculk_catalyst", ModBlocks.IRRADIATED_SCULK_CATALYST);
    public static final RegistryObject<Item> RESONANT_SCULK_CELL =
        ITEMS.register("resonant_sculk_cell", () -> new Item(basic()));
    public static final RegistryObject<Item> SCULK_FILTER =
        ITEMS.register("sculk_filter", () -> new Item(basic()));

    public static final RegistryObject<Item> PLANT_TOBACCO =
        ITEMS.register("plant_tobacco", () -> new Item(basic()));
    public static final RegistryObject<Item> PLANT_ROPE =
        ITEMS.register("plant_rope", () -> new Item(basic()));
    public static final RegistryObject<Item> PLANT_MUSTARDWILLOW =
        ITEMS.register("plant_mustardwillow", () -> new Item(basic()));

    // --- 852 art/food pass: molten crystal/sculk and giant produce ------------------------
    public static final RegistryObject<BlockItem> MOLTEN_AMETHYST =
        blockItem("molten_amethyst", ModBlocks.MOLTEN_AMETHYST);
    public static final RegistryObject<BlockItem> MOLTEN_SCULK =
        blockItem("molten_sculk", ModBlocks.MOLTEN_SCULK);

    public static final RegistryObject<BlockItem> GIANT_APPLE =
        blockItem("giant_apple", ModBlocks.GIANT_APPLE);
    public static final RegistryObject<BlockItem> GIANT_APPLE_SCHRABIDIUM =
        blockItem("giant_apple_schrabidium", ModBlocks.GIANT_APPLE_SCHRABIDIUM);
    public static final RegistryObject<BlockItem> GOLDEN_MELON =
        blockItem("golden_melon", ModBlocks.GOLDEN_MELON);
    public static final RegistryObject<BlockItem> WILDFIRE_MELON =
        blockItem("wildfire_melon", ModBlocks.WILDFIRE_MELON);
    public static final RegistryObject<BlockItem> GIANT_MELON_SCHRABIDIUM =
        blockItem("giant_melon_schrabidium", ModBlocks.GIANT_MELON_SCHRABIDIUM);

    public static final RegistryObject<Item> APPLE_WILDFIRE =
        ITEMS.register("apple_wildfire", () -> new Item(food(6, 0.8F)));
    public static final RegistryObject<Item> MELON_GOLDEN =
        ITEMS.register("melon_golden", () -> new Item(food(6, 0.8F)));
    public static final RegistryObject<Item> MELON_WILDFIRE =
        ITEMS.register("melon_wildfire", () -> new Item(food(6, 0.8F)));
    public static final RegistryObject<Item> MELON_SCHRABIDIUM =
        ITEMS.register("melon_schrabidium", () -> new Item(food(8, 1.0F)));
    public static final RegistryObject<Item> MELON_SCHRABIDIUM_INGOT =
        ITEMS.register("melon_schrabidium_ingot", () -> new Item(food(10, 1.2F)));
    public static final RegistryObject<Item> MELON_SCHRABIDIUM_BLOCK =
        ITEMS.register("melon_schrabidium_block", () -> new Item(food(20, 2.0F)));

    // --- 853 animal/plant pass -----------------------------------------------------------
    public static final RegistryObject<BlockItem> IRRADIATED_BAMBOO =
        blockItem("irradiated_bamboo", ModBlocks.IRRADIATED_BAMBOO);
    public static final RegistryObject<BlockItem> IRRADIATED_KELP =
        blockItem("irradiated_kelp", ModBlocks.IRRADIATED_KELP);
    public static final RegistryObject<BlockItem> GIANT_PUMPKIN =
        blockItem("giant_pumpkin", ModBlocks.GIANT_PUMPKIN);
    public static final RegistryObject<BlockItem> GIANT_CARVED_PUMPKIN =
        blockItem("giant_carved_pumpkin", ModBlocks.GIANT_CARVED_PUMPKIN);
    public static final RegistryObject<BlockItem> SA_FLAME =
        blockItem("sa_flame", ModBlocks.SA_FLAME);
    public static final RegistryObject<BlockItem> EXPLOSION_CAKE =
        blockItem("explosion_cake", ModBlocks.EXPLOSION_CAKE);

    /** SA328 egg: an epic crafting/collector item in the old balefire-egg style. */
    public static final RegistryObject<Item> EGG_SA328 =
        ITEMS.register("egg_sa328", () -> new Item(single().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> WILDFIRE_CHICKEN_SPAWN_EGG =
        ITEMS.register("wildfire_chicken_spawn_egg", () -> new ForgeSpawnEggItem(
            ModEntities.WILDFIRE_CHICKEN, 0x3F6B1A, 0x9BE04A, basic()));
    public static final RegistryObject<Item> WILDFIRE_PHANTOM_SPAWN_EGG =
        ITEMS.register("wildfire_phantom_spawn_egg", () -> new ForgeSpawnEggItem(
            ModEntities.WILDFIRE_PHANTOM, 0x2F4A1A, 0x9BE04A, basic()));
    public static final RegistryObject<Item> SA328_CHICKEN_SPAWN_EGG =
        ITEMS.register("sa328_chicken_spawn_egg", () -> new ForgeSpawnEggItem(
            ModEntities.SA328_CHICKEN, 0x1B4F7A, 0x4AC8E0, basic()));
    public static final RegistryObject<Item> SA328_PHANTOM_SPAWN_EGG =
        ITEMS.register("sa328_phantom_spawn_egg", () -> new ForgeSpawnEggItem(
            ModEntities.SA328_PHANTOM, 0x1B3A5A, 0x4AC8E0, basic()));
    public static final RegistryObject<Item> NUCLEAR_CREEPER_SPAWN_EGG =
        ITEMS.register("nuclear_creeper_spawn_egg", () -> new ForgeSpawnEggItem(
            ModEntities.NUCLEAR_CREEPER, 0x2E6B2E, 0x101010, basic()));
    public static final RegistryObject<Item> GLOWING_ONE_SPAWN_EGG =
        ITEMS.register("glowing_one_spawn_egg", () -> new ForgeSpawnEggItem(
            ModEntities.GLOWING_ONE, 0x3A7A2A, 0x9BFF4A, basic()));

    // --- permafrost tree block items ------------------------------------------------------
    public static final Map<String, RegistryObject<BlockItem>> FROZEN_LOG_ITEMS =
        new LinkedHashMap<>();
    public static final Map<String, RegistryObject<BlockItem>> FROZEN_LEAVES_ITEMS =
        new LinkedHashMap<>();
    public static final Map<String, RegistryObject<BlockItem>> FROZEN_PLANKS_ITEMS =
        new LinkedHashMap<>();

    static {
        for (String species : ModBlocks.FROZEN_SPECIES) {
            FROZEN_LOG_ITEMS.put(species, blockItem("frozen_" + species + "_log",
                ModBlocks.FROZEN_LOGS.get(species)));
            FROZEN_LEAVES_ITEMS.put(species, blockItem("frozen_" + species + "_leaves",
                ModBlocks.FROZEN_LEAVES.get(species)));
            FROZEN_PLANKS_ITEMS.put(species, blockItem("frozen_" + species + "_planks",
                ModBlocks.FROZEN_PLANKS_BY_SPECIES.get(species)));
        }
    }

    private ModItems() {}

    public static void register(IEventBus bus) {
        LegacyNukePlaceholders.registerBlocks();
        LegacyNukePlaceholders.registerItems();
        ITEMS.register(bus);
    }
}
