package org.ffp.hbm1201nuclear.common.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.common.config.FeatureConfig;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;

/** Creative tab registry for the nuclear module. */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Hbm1201nuclear.MODID);

    /** Old {@code NukeTab}: warheads and their components, separate from the reactor/radiation tab. */
    public static final RegistryObject<CreativeModeTab> NUKES = CREATIVE_MODE_TABS.register("nukes",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.hbm1201nuclear.nukes"))
            .icon(() -> new ItemStack(ModItems.NUKE_BOY.get()))
            .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                output.accept(ModItems.NUKE_GADGET.get());
                output.accept(ModItems.NUKE_BOY.get());
                output.accept(ModItems.NUKE_MAN.get());
                output.accept(ModItems.NUKE_MIKE.get());
                output.accept(ModItems.NUKE_TSAR.get());
                output.accept(ModItems.NUKE_FLEIJA.get());
                output.accept(ModItems.NUKE_SOLINIUM.get());
                output.accept(ModItems.NUKE_N2.get());
                output.accept(ModItems.NUKE_FSTBMB.get());
                output.accept(ModItems.NUKE_CUSTOM.get());
                output.accept(ModItems.BOMB_MULTI.get());
                output.accept(ModItems.NUKE_PROTOTYPE.get());
                output.accept(ModItems.CRASHED_BALEFIRE.get());
                output.accept(ModItems.CRASHED_BOMB_CONVENTIONAL.get());
                output.accept(ModItems.CRASHED_BOMB_NUKE.get());
                output.accept(ModItems.CRASHED_BOMB_SALTED.get());
                output.accept(ModItems.VOLCANO_CORE.get());
                output.accept(ModItems.VOLCANO_CORE_EXTINGUISHING.get());
                output.accept(ModItems.VOLCANO_CORE_GROWING.get());
                output.accept(ModItems.VOLCANO_CORE_GROWING_EXTINGUISHING.get());
                output.accept(ModItems.VOLCANO_CORE_SMOLDERING.get());
                output.accept(ModItems.ROD_EMPTY.get());
                output.accept(ModItems.ROD_DUAL_EMPTY.get());
                output.accept(ModItems.ROD_QUAD_EMPTY.get());
                output.accept(ModItems.ROD_QUAD_URANIUM.get());
                output.accept(ModItems.ROD_QUAD_LEAD.get());
                output.accept(ModItems.ROD_QUAD_NP237.get());
                output.accept(ModItems.THERM_EXO.get());
                output.accept(ModItems.THERM_ENDO.get());
                output.accept(ModItems.FLAME_WAR.get());
                output.accept(ModItems.FIREWORKS.get());
                output.accept(ModItems.BARREL_RED.get());
                output.accept(ModItems.BARREL_PINK.get());
                output.accept(ModItems.BARREL_YELLOW.get());
                output.accept(ModItems.BARREL_VITRIFIED.get());
                output.accept(ModItems.BARREL_LOX.get());
                output.accept(ModItems.BARREL_TAINT.get());
                output.accept(ModItems.NUCLEAR_BOMB.get());
                output.accept(ModItems.CUSTOM_TNT.get());
                output.accept(ModItems.CUSTOM_NUKE.get());
                output.accept(ModItems.CUSTOM_HYDRO.get());
                output.accept(ModItems.CUSTOM_AMAT.get());
                output.accept(ModItems.CUSTOM_DIRTY.get());
                output.accept(ModItems.CUSTOM_SCHRAB.get());
                output.accept(ModItems.CUSTOM_SOL.get());
                output.accept(ModItems.CUSTOM_EUPH.get());
                output.accept(ModItems.CUSTOM_FALL.get());
                output.accept(ModItems.BOY_SHIELDING.get());
                output.accept(ModItems.BOY_TARGET.get());
                output.accept(ModItems.BOY_BULLET.get());
                output.accept(ModItems.BOY_PROPELLANT.get());
                output.accept(ModItems.BOY_IGNITER.get());
                output.accept(ModItems.EXPLOSIVE_LENSES.get());
                output.accept(ModItems.EARLY_EXPLOSIVE_LENSES.get());
                output.accept(ModItems.GADGET_WIREING.get());
                output.accept(ModItems.GADGET_CORE.get());
                output.accept(ModItems.MAN_IGNITER.get());
                output.accept(ModItems.MAN_CORE.get());
                output.accept(ModItems.MIKE_CORE.get());
                output.accept(ModItems.MIKE_DEUT.get());
                output.accept(ModItems.MIKE_COOLING_UNIT.get());
                output.accept(ModItems.TSAR_CORE.get());
                output.accept(ModItems.FLEIJA_IGNITER.get());
                output.accept(ModItems.FLEIJA_PROPELLANT.get());
                output.accept(ModItems.FLEIJA_CORE.get());
                output.accept(ModItems.SOLINIUM_IGNITER.get());
                output.accept(ModItems.SOLINIUM_PROPELLANT.get());
                output.accept(ModItems.SOLINIUM_CORE.get());
                output.accept(ModItems.N2_CHARGE.get());
                output.accept(ModItems.EGG_BALEFIRE.get());
                output.accept(ModItems.EGG_BALEFIRE_SHARD.get());
                output.accept(ModItems.DEMON_CORE_OPEN.get());
                output.accept(ModItems.DEMON_CORE_CLOSED.get());
                output.accept(ModItems.SCHRABIDIUM_CLUSTER.get());
                output.accept(ModItems.EUPHEMIUM_CLUSTER.get());
                output.accept(ModItems.DETONATOR.get());
                output.accept(ModItems.DETONATOR_MULTI.get());
                output.accept(ModItems.DETONATOR_LASER.get());
                output.accept(ModItems.DETONATOR_DEADMAN.get());
                output.accept(ModItems.DETONATOR_DE.get());
                output.accept(ModItems.IGNITER.get());
                output.accept(ModItems.MINE_AP.get());
                output.accept(ModItems.MINE_HE.get());
                output.accept(ModItems.MINE_SHRAP.get());
                output.accept(ModItems.MINE_FAT.get());
                output.accept(ModItems.MINE_NAVAL.get());
                output.accept(ModItems.DET_CORD.get());
                output.accept(ModItems.DET_CHARGE.get());
                output.accept(ModItems.DET_NUKE.get());
                output.accept(ModItems.DET_MINER.get());
                output.accept(ModItems.DEFUSER.get());
                output.accept(ModItems.DEFUSER_DESH.get());
                output.accept(ModItems.GADGET_KIT.get());
                output.accept(ModItems.BOY_KIT.get());
                output.accept(ModItems.MAN_KIT.get());
                output.accept(ModItems.MIKE_KIT.get());
                output.accept(ModItems.TSAR_KIT.get());
                output.accept(ModItems.FLEIJA_KIT.get());
                output.accept(ModItems.SOLINIUM_KIT.get());
                output.accept(ModItems.MULTI_KIT.get());
                output.accept(ModItems.CUSTOM_KIT.get());
                output.accept(ModItems.PROTOTYPE_KIT.get());
                LegacyNukePlaceholders.addToTab(output);
            })
            .build());

    public static final RegistryObject<CreativeModeTab> NUCLEAR = CREATIVE_MODE_TABS.register("nuclear",
        () -> CreativeModeTab.builder()
            .title(Component.literal("HBM Nuclear"))
            .icon(() -> new ItemStack(ModItems.GEIGER_COUNTER.get()))
            .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                output.accept(ModItems.GEIGER_COUNTER.get());
                output.accept(ModItems.DECON.get());
                output.accept(ModItems.VENDING_MACHINE.get());
                output.accept(ModItems.FLOODLIGHT.get());
                output.accept(ModItems.PISTON_INSERTER.get());
                output.accept(ModItems.REFUELER.get());
                output.accept(ModItems.CARGO_ELEVATOR.get());
                ModItems.ANVILS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.COIN_TOKEN.get());
                output.accept(ModItems.NUCLEAR_CREEPER_SPAWN_EGG.get());
                output.accept(ModItems.GLOWING_ONE_SPAWN_EGG.get());
                output.accept(ModItems.ROD_ZIRNOX_EMPTY.get());
                output.accept(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get());
                output.accept(ModItems.ROD_ZIRNOX_URANIUM_FUEL.get());
                output.accept(ModItems.ROD_ZIRNOX_TH232.get());
                output.accept(ModItems.ROD_ZIRNOX_THORIUM_FUEL.get());
                output.accept(ModItems.ROD_ZIRNOX_MOX_FUEL.get());
                output.accept(ModItems.ROD_ZIRNOX_PLUTONIUM_FUEL.get());
                output.accept(ModItems.ROD_ZIRNOX_U233_FUEL.get());
                output.accept(ModItems.ROD_ZIRNOX_U235_FUEL.get());
                output.accept(ModItems.ROD_ZIRNOX_LES_FUEL.get());
                output.accept(ModItems.ROD_ZIRNOX_LITHIUM.get());
                output.accept(ModItems.ROD_ZIRNOX_ZFB_MOX.get());
                output.accept(ModItems.ROD_ZIRNOX_TRITIUM.get());
                output.accept(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL_DEPLETED.get());
                output.accept(ModItems.ROD_ZIRNOX_URANIUM_FUEL_DEPLETED.get());
                output.accept(ModItems.ROD_ZIRNOX_THORIUM_FUEL_DEPLETED.get());
                output.accept(ModItems.ROD_ZIRNOX_MOX_FUEL_DEPLETED.get());
                output.accept(ModItems.ROD_ZIRNOX_PLUTONIUM_FUEL_DEPLETED.get());
                output.accept(ModItems.ROD_ZIRNOX_U233_FUEL_DEPLETED.get());
                output.accept(ModItems.ROD_ZIRNOX_U235_FUEL_DEPLETED.get());
                output.accept(ModItems.ROD_ZIRNOX_LES_FUEL_DEPLETED.get());
                output.accept(ModItems.ROD_ZIRNOX_ZFB_MOX_DEPLETED.get());
                output.accept(ModItems.DEBRIS_METAL.get());
                output.accept(ModItems.DEBRIS_ELEMENT.get());
                output.accept(ModItems.DEBRIS_SHRAPNEL.get());
                output.accept(ModItems.DEBRIS_GRAPHITE.get());
                output.accept(ModItems.DEBRIS_FUEL.get());
                output.accept(ModItems.DEBRIS_CONCRETE.get());
                output.accept(ModItems.DEBRIS_EXCHANGER.get());
                output.accept(ModItems.RADAWAY.get());
                output.accept(ModItems.RADAWAY_STRONG.get());
                output.accept(ModItems.RADAWAY_FLUSH.get());
                output.accept(ModItems.PILL_IODINE.get());
                output.accept(ModItems.RADX.get());
                output.accept(ModItems.DOSIMETER.get());
                output.accept(ModItems.POLLUTION_DETECTOR.get());
                output.accept(ModItems.ITEM_FALLOUT.get());
                output.accept(ModItems.CAP_RAD.get());
                org.ffp.hbm1201machine.common.init.ModCreativeTabs.acceptNuclearItems(output);
            })
            .build());

    /** Dedicated armour tab: every ported suit, mask, filter and helmet in one place. */
    public static final RegistryObject<CreativeModeTab> ARMOR = CREATIVE_MODE_TABS.register("armor",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.hbm1201nuclear.armor"))
            .icon(() -> new ItemStack(ModItems.GAS_MASK.get()))
            .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                output.accept(ModItems.HAZMAT_HELMET.get());
                output.accept(ModItems.HAZMAT_PLATE.get());
                output.accept(ModItems.HAZMAT_LEGS.get());
                output.accept(ModItems.HAZMAT_BOOTS.get());
                output.accept(ModItems.HAZMAT_HELMET_RED.get());
                output.accept(ModItems.HAZMAT_PLATE_RED.get());
                output.accept(ModItems.HAZMAT_LEGS_RED.get());
                output.accept(ModItems.HAZMAT_BOOTS_RED.get());
                output.accept(ModItems.HAZMAT_HELMET_GREY.get());
                output.accept(ModItems.HAZMAT_PLATE_GREY.get());
                output.accept(ModItems.HAZMAT_LEGS_GREY.get());
                output.accept(ModItems.HAZMAT_BOOTS_GREY.get());
                output.accept(ModItems.HAZMAT_PAA_HELMET.get());
                output.accept(ModItems.HAZMAT_PAA_PLATE.get());
                output.accept(ModItems.HAZMAT_PAA_LEGS.get());
                output.accept(ModItems.HAZMAT_PAA_BOOTS.get());

                output.accept(ModItems.GAS_MASK.get());
                output.accept(ModItems.GAS_MASK_M65.get());
                output.accept(ModItems.GAS_MASK_MONO.get());
                output.accept(ModItems.MASK_RAG.get());
                output.accept(ModItems.MASK_PISS.get());
                output.accept(ModItems.GAS_MASK_FILTER.get());
                output.accept(ModItems.GAS_MASK_FILTER_MONO.get());
                output.accept(ModItems.GAS_MASK_FILTER_COMBO.get());
                output.accept(ModItems.GAS_MASK_FILTER_RAG.get());
                output.accept(ModItems.GAS_MASK_FILTER_PISS.get());
                output.accept(ModItems.GOGGLES.get());
                output.accept(ModItems.ASHGLASSES.get());
                output.accept(ModItems.LIQUIDATOR_HELMET.get());

                acceptSet(output, ModItems.STEEL_SET);
                acceptSet(output, ModItems.TITANIUM_SET);
                acceptSet(output, ModItems.ALLOY_SET);
                acceptSet(output, ModItems.SECURITY_SET);
                acceptSet(output, ModItems.COBALT_SET);
                acceptSet(output, ModItems.STARMETAL_SET);
                acceptSet(output, ModItems.ROBES_SET);
                acceptSet(output, ModItems.CMB_SET);
                acceptSet(output, ModItems.ASBESTOS_SET);
                acceptSet(output, ModItems.SCHRABIDIUM_SET);
                acceptSet(output, ModItems.EUPHEMIUM_SET);
                acceptSet(output, ModItems.DNT_SET);
                acceptSet(output, ModItems.PAA_SET);
                output.accept(ModItems.ZIRCONIUM_LEGS.get());

                acceptSet(output, ModItems.T51_SET);
                acceptSet(output, ModItems.HEV_SET);
                acceptSet(output, ModItems.RPA_SET);
                acceptSet(output, ModItems.NCRPA_SET);
                acceptSet(output, ModItems.AJR_SET);
                acceptSet(output, ModItems.AJRO_SET);
                acceptSet(output, ModItems.DNS_SET);
                acceptSet(output, ModItems.ENVSUIT_SET);
                acceptSet(output, ModItems.FAU_SET);

                acceptSet(output, ModItems.TAURUN_SET);
                acceptSet(output, ModItems.TRENCHMASTER_SET);
                acceptSet(output, ModItems.STEAMSUIT_SET);
                acceptSet(output, ModItems.DIESELSUIT_SET);

                acceptSet(output, ModItems.BJ_SET);
                output.accept(ModItems.BJ_PLATE_JETPACK.get());
                acceptSet(output, ModItems.BISMUTH_SET);
                output.accept(ModItems.JETPACK_FLY.get());
                output.accept(ModItems.JETPACK_VECTOR.get());
                output.accept(ModItems.JETPACK_BOOST.get());
                output.accept(ModItems.JETPACK_BREAK.get());

                output.accept(ModItems.NOSSY_HAT.get());
                output.accept(ModItems.NO9.get());
                output.accept(ModItems.JACKT.get());
                output.accept(ModItems.JACKT2.get());

                // Old armor table and its mod grid (batch B2d-1).
                output.accept(ModItems.ARMOR_TABLE.get());
                output.accept(ModItems.SERVO_SET.get());
                output.accept(ModItems.SERVO_SET_DESH.get());
                output.accept(ModItems.PADS_RUBBER.get());
                output.accept(ModItems.PADS_SLIME.get());
                output.accept(ModItems.PADS_STATIC.get());
                output.accept(ModItems.CLADDING_PAINT.get());
                output.accept(ModItems.CLADDING_RUBBER.get());
                output.accept(ModItems.CLADDING_LEAD.get());
                output.accept(ModItems.CLADDING_DESH.get());
                output.accept(ModItems.CLADDING_GHIORSIUM.get());
                output.accept(ModItems.CLADDING_IRON.get());
                output.accept(ModItems.CLADDING_OBSIDIAN.get());
                output.accept(ModItems.INSERT_KEVLAR.get());
                output.accept(ModItems.INSERT_SAPI.get());
                output.accept(ModItems.INSERT_ESAPI.get());
                output.accept(ModItems.INSERT_XSAPI.get());
                output.accept(ModItems.INSERT_STEEL.get());
                output.accept(ModItems.INSERT_DU.get());
                output.accept(ModItems.INSERT_POLONIUM.get());
                output.accept(ModItems.INSERT_GHIORSIUM.get());
                output.accept(ModItems.INSERT_ERA.get());
                output.accept(ModItems.INSERT_YHARONITE.get());
                output.accept(ModItems.INSERT_DOXIUM.get());
                output.accept(ModItems.ARMOR_POLISH.get());
                output.accept(ModItems.BANDAID.get());
                output.accept(ModItems.SERUM.get());
                output.accept(ModItems.QUARTZ_PLUTONIUM.get());
                output.accept(ModItems.MORNING_GLORY.get());
                output.accept(ModItems.INK.get());
                output.accept(ModItems.BATHWATER.get());
                output.accept(ModItems.BATHWATER_MK2.get());
                output.accept(ModItems.SPIDER_MILK.get());
                output.accept(ModItems.WD40.get());
                output.accept(ModItems.CARD_QOS.get());
                output.accept(ModItems.HEART_PIECE.get());
                output.accept(ModItems.HEART_CONTAINER.get());
                output.accept(ModItems.HEART_BOOSTER.get());
                output.accept(ModItems.HEART_FAB.get());
                output.accept(ModItems.BLACK_DIAMOND.get());
                output.accept(ModItems.LODESTONE.get());
                output.accept(ModItems.HORSESHOE_MAGNET.get());
                output.accept(ModItems.INDUSTRIAL_MAGNET.get());
                output.accept(ModItems.ARMOR_BATTERY.get());
                output.accept(ModItems.ARMOR_BATTERY_MK2.get());
                output.accept(ModItems.ARMOR_BATTERY_MK3.get());
                output.accept(ModItems.NIGHT_VISION.get());
                output.accept(ModItems.ATTACHMENT_MASK.get());
                output.accept(ModItems.ATTACHMENT_MASK_MONO.get());
                output.accept(ModItems.AUSTRALIUM_III.get());
                output.accept(ModItems.BOTTLED_CLOUD.get());
                output.accept(ModItems.MEDAL_LIQUIDATOR.get());
                output.accept(ModItems.SCRUMPY.get());
                output.accept(ModItems.WILD_P.get());
                output.accept(ModItems.SHACKLES.get());
                output.accept(ModItems.DEFUSER_GOLD.get());
            })
            .build());

    private static void acceptSet(CreativeModeTab.Output output, ModItems.ArmorSet set) {
        if (set.helmet() != null) output.accept(set.helmet().get());
        output.accept(set.chest().get());
        output.accept(set.legs().get());
        output.accept(set.boots().get());
    }

    /** Merged environmental tab: nuclear wasteland terrain + ecology/plants + gas/vent hazards. */
    public static final RegistryObject<CreativeModeTab> POLLUTION =
        CREATIVE_MODE_TABS.register("pollution",
            () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.hbm1201nuclear.pollution"))
                .icon(() -> new ItemStack(ModItems.SELLAFIELD_CORE.get()))
                .displayItems((params, rawOutput) -> {
                    CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                    output.accept(ModItems.SELLAFIELD_SLAKED.get());
                    output.accept(ModItems.SELLAFIELD_0.get());
                    output.accept(ModItems.SELLAFIELD_1.get());
                    output.accept(ModItems.SELLAFIELD_2.get());
                    output.accept(ModItems.SELLAFIELD_3.get());
                    output.accept(ModItems.SELLAFIELD_4.get());
                    output.accept(ModItems.SELLAFIELD_CORE.get());
                    output.accept(ModItems.SELLAFIELD_BEDROCK.get());
                    output.accept(ModItems.SCORCHED_DEEPSLATE.get());
                    output.accept(ModItems.WASTE_DEEPSLATE.get());
                    output.accept(ModItems.WASTE_TUFF.get());
                    output.accept(ModItems.TRINITITE_GLASS.get());
                    for (var item : ModItems.SELLAFIELD_ORE_ITEMS.values()) {
                        output.accept(item.get());
                    }
                    output.accept(ModItems.ORE_SELLAFIELD_URANIUM_SCORCHED.get());
                    output.accept(ModItems.BLOCK_CORIUM.get());
                    output.accept(ModItems.BLOCK_CORIUM_COBBLE.get());
                    output.accept(ModItems.WASTE_EARTH.get());
                    output.accept(ModItems.WASTE_MYCELIUM.get());
                    output.accept(ModItems.WASTE_LEAVES.get());
                    output.accept(ModItems.WASTE_LOG.get());
                    output.accept(ModItems.WASTE_PLANKS.get());
                    output.accept(ModItems.WASTE_TRINITITE.get());
                    output.accept(ModItems.WASTE_TRINITITE_RED.get());
                    output.accept(ModItems.BURNING_EARTH.get());
                    output.accept(ModItems.IMPACT_DIRT.get());
                    output.accept(ModItems.FROZEN_GRASS.get());
                    output.accept(ModItems.FROZEN_DIRT.get());
                    output.accept(ModItems.LEAVES_LAYER.get());
                    output.accept(ModItems.BLOCK_FALLOUT.get());
                    output.accept(ModItems.DIRT_DEAD.get());
                    output.accept(ModItems.DIRT_OILY.get());
                    output.accept(ModItems.PLANT_DEAD.get());
                    output.accept(ModItems.PLANT_FLOWER.get());
                    output.accept(ModItems.PLANT_TALL.get());
                    output.accept(ModItems.PLANT_REEDS.get());
                    output.accept(ModItems.PLANT_TOBACCO.get());
                    output.accept(ModItems.PLANT_ROPE.get());
                    output.accept(ModItems.PLANT_MUSTARDWILLOW.get());

                    output.accept(ModItems.SCORCHED_AMETHYST_BLOCK.get());
                    output.accept(ModItems.WASTE_AMETHYST_BLOCK.get());
                    output.accept(ModItems.RADIANT_AMETHYST_BLOCK.get());
                    output.accept(ModItems.BUDDING_WASTE_AMETHYST.get());
                    output.accept(ModItems.BUDDING_RADIANT_AMETHYST.get());
                    output.accept(ModItems.WASTE_AMETHYST_CLUSTER.get());
                    output.accept(ModItems.RADIANT_AMETHYST_CLUSTER.get());
                    output.accept(ModItems.RADIANT_AMETHYST_SHARD.get());
                    output.accept(ModItems.WASTE_AMETHYST_SHARD.get());
                    output.accept(ModItems.RADIANT_LENS.get());
                    output.accept(ModItems.RESONANCE_CRYSTAL.get());

                    output.accept(org.ffp.hbm1201resource.common.init.ModItems.LIMESTONE.get());
                    output.accept(ModItems.SCORCHED_CALCITE.get());
                    output.accept(ModItems.WASTE_CALCITE.get());
                    output.accept(ModItems.SCORCHED_LIMESTONE.get());
                    output.accept(ModItems.WASTE_LIMESTONE.get());

                    output.accept(ModItems.IRRADIATED_SCULK.get());
                    output.accept(ModItems.IRRADIATED_SCULK_VEIN.get());
                    output.accept(ModItems.IRRADIATED_SCULK_CATALYST.get());
                    output.accept(ModItems.RESONANT_SCULK_CELL.get());
                    output.accept(ModItems.SCULK_FILTER.get());

                    output.accept(ModItems.MOLTEN_AMETHYST.get());
                    output.accept(ModItems.MOLTEN_SCULK.get());
                    output.accept(ModItems.GIANT_APPLE.get());
                    output.accept(ModItems.GIANT_APPLE_SCHRABIDIUM.get());
                    output.accept(ModItems.GOLDEN_MELON.get());
                    output.accept(ModItems.WILDFIRE_MELON.get());
                    output.accept(ModItems.GIANT_MELON_SCHRABIDIUM.get());
                    output.accept(ModItems.APPLE_WILDFIRE.get());
                    output.accept(ModItems.MELON_GOLDEN.get());
                    output.accept(ModItems.MELON_WILDFIRE.get());
                    output.accept(ModItems.MELON_SCHRABIDIUM.get());
                    output.accept(ModItems.MELON_SCHRABIDIUM_INGOT.get());
                    output.accept(ModItems.MELON_SCHRABIDIUM_BLOCK.get());

                    output.accept(ModItems.IRRADIATED_BAMBOO.get());
                    output.accept(ModItems.IRRADIATED_KELP.get());
                    output.accept(ModItems.GIANT_PUMPKIN.get());
                    output.accept(ModItems.GIANT_CARVED_PUMPKIN.get());
                    output.accept(ModItems.SA_FLAME.get());
                    output.accept(ModItems.EXPLOSION_CAKE.get());
                    output.accept(ModItems.EGG_SA328.get());
                    // Old generic frozen wood, then the eight species variants.
                    output.accept(ModItems.FROZEN_LOG.get());
                    output.accept(ModItems.FROZEN_PLANKS.get());
                    ModItems.FROZEN_LOG_ITEMS.values().forEach(item -> output.accept(item.get()));
                    ModItems.FROZEN_LEAVES_ITEMS.values().forEach(item -> output.accept(item.get()));
                    ModItems.FROZEN_PLANKS_ITEMS.values().forEach(item -> output.accept(item.get()));
                    output.accept(ModItems.WILDFIRE_CHICKEN_SPAWN_EGG.get());
                    output.accept(ModItems.WILDFIRE_PHANTOM_SPAWN_EGG.get());
                    output.accept(ModItems.SA328_CHICKEN_SPAWN_EGG.get());
                    output.accept(ModItems.SA328_PHANTOM_SPAWN_EGG.get());
                    org.ffp.hbm1201machine.common.init.ModCreativeTabs.acceptEnvironmentItems(output);
                })
                .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus bus) {
        CREATIVE_MODE_TABS.register(bus);
    }
}
