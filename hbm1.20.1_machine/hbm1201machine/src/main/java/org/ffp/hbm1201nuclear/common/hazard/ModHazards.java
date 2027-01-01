package org.ffp.hbm1201nuclear.common.hazard;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.api.hazard.HazardData;
import com.fireflytech.core.api.hazard.HazardEntry;
import com.fireflytech.core.api.hazard.HazardRegistry;
import com.fireflytech.core.api.hazard.HazardType;
import com.fireflytech.core.api.hazard.HazmatRegistry;
import com.fireflytech.core.api.hazard.ProtectionClass;
import com.fireflytech.core.api.hazard.ProtectionRegistry;
import org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod;
import org.ffp.hbm1201machine.common.missile.MissileItems;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.item.ZirnoxRodItem;

/**
 * First slice of the old {@code com.hbm.hazard.HazardRegistry} table, keyed by the {@code forge:}
 * item tags the resource generator writes.
 *
 * <p>Old ore-dictionary keys map 1:1 onto tags, and the old shape multipliers are preserved:
 * nugget 0.1, ingot 1, dust 3, dustTiny 0.3, block 10, gem 1, plate 1, ore 1. Element values are
 * the old constants ({@code u = 0.35}, {@code pu = 7.5}, ...), so a held uranium ingot still
 * reads 0.35 RAD/s.</p>
 *
 * <p>Every radiation tag carries mutex bit 1, exactly like the old {@code registerHazards}: two
 * matching shapes (an alias pair) never stack their levels.</p>
 */
public final class ModHazards {

    // Old shape multipliers (HazardRegistry.nugget/ingot/powder/...).
    private static final float NUGGET = 0.1F;
    private static final float INGOT = 1.0F;
    private static final float DUST = 3.0F;
    private static final float DUST_TINY = 0.3F;
    private static final float BLOCK = 10.0F;
    private static final float GEM = 1.0F;
    private static final float PLATE = 1.0F;
    private static final float ORE = 1.0F;

    private static final int RAD_MUTEX = 0b1;

    private ModHazards() {}

    public static void register() {
        // --- explosives (old vanilla registrations) ---
        HazardRegistry.register(Items.TNT, HazardType.EXPLOSIVE, 4.0F);
        HazardRegistry.register(Items.GUNPOWDER, HazardType.EXPLOSIVE, 1.0F);

        // --- Little Boy components (old HazardRegistry lines 495/498/499) ---
        HazardRegistry.register(ModItems.BOY_PROPELLANT.get(), HazardType.EXPLOSIVE, 2.0F);
        HazardRegistry.register(ModItems.BOY_TARGET.get(), HazardType.RADIATION, 0.7F);
        HazardRegistry.register(ModItems.BOY_BULLET.get(), HazardType.RADIATION, 0.35F);

        // --- Tsar Bomba cores (old HazardRegistry lines 500/502: pu239 * nugget * 10 / 15) ---
        HazardRegistry.register(ModItems.MAN_CORE.get(), HazardType.RADIATION, 5.0F);
        HazardRegistry.register(ModItems.TSAR_CORE.get(), HazardType.RADIATION, 7.5F);

        // --- vitrified nuclear waste (old HazardRegistry lines 213-217: 7.5 * shape) ---
        HazardRegistry.register(
            org.ffp.hbm1201machine.common.init.ModItems.NUCLEAR_WASTE_VITRIFIED.get(),
            HazardType.RADIATION, 7.5F);
        HazardRegistry.register(
            org.ffp.hbm1201machine.common.init.ModItems.NUCLEAR_WASTE_VITRIFIED_TINY.get(),
            HazardType.RADIATION, 0.75F);
        Item vitrifiedBlock = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation("hbm1201resource", "block_waste_vitrified"));
        if (vitrifiedBlock != null) {
            HazardRegistry.register(vitrifiedBlock, HazardType.RADIATION, 75.0F);
        }

        // --- balefire solid fuels (old HazardRegistry lines 193-195) ---
        HazardRegistry.register(MissileItems.SOLID_FUEL_BF.get(), HazardType.RADIATION, 1000.0F);
        HazardRegistry.register(MissileItems.SOLID_FUEL_PRESTO_BF.get(),
            HazardType.RADIATION, 2000.0F);
        HazardRegistry.register(MissileItems.SOLID_FUEL_PRESTO_TRIPLET_BF.get(),
            HazardType.RADIATION, 6000.0F);

        // --- coal / asbestos dust ---
        coalDust("coal");
        coalDust("lignite");
        HazardRegistry.register(tag("dusts/coltan_ore"), HazardData.of(HazardType.ASBESTOS, 3.0F));

        // --- hydroactive / hot metals ---
        hazardous("sodium", 1.0F, 0.0F);
        hazardous("lithium", 1.0F, 0.0F);
        hazardous("strontium", 1.0F, 1.0F);
        HazardRegistry.register(tag("dusts/caesium"), HazardData.of()
            .add(HazardType.HYDROACTIVE, 1.0F)
            .add(HazardType.HOT, DUST));
        HazardRegistry.register(tag("ingots/caesium"), HazardData.of()
            .add(HazardType.HYDROACTIVE, 1.0F)
            .add(HazardType.HOT, INGOT));
        HazardRegistry.register(tag("nuggets/caesium"), HazardData.of()
            .add(HazardType.HYDROACTIVE, 1.0F)
            .add(HazardType.HOT, NUGGET));

        // --- actinides and activation products (old HazardRegistry constants) ---
        radioactive("uranium", 0.35F);
        radioactive("u233", 5.0F);
        radioactive("u235", 1.0F);
        radioactive("u238", 0.25F);
        radioactive("th232", 0.1F);
        radioactive("thorium", 0.1F);
        radioactive("plutonium", 7.5F);
        radioactive("pu_mix", 6.25F);
        radioactive("pu238", 10.0F, 3.0F);
        radioactive("pu239", 5.0F);
        radioactive("pu240", 7.5F);
        radioactive("pu241", 25.0F);
        radioactive("am241", 8.5F);
        radioactive("am242", 9.5F);
        radioactive("am_mix", 9.0F);
        radioactive("neptunium", 2.5F);
        radioactive("polonium", 75.0F, 3.0F);
        radioactive("technetium", 2.75F);
        radioactive("ra226", 7.5F);
        radioactive("actinium", 30.0F);
        radioactive("co60", 30.0F, 1.0F);
        radioactive("sr90", 15.0F);
        radioactive("pb209", 10_000.0F);
        radioactive("au198", 500.0F);
        radioactive("schrabidium", 15.0F);
        radioactive("schraranium", 1.5F);
        radioactive("gh336", 5.0F);
        radioactive("mud", 1.0F);

        // --- fuel compounds (old uf / thf / puf / amf / npf / saf / mox / hes / les) ---
        radioactive("uranium_fuel", 0.5F);
        radioactive("thorium_fuel", 1.75F);
        radioactive("plutonium_fuel", 4.25F);
        radioactive("americium_fuel", 4.75F);
        radioactive("neptunium_fuel", 1.5F);
        radioactive("schrabidium_fuel", 5.85F);
        radioactive("mox_fuel", 2.5F);
        radioactive("hes", 5.85F);
        radioactive("les", 5.85F);

        // --- old blacklist: uranium and thorium ores do not irradiate ---
        HazardRegistry.blacklist(tag("ores/uranium"));
        HazardRegistry.blacklist(tag("ores/thorium"));

        registerRbmkRods();
        registerZirnoxRods();
        registerZirnoxDebris();
        registerHazmatArmor();
        registerProtectionItems();
    }

    /**
     * Old {@code ArmorUtil.register}: per-item protection classes. Gas masks and the liquidator hood
     * also take a filter, whose classes are added by {@code ProtectionRegistry} minus the mask's
     * blacklist.
     */
    private static void registerProtectionItems() {
        ProtectionRegistry.register(ModItems.GAS_MASK.get(),
            ProtectionClass.SAND, ProtectionClass.LIGHT);
        ProtectionRegistry.register(ModItems.GAS_MASK_M65.get(), ProtectionClass.SAND);
        // gas_mask_mono has no classes of its own; it only passes the filter through.

        ProtectionRegistry.register(ModItems.MASK_RAG.get(), ProtectionClass.PARTICLE_COARSE);
        ProtectionRegistry.register(ModItems.MASK_PISS.get(),
            ProtectionClass.PARTICLE_COARSE, ProtectionClass.GAS_LUNG);

        ProtectionRegistry.register(ModItems.GOGGLES.get(),
            ProtectionClass.LIGHT, ProtectionClass.SAND);
        ProtectionRegistry.register(ModItems.ASHGLASSES.get(),
            ProtectionClass.LIGHT, ProtectionClass.SAND);

        ProtectionRegistry.register(ModItems.ASBESTOS_SET.helmet().get(),
            ProtectionClass.SAND, ProtectionClass.LIGHT);
        ProtectionRegistry.register(ModItems.LIQUIDATOR_HELMET.get(),
            ProtectionClass.LIGHT, ProtectionClass.SAND);

        ProtectionRegistry.register(ModItems.SCHRABIDIUM_SET.helmet().get(),
            ProtectionClass.values());
        ProtectionRegistry.register(ModItems.EUPHEMIUM_SET.helmet().get(),
            ProtectionClass.values());

        ProtectionRegistry.register(ModItems.GAS_MASK_FILTER.get(),
            ProtectionClass.PARTICLE_COARSE, ProtectionClass.PARTICLE_FINE,
            ProtectionClass.GAS_LUNG, ProtectionClass.GAS_BLISTERING,
            ProtectionClass.BACTERIA);
        ProtectionRegistry.register(ModItems.GAS_MASK_FILTER_MONO.get(),
            ProtectionClass.PARTICLE_COARSE, ProtectionClass.GAS_MONOXIDE);
        ProtectionRegistry.register(ModItems.GAS_MASK_FILTER_COMBO.get(),
            ProtectionClass.PARTICLE_COARSE, ProtectionClass.PARTICLE_FINE,
            ProtectionClass.GAS_LUNG, ProtectionClass.GAS_BLISTERING,
            ProtectionClass.BACTERIA, ProtectionClass.GAS_MONOXIDE);
        ProtectionRegistry.register(ModItems.GAS_MASK_FILTER_RAG.get(),
            ProtectionClass.PARTICLE_COARSE);
        ProtectionRegistry.register(ModItems.GAS_MASK_FILTER_PISS.get(),
            ProtectionClass.PARTICLE_COARSE, ProtectionClass.GAS_LUNG);
    }

    /**
     * Old {@code HazmatRegistry.initDefault}: the suit's overall coefficient is multiplied by the
     * per-slot weights (helmet 0.2, chest 0.4, legs 0.3, boots 0.1), and the four piece values add
     * up to the full coefficient.
     */
    private static void registerHazmatArmor() {
        hazmatSet(0.6D, ModItems.HAZMAT_HELMET, ModItems.HAZMAT_PLATE,
            ModItems.HAZMAT_LEGS, ModItems.HAZMAT_BOOTS);
        hazmatSet(1.0D, ModItems.HAZMAT_HELMET_RED, ModItems.HAZMAT_PLATE_RED,
            ModItems.HAZMAT_LEGS_RED, ModItems.HAZMAT_BOOTS_RED);
        hazmatSet(2.0D, ModItems.HAZMAT_HELMET_GREY, ModItems.HAZMAT_PLATE_GREY,
            ModItems.HAZMAT_LEGS_GREY, ModItems.HAZMAT_BOOTS_GREY);
        hazmatSet(1.7D, ModItems.HAZMAT_PAA_HELMET, ModItems.HAZMAT_PAA_PLATE,
            ModItems.HAZMAT_PAA_LEGS, ModItems.HAZMAT_PAA_BOOTS);

        // Old ArmorUtil.register: the suits only carry sand/light in the protection taxonomy.
        // They do not stop gases or fine particles — that needs a gas mask + filter (not ported yet).
        ProtectionRegistry.register(ModItems.HAZMAT_HELMET.get(), ProtectionClass.SAND);
        ProtectionRegistry.register(ModItems.HAZMAT_HELMET_RED.get(), ProtectionClass.SAND);
        ProtectionRegistry.register(ModItems.HAZMAT_HELMET_GREY.get(), ProtectionClass.SAND);
        ProtectionRegistry.register(ModItems.HAZMAT_PAA_HELMET.get(),
            ProtectionClass.LIGHT, ProtectionClass.SAND);
    }

    private static void hazmatSet(double coefficient, RegistryObject<Item> helmet,
                                  RegistryObject<Item> chest, RegistryObject<Item> legs,
                                  RegistryObject<Item> boots) {
        HazmatRegistry.register(helmet.get(), coefficient * HazmatRegistry.HELMET);
        HazmatRegistry.register(chest.get(), coefficient * HazmatRegistry.CHEST);
        HazmatRegistry.register(legs.get(), coefficient * HazmatRegistry.LEGS);
        HazmatRegistry.register(boots.get(), coefficient * HazmatRegistry.BOOTS);
    }

    /** Old {@code HazardSystem.register} entries for the six meltdown debris items. */
    private static void registerZirnoxDebris() {
        HazardRegistry.register(ModItems.DEBRIS_METAL.get(),
            HazardData.of(HazardType.RADIATION, 5.0F));
        HazardRegistry.register(ModItems.DEBRIS_ELEMENT.get(),
            HazardData.of(HazardType.RADIATION, 100.0F));
        HazardRegistry.register(ModItems.DEBRIS_SHRAPNEL.get(),
            HazardData.of(HazardType.RADIATION, 2.5F));
        HazardRegistry.register(ModItems.DEBRIS_GRAPHITE.get(), HazardData.of()
            .add(HazardType.RADIATION, 70.0F)
            .add(HazardType.HOT, 5.0F));
        HazardRegistry.register(ModItems.DEBRIS_CONCRETE.get(),
            HazardData.of(HazardType.RADIATION, 30.0F));
        HazardRegistry.register(ModItems.DEBRIS_EXCHANGER.get(),
            HazardData.of(HazardType.RADIATION, 25.0F));
    }

    /**
     * Old {@code HazardRegistry.registerRBMKRod} table: every RBMK rod is radioactive, and its
     * HOT level follows the hull temperature. Radiation climbs with depletion and adds
     * {@code xe135 * poisonLevel}; the old hot modifier maps 100°C..700°C to 0..60 fire seconds.
     *
     * <p>The base/target pairs below are the old constants with {@code rod_rbmk = 4}; the
     * differing target factors (20, 21.5, ... 100) are the old per-fuel waste multipliers.</p>
     */
    public static void registerRbmkRods() {
        // Base four live as explicit fields; the other 29 are in RBMK_FUEL_RODS.
        rbmkWasteRod(org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_UEU.get(),
            0.35F, 20.0F);
        rbmkWasteRod(org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_MEU.get(),
            0.5F, 21.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_heu233"), 5.0F, 31.0F);
        rbmkWasteRod(org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get(),
            1.0F, 30.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_uzh"), 0.125F, 20.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_thmeu"), 1.75F, 17.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_lep"), 4.25F, 25.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_mep"), 6.25F, 30.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_hep239"), 5.0F, 32.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_hep241"), 25.0F, 35.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_lea"), 4.75F, 26.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_mea"), 9.0F, 30.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_hea241"), 8.5F, 33.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_hea242"), 9.5F, 34.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_men"), 1.5F, 22.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_hen"), 2.5F, 30.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_mox"), 2.5F, 25.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_les"), 5.85F, 24.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_mes"), 5.85F, 30.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_hes"), 5.85F, 50.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_leaus"), 0.0F, 37.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_heaus"), 0.0F, 32.5F);

        // Neutron sources: low target, linear depletion (old fourth argument = linear).
        rbmkRod(org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_PO210BE.get(),
            225.0F * 4.0F, 225.0F * 4.0F * 0.1F, true);
        rbmkRod(rbmkExtra("rbmk_fuel_ra226be"), 22.5F * 4.0F, 22.5F * 4.0F * 0.4F, true);
        rbmkRod(rbmkExtra("rbmk_fuel_pu238be"), 30.0F * 4.0F,
            15.0F * 4.0F * 2.5F, false);

        // Antimatter / exotic rods with the old linear curves.
        rbmkRod(rbmkExtra("rbmk_fuel_balefire_gold"), 500.0F * 4.0F,
            300_000.0F * 4.0F * 0.5F, true);
        rbmkRod(rbmkExtra("rbmk_fuel_flashlead"), 10_000.0F * 1.25F * 4.0F,
            10_000.0F * 0.1F * 0.05F * 4.0F, true);
        rbmkRod(rbmkExtra("rbmk_fuel_balefire"), 300_000.0F * 4.0F,
            300_000.0F * 4.0F * 100.0F, true);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_zfb_bismuth"), 25.0F * 0.1F, 5.0F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_zfb_pu241"), 5.0F * 0.1F, 7.5F);
        rbmkWasteRod(rbmkExtra("rbmk_fuel_zfb_am_mix"), 25.0F * 0.1F, 10.0F);
        rbmkRod(rbmkExtra("rbmk_fuel_drx"), 300_000.0F * 4.0F,
            300_000.0F * 4.0F * 100.0F, true);
    }

    private static Item rbmkExtra(String path) {
        RegistryObject<ItemRbmkFuelRod> item =
            org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_RODS.get(path);
        return item == null ? null : item.get();
    }

    private static void rbmkWasteRod(Item item, float element, float wasteFactor) {
        rbmkRod(item, element * 4.0F, 15.0F * 4.0F * wasteFactor, false);
    }

    private static void rbmkRod(Item item, float base, float target, boolean linear) {
        if (item == null) return;
        HazardEntry radiation = HazardEntry.of(HazardType.RADIATION, base).withModifier(
            (stack, holder, level) -> {
                if (!(stack.getItem() instanceof ItemRbmkFuelRod)) return level;
                double enrichment = ItemRbmkFuelRod.getEnrichment(stack);
                double depletion = linear
                    ? 1.0D - enrichment : 1.0D - enrichment * enrichment;
                double xenon = ItemRbmkFuelRod.getPoison(stack) / 100.0D;
                return (float) (level + (target - level) * depletion
                    + 1_250.0D * xenon);
            });
        HazardEntry hot = HazardEntry.of(HazardType.HOT, 0.0F).withModifier(
            (stack, holder, level) -> {
                if (!(stack.getItem() instanceof ItemRbmkFuelRod)) return 0.0F;
                double heat = ItemRbmkFuelRod.getHullHeat(stack);
                return (float) Math.max(0.0D,
                    Math.min(Math.ceil((heat - 100.0D) / 10.0D), 60.0D));
            });
        HazardRegistry.register(item, HazardData.of().add(radiation).add(hot));
    }

    /**
     * ZIRNOX fuel rods: radiation starts at the fresh value and climbs to the depleted value as
     * the rod burns ({@code HazardModifierFuelRadiation} in the old mod: base + (target-base) *
     * depletion^0.4). Spent rods keep the target value as a fixed amount.
     */
    public static void registerZirnoxRods() {
        zirnoxFuel(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL, 0.35F, 172.5F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_URANIUM_FUEL, 0.5F, 150.0F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_TH232, 0.1F, 1.75F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_THORIUM_FUEL, 1.75F, 112.5F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_MOX_FUEL, 2.5F, 150.0F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_PLUTONIUM_FUEL, 4.25F, 187.5F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_U233_FUEL, 5.0F, 150.0F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_U235_FUEL, 1.0F, 165.0F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_LES_FUEL, 5.85F, 225.0F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_LITHIUM, 0.0F, 0.001F);
        zirnoxFuel(ModItems.ROD_ZIRNOX_ZFB_MOX, 2.5F, 75.0F);

        zirnoxSpent(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL_DEPLETED, 172.5F);
        zirnoxSpent(ModItems.ROD_ZIRNOX_URANIUM_FUEL_DEPLETED, 150.0F);
        zirnoxSpent(ModItems.ROD_ZIRNOX_THORIUM_FUEL_DEPLETED, 112.5F);
        zirnoxSpent(ModItems.ROD_ZIRNOX_MOX_FUEL_DEPLETED, 150.0F);
        zirnoxSpent(ModItems.ROD_ZIRNOX_PLUTONIUM_FUEL_DEPLETED, 187.5F);
        zirnoxSpent(ModItems.ROD_ZIRNOX_U233_FUEL_DEPLETED, 150.0F);
        zirnoxSpent(ModItems.ROD_ZIRNOX_U235_FUEL_DEPLETED, 165.0F);
        zirnoxSpent(ModItems.ROD_ZIRNOX_LES_FUEL_DEPLETED, 225.0F);
        zirnoxSpent(ModItems.ROD_ZIRNOX_ZFB_MOX_DEPLETED, 75.0F);
        zirnoxSpent(ModItems.ROD_ZIRNOX_TRITIUM, 0.001F);
    }

    private static void zirnoxFuel(RegistryObject<Item> rod, float base, float target) {
        HazardEntry entry = HazardEntry.of(HazardType.RADIATION, base).withModifier(
            (stack, holder, level) -> {
                double depletion = Math.pow(ZirnoxRodItem.depletion(stack), 0.4D);
                return (float) (level + (target - level) * depletion);
            });
        HazardRegistry.register(rod.get(), HazardData.of().add(entry));
    }

    private static void zirnoxSpent(RegistryObject<Item> rod, float radiation) {
        HazardRegistry.register(rod.get(), HazardType.RADIATION, radiation);
    }

    private static void coalDust(String material) {
        HazardRegistry.register(tag("dusts/" + material), HazardData.of(HazardType.COAL, DUST));
        HazardRegistry.register(tag("dusts/" + material + "_tiny"), HazardData.of(HazardType.COAL, DUST_TINY));
    }

    /** Nugget/ingot/dust/block hazard for a metal that reacts with water. */
    private static void hazardous(String material, float hydro, float hot) {
        HazardData nugget = HazardData.of(HazardType.HYDROACTIVE, hydro);
        HazardData ingot = HazardData.of(HazardType.HYDROACTIVE, hydro);
        HazardData dust = HazardData.of(HazardType.HYDROACTIVE, hydro);
        HazardData block = HazardData.of(HazardType.HYDROACTIVE, hydro);
        if (hot > 0.0F) {
            nugget.add(HazardType.HOT, hot);
            ingot.add(HazardType.HOT, hot);
            dust.add(HazardType.HOT, hot);
            block.add(HazardType.HOT, hot);
        }
        HazardRegistry.register(tag("nuggets/" + material), nugget);
        HazardRegistry.register(tag("ingots/" + material), ingot);
        HazardRegistry.register(tag("dusts/" + material), dust);
        HazardRegistry.register(tag("storage_blocks/" + material), block);
    }

    private static void radioactive(String material, float radiation) {
        radioactive(material, radiation, 0.0F);
    }

    /** Applies the old shape multipliers to every shape the material generator may have produced. */
    private static void radioactive(String material, float radiation, float hot) {
        radiationShape(material, "nuggets", NUGGET, radiation, hot);
        radiationShape(material, "ingots", INGOT, radiation, hot);
        radiationShape(material, "dusts", DUST, radiation, hot);
        radiationShape(material, "storage_blocks", BLOCK, radiation, hot);
        radiationShape(material, "gems", GEM, radiation, hot);
        radiationShape(material, "plates", PLATE, radiation, hot);
        radiationShape(material, "ores", ORE, radiation, hot);
    }

    private static void radiationShape(String material, String kind, float mult, float radiation, float hot) {
        HazardData data = HazardData.of(HazardType.RADIATION, radiation * mult).mutex(RAD_MUTEX);
        if (hot > 0.0F) data.add(HazardType.HOT, hot);
        HazardRegistry.register(tag(kind + "/" + material), data);
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }
}
