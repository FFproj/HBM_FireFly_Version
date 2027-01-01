package org.ffp.hbm1201machine.common.init;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.config.FeatureConfig;

/** Creative tab registry for the machine module. */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Hbm1201machine.MODID);

    private static final java.util.Set<String> SPACE_MACHINES = java.util.Set.of(
        "soyuz_launcher", "soyuz_capsule", "struct_soyuz_core");

    public static final RegistryObject<CreativeModeTab> MACHINE = CREATIVE_MODE_TABS.register("machine",
        () -> CreativeModeTab.builder()
            .title(Component.literal("HBM Machine"))
            .icon(() -> new ItemStack(ModItems.GENERATOR.get()))
            .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                output.accept(ModItems.GUIDE_BOOK.get());
                output.accept(ModItems.GENERATOR.get());
                output.accept(ModItems.ELECTRIC_FURNACE.get());
                output.accept(ModItems.CABLE.get());
                output.accept(ModItems.CABLE_MV.get());
                output.accept(ModItems.CABLE_HV.get());
                output.accept(ModItems.CABLE_EV.get());
                output.accept(ModItems.CABLE_CLASSIC.get());
                for (int size = 0; size < 5; size++) {
                    output.accept(ModItems.CABLE_BOXES[size].get());
                }
                output.accept(ModItems.CRUSHER.get());
                output.accept(ModItems.FLUID_PIPE.get());
                for (int material = 0; material < 3; material++) {
                    for (int size = 0; size < 5; size++) {
                        output.accept(ModItems.BOX_DUCTS[material][size].get());
                    }
                }
                for (int size = 0; size < 5; size++) {
                    output.accept(ModItems.EXHAUST_DUCTS[size].get());
                }
                output.accept(ModItems.PIPE_ANCHOR.get());
                output.accept(ModItems.EXHAUST_PIPE_ANCHOR.get());
                output.accept(ModItems.GAUGE_DUCT.get());
                output.accept(ModItems.PAINTABLE_DUCT.get());
                output.accept(ModItems.GAUGE_CABLE.get());
                output.accept(ModItems.PAINTABLE_CABLE.get());
                output.accept(ModItems.FLOW_CONTROL_PUMP.get());
                output.accept(ModItems.ITEM_PIPE.get());
                output.accept(ModItems.ITEM_ENDPOINT.get());
                output.accept(ModItems.PRESS_PREHEATER.get());
                output.accept(ModItems.BATTERY.get());
                output.accept(ModItems.KEY.get());
                output.accept(ModItems.KEY_FAKE.get());
                output.accept(ModItems.KEY_RED.get());
                output.accept(ModItems.KEY_RED_CRACKED.get());
                output.accept(ModItems.KEY_KIT.get());
                output.accept(ModItems.PADLOCK.get());
                output.accept(ModItems.PADLOCK_RUSTY.get());
                output.accept(ModItems.PADLOCK_REINFORCED.get());
                output.accept(ModItems.PADLOCK_UNBREAKABLE.get());
                output.accept(ModItems.CRATE_CAN_ITEM.get());
                output.accept(ModItems.CRATE_JUNGLE_ITEM.get());
                output.accept(ModItems.CROWBAR.get());
                output.accept(ModItems.CONVEYOR.get());
                output.accept(ModItems.RADIO_TORCH_READER.get());
                output.accept(ModItems.RADIO_TORCH_CONTROLLER.get());
                output.accept(ModItems.RADIO_TORCH_SENDER.get());
                output.accept(ModItems.RADIO_TORCH_RECEIVER.get());
                output.accept(ModItems.RADIO_TORCH_COUNTER.get());
                output.accept(ModItems.RADIO_TORCH_LOGIC.get());
                output.accept(ModItems.RADIO_TELEX.get());
                output.accept(ModItems.RTTY_PAGER.get());
                output.accept(ModItems.RTTY_DESIGNATOR.get());
                for (RegistryObject<BlockItem> item : ModItems.MACHINES) {
                    if (SPACE_MACHINES.contains(item.getId().getPath())) continue;
                    if (FeatureConfig.isNuclearMachine(item.getId().getPath())) continue;
                    output.accept(item.get());
                }
                output.accept(ModItems.MASS_STORAGE_WOOD.get());
                output.accept(ModItems.MASS_STORAGE_IRON.get());
                output.accept(ModItems.MASS_STORAGE_STEEL.get());
                output.accept(ModItems.MASS_STORAGE_DESH.get());
                output.accept(com.fireflytech.core.common.init.ModItems.MACHINE_PART_ITEM.get());
            })
            .build());

    /** Decorative blocks/items get their own tab (doors, hatches, lights, concrete, steel, etc.). */
    public static final RegistryObject<CreativeModeTab> DECORATION = CREATIVE_MODE_TABS.register("decoration",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.hbm1201machine.decoration"))
            .icon(() -> new ItemStack(ModItems.BRICK_RED_ITEM.get()))
            .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                acceptDecorationItems(output);
            })
            .build());

    /** Called by the decoration tab. */
    public static void acceptDecorationItems(CreativeModeTab.Output output) {
                output.accept(ModItems.DOOR_METAL_ITEM.get());
                output.accept(ModItems.DOOR_OFFICE_ITEM.get());
                output.accept(ModItems.DOOR_BUNKER_ITEM.get());
                output.accept(ModItems.DOOR_RED_ITEM.get());
                ModItems.DECO_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.DECO_STONE_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.DECO_EXTRA_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.GLASS_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.DECO_COMPUTER_ITEM.get());
                output.accept(ModItems.TAPE_RECORDER_ITEM.get());
                ModItems.DECO_VARIANT_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.CONCRETE_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.CONCRETE_PILLAR_ITEM.get());
                ModItems.STEEL_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.BLOCK_FIBERGLASS_ITEM.get());
                output.accept(ModItems.DECO_ASBESTOS_ITEM.get());
                output.accept(ModItems.DECO_RBMK_ITEM.get());
                output.accept(ModItems.DECO_RBMK_SMOOTH_ITEM.get());
                output.accept(ModItems.TRAPDOOR_STEEL_ITEM.get());
                ModItems.CONCRETE_SLAB_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.CONCRETE_STAIR_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.CONCRETE_BRICK_SLAB_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.CONCRETE_BRICK_STAIR_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.COLORED_CONCRETE_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.COLORED_CONCRETE_EXT_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.PLATEMETAL_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.VINYL_TILE_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.BRICK_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.BRICK_RED_ITEM.get());
                ModItems.BRICK_SLAB_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.BRICK_STAIR_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.BRICK_FIRE_SLAB_ITEM.get());
                output.accept(ModItems.BRICK_FIRE_STAIRS_ITEM.get());
                ModItems.SCAFFOLD_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.STEEL_POLES_ITEM.get());
                ModItems.LIGHTSTONE_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LIGHTSTONE_SLAB_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LIGHTSTONE_STAIR_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.REINFORCED_GLASS_ITEM.get());
                output.accept(ModItems.REINFORCED_GLASS_PANE_ITEM.get());
                output.accept(ModItems.STEEL_GRATE_ITEM.get());
                output.accept(ModItems.STEEL_GRATE_WIDE_ITEM.get());
                ModItems.METEOR_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.METEOR_PILLAR_ITEM.get());
                output.accept(ModItems.METEOR_BATTERY_ITEM.get());
                output.accept(ModItems.FENCE_METAL_ITEM.get());
                output.accept(ModItems.BRICK_FORGOTTEN_ITEM.get());
                output.accept(ModItems.BRICK_FORGOTTEN_LOCK_ITEM.get());
                ModItems.SPOTLIGHT_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LADDER_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LARGE_DOOR_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LARGE_HATCH_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.SEAL_FRAME_ITEM.get());
                output.accept(ModItems.SEAL_CONTROLLER_ITEM.get());
                output.accept(ModItems.POLE_TOP_ITEM.get());
                output.accept(ModItems.LANTERN_ITEM.get());
    }

    /** Nuclear/fusion/particle/reactor content that used to live in the machine tab. */
    public static void acceptNuclearItems(CreativeModeTab.Output output) {
                output.accept(ModItems.PART_LITHIUM.get());
                output.accept(ModItems.PART_BERYLLIUM.get());
                output.accept(ModItems.PART_CARBON.get());
                output.accept(ModItems.PART_COPPER.get());
                output.accept(ModItems.PART_PLUTONIUM.get());
                output.accept(ModItems.PARTICLE_EMPTY.get());
                output.accept(ModItems.PARTICLE_HYDROGEN.get());
                output.accept(ModItems.PARTICLE_COPPER.get());
                output.accept(ModItems.PARTICLE_LEAD.get());
                output.accept(ModItems.PARTICLE_AMAT.get());
                output.accept(ModItems.PARTICLE_ASCHRAB.get());
                output.accept(ModItems.PARTICLE_HIGGS.get());
                output.accept(ModItems.PARTICLE_MUON.get());
                output.accept(ModItems.PARTICLE_TACHYON.get());
                output.accept(ModItems.PARTICLE_STRANGE.get());
                output.accept(ModItems.PARTICLE_DARK.get());
                output.accept(ModItems.PARTICLE_SPARKTICLE.get());
                output.accept(ModItems.PARTICLE_DIGAMMA.get());
                output.accept(ModItems.PARTICLE_LUTECE.get());
                output.accept(ModItems.PRIBRIS.get());
                output.accept(ModItems.PRIBRIS_BURNING.get());
                output.accept(ModItems.PRIBRIS_RADIATING.get());
                output.accept(ModItems.PRIBRIS_DIGAMMA.get());
                output.accept(ModItems.BLOCK_FOAM.get());
                output.accept(ModItems.FOAM_LAYER.get());
                output.accept(ModItems.SAND_BORON_LAYER.get());
                output.accept(ModItems.RBMK_FUEL_EMPTY.get());
                for (var pellet : ModItems.RBMK_PELLETS.values()) output.accept(pellet.get());
                for (var drive : ModItems.DRIVES.values()) output.accept(drive.get());
                for (var rod : ModItems.BREEDING_RODS.values()) output.accept(rod.get());
                output.accept(ModItems.REACTOR_SENSOR.get());
                output.accept(ModItems.FUSION_COMPONENT.get());
                output.accept(ModItems.FUSION_STRUCT.get());
                output.accept(ModItems.FUSION_KLYSTRON.get());
                output.accept(ModItems.FUSION_KLYSTRON_CREATIVE.get());
                output.accept(ModItems.FUSION_COLLECTOR.get());
                output.accept(ModItems.FUSION_COUPLER.get());
                output.accept(ModItems.FUSION_BREEDER.get());
                output.accept(ModItems.FUSION_BOILER.get());
                output.accept(ModItems.FUSION_MHDT.get());
                output.accept(ModItems.PA_SOURCE.get());
                output.accept(ModItems.PA_BEAMLINE.get());
                output.accept(ModItems.PA_RFC.get());
                output.accept(ModItems.PA_QUADRUPOLE.get());
                output.accept(ModItems.PA_DIPOLE.get());
                output.accept(ModItems.PA_DETECTOR.get());
                output.accept(ModItems.PA_COIL_GOLD.get());
                output.accept(ModItems.PA_COIL_NIOBIUM.get());
                output.accept(ModItems.PA_COIL_BSCCO.get());
                output.accept(ModItems.PA_COIL_CHLOROPHYTE.get());
                output.accept(ModItems.FUSION_CORE.get());
                output.accept(ModItems.FUSION_CORE_INFINITE.get());
                output.accept(ModItems.FUSION_SHIELD_TUNGSTEN.get());
                output.accept(ModItems.FUSION_SHIELD_DESH.get());
                output.accept(ModItems.FUSION_SHIELD_CHLOROPHYTE.get());
                output.accept(ModItems.FUSION_SHIELD_VAPORWAVE.get());
                output.accept(ModItems.WATZ_STRUCT.get());
                output.accept(ModItems.WATZ_ELEMENT.get());
                output.accept(ModItems.WATZ_COOLER.get());
                output.accept(ModItems.WATZ_END.get());
                output.accept(ModItems.WATZ_PUMP.get());
                for (var pellet : ModItems.WATZ_PELLETS.values()) output.accept(pellet.get());
                for (var pellet : ModItems.WATZ_PELLETS_DEPLETED.values()) {
                    output.accept(pellet.get());
                }
                output.accept(ModItems.UF6_TANK.get());
                output.accept(ModItems.PUF6_TANK.get());
                output.accept(ModItems.RBMK_BLANK.get());
                output.accept(ModItems.RBMK_MODERATOR.get());
                output.accept(ModItems.RBMK_REFLECTOR.get());
                output.accept(ModItems.RBMK_ABSORBER.get());
                output.accept(ModItems.RBMK_ROD.get());
                output.accept(ModItems.RBMK_ROD_MOD.get());
                output.accept(ModItems.RBMK_ROD_REASIM.get());
                output.accept(ModItems.RBMK_ROD_REASIM_MOD.get());
                output.accept(ModItems.RBMK_CONTROL.get());
                output.accept(ModItems.RBMK_CONTROL_MOD.get());
                output.accept(ModItems.RBMK_CONTROL_REASIM.get());
                output.accept(ModItems.RBMK_CONTROL_REASIM_AUTO.get());
                output.accept(ModItems.RBMK_STEAM_INLET.get());
                output.accept(ModItems.RBMK_STEAM_OUTLET.get());
                output.accept(ModItems.RBMK_CRANE_CONSOLE.get());
                output.accept(ModItems.RBMK_LOADER.get());
                output.accept(ModItems.RBMK_CONSOLE.get());
                output.accept(ModItems.RBMK_LOADER.get());
                output.accept(ModItems.RBMK_BOILER.get());
                output.accept(ModItems.RBMK_COOLER.get());
                output.accept(ModItems.RBMK_HEATER.get());
                output.accept(ModItems.RBMK_CONTROL_AUTO.get());
                output.accept(ModItems.RBMK_STORAGE.get());
                output.accept(ModItems.RBMK_OUTGASSER.get());
                output.accept(ModItems.RBMK_GAUGE.get());
                output.accept(ModItems.RBMK_INDICATOR.get());
                output.accept(ModItems.RBMK_NUMITRON.get());
                output.accept(ModItems.RBMK_GRAPH.get());
                output.accept(ModItems.RBMK_KEYPAD.get());
                output.accept(ModItems.RBMK_LEVER.get());
                output.accept(ModItems.RBMK_DISPLAY.get());
                output.accept(ModItems.RBMK_TERMINAL.get());
                output.accept(ModItems.RBMK_AUTOLOADER.get());
                output.accept(ModItems.RBMK_FUEL_UEU.get());
                output.accept(ModItems.RBMK_FUEL_MEU.get());
                output.accept(ModItems.RBMK_FUEL_HEU235.get());
                output.accept(ModItems.RBMK_FUEL_PO210BE.get());
                output.accept(ModItems.RBMK_LID.get());
                output.accept(ModItems.RBMK_LID_GLASS.get());
                output.accept(ModItems.RBMK_TOOL.get());
                for (var fuel : ModItems.RBMK_FUEL_RODS.values()) {
                    output.accept(fuel.get());
                }
        for (RegistryObject<BlockItem> item : ModItems.MACHINES) {
            if (FeatureConfig.isNuclearMachine(item.getId().getPath())) output.accept(item.get());
        }
    }

    /** Environment hazards/ecology extras merged into the nuclear wasteland & ecology tab. */
    public static void acceptEnvironmentItems(CreativeModeTab.Output output) {
                ModItems.GAS_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.VENT_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.MUSH_ITEM.get());
                output.accept(ModItems.MUSH_BLOCK_ITEM.get());
                output.accept(ModItems.MUSH_BLOCK_STEM_ITEM.get());
    }

    /**
     * Legacy content: PWR, Chicago Pile, and the isolated ICF/DFC/AMS sets. The latter stay fully
     * functional but are kept out of the machine tab while the post-plasma tech line is redesigned.
     */
    public static final RegistryObject<CreativeModeTab> LEGACY =
        CREATIVE_MODE_TABS.register("legacy",
            () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.hbm1201machine.legacy"))
                .icon(() -> new ItemStack(ModItems.PWR_CONTROLLER.get()))
                .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                    output.accept(ModItems.PWR_CONTROLLER.get());
                    output.accept(ModItems.PWR_CASING.get());
                    output.accept(ModItems.PWR_REFLECTOR.get());
                    output.accept(ModItems.PWR_PORT.get());
                    output.accept(ModItems.PWR_FUEL_BLOCK.get());
                    output.accept(ModItems.PWR_CONTROL.get());
                    output.accept(ModItems.PWR_CHANNEL.get());
                    output.accept(ModItems.PWR_HEATEX.get());
                    output.accept(ModItems.PWR_HEATSINK.get());
                    output.accept(ModItems.PWR_NEUTRON_SOURCE.get());
                    for (var fuel : ModItems.PWR_FUELS.values()) output.accept(fuel.get());
                    for (var fuel : ModItems.PWR_FUEL_HOT.values()) output.accept(fuel.get());
                    for (var fuel : ModItems.PWR_FUEL_DEPLETED.values()) output.accept(fuel.get());
                    output.accept(ModItems.PWR_PRINTER.get());
                    for (var graphite : ModItems.GRAPHITE_BLOCKS.values()) {
                        output.accept(graphite.get());
                    }
                    for (var rod : ModItems.PILE_RODS.values()) output.accept(rod.get());

                    // ICF / DFC / AMS: isolated until the post-plasma tech tree is redesigned.
                    output.accept(ModItems.DFC_CORE.get());
                    output.accept(ModItems.DFC_EMITTER.get());
                    output.accept(ModItems.DFC_INJECTOR.get());
                    output.accept(ModItems.DFC_STABILIZER.get());
                    output.accept(ModItems.DFC_RECEIVER.get());
                    output.accept(ModItems.AMS_LENS.get());
                    output.accept(ModItems.AMS_CORES.get("sing").get());
                    output.accept(ModItems.AMS_CORES.get("wormhole").get());
                    output.accept(ModItems.AMS_CORES.get("eyeofharmony").get());
                    for (var catalyst : ModItems.AMS_CATALYSTS.values()) {
                        output.accept(catalyst.get());
                    }
                    output.accept(ModItems.ICF.get());
                    output.accept(ModItems.ICF_CONTROLLER.get());
                    output.accept(ModItems.ICF_PRESS.get());
                    output.accept(ModItems.ICF_COMPONENT.get());
                    output.accept(ModItems.ICF_COMPONENT_VESSEL.get());
                    output.accept(ModItems.ICF_COMPONENT_VESSEL_WELDED.get());
                    output.accept(ModItems.ICF_COMPONENT_STRUCTURE.get());
                    output.accept(ModItems.ICF_COMPONENT_STRUCTURE_BOLTED.get());
                    output.accept(ModItems.ICF_LASER_COMPONENT.get());
                    output.accept(ModItems.ICF_LASER_PORT.get());
                    output.accept(ModItems.ICF_LASER_CELL.get());
                    output.accept(ModItems.ICF_LASER_EMITTER.get());
                    output.accept(ModItems.ICF_LASER_CAPACITOR.get());
                    output.accept(ModItems.ICF_LASER_TURBO.get());
                    output.accept(ModItems.ICF_BLOCK.get());
                    output.accept(ModItems.ICF_STRUCT.get());
                    output.accept(ModItems.ICF_PELLET_EMPTY.get());
                    output.accept(ModItems.ICF_PELLET.get());
                    output.accept(ModItems.ICF_PELLET_DEPLETED.get());
                    output.accept(ModItems.PARTICLE_MUON.get());
                    output.accept(ModItems.BLOWTORCH.get());
                    output.accept(ModItems.BOLTGUN.get());
                })
                .build());

    /**
     * Old {@code MainRegistry.missileTab} ("NTM Missiles and Satellites"): the space batch lives
     * in its own tab instead of the machine tab, in the old item order.
     */
    public static final RegistryObject<CreativeModeTab> SPACE = CREATIVE_MODE_TABS.register("space",
        () -> CreativeModeTab.builder()
            .title(Component.literal("NTM Missiles and Satellites"))
            .icon(() -> {
                ItemStack rocket = new ItemStack(ModItems.MISSILE_SOYUZ.get());
                org.ffp.hbm1201machine.common.item.SoyuzItem.setSkin(rocket, 0);
                return rocket;
            })
            .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                output.accept(item("soyuz_launcher"));
                output.accept(item("soyuz_capsule"));
                output.accept(item("struct_soyuz_core"));
                output.accept(resourceItem("struct_launcher"));
                output.accept(resourceItem("struct_scaffold"));
                output.accept(ModItems.POLE_SATELLITE_RECEIVER.get());
                for (int skin = 0; skin < 3; skin++) {
                    ItemStack rocket = new ItemStack(ModItems.MISSILE_SOYUZ.get());
                    org.ffp.hbm1201machine.common.item.SoyuzItem.setSkin(rocket, skin);
                    output.accept(rocket);
                }
                output.accept(ModItems.MISSILE_SOYUZ_LANDER.get());
                output.accept(ModItems.SAT_CHIP.get());
                output.accept(ModItems.SAT_BASE.get());
                output.accept(ModItems.SAT_RELAY.get());
                output.accept(ModItems.SAT_HEAD_LASER.get());
                output.accept(ModItems.SAT_HEAD_MAPPER.get());
                output.accept(ModItems.SAT_HEAD_RADAR.get());
                output.accept(ModItems.SAT_HEAD_RESONATOR.get());
                output.accept(ModItems.SAT_HEAD_SCANNER.get());
                output.accept(ModItems.SAT_MAPPER.get());
                output.accept(ModItems.SAT_SCANNER.get());
                output.accept(ModItems.SAT_RADAR.get());
                output.accept(ModItems.SAT_DETECTOR.get());
                output.accept(ModItems.SAT_LASER.get());
                output.accept(ModItems.SAT_RESONATOR.get());
                output.accept(ModItems.SAT_FOEQ.get());
                output.accept(ModItems.SAT_MINER.get());
                output.accept(ModItems.SAT_LUNAR_MINER.get());
                output.accept(ModItems.SAT_GERALD.get());
                output.accept(ModItems.SAT_SCIENCE.get());
                for (net.minecraftforge.registries.RegistryObject<Item> part
                        : org.ffp.hbm1201machine.common.missile.MissileParts.ALL) {
                    output.accept(part.get());
                }
                for (net.minecraftforge.registries.RegistryObject<Item> item
                        : org.ffp.hbm1201machine.common.missile.MissileItems.VISIBLE) {
                    output.accept(item.get());
                }
                output.accept(ModItems.MISSILE_ASSEMBLY.get());
                output.accept(ModItems.LAUNCH_TABLE.get());
                output.accept(ModItems.COMPACT_LAUNCHER.get());
                output.accept(ModItems.LAUNCH_PAD.get());
                output.accept(ModItems.LAUNCH_PAD_LARGE.get());
                output.accept(ModItems.LAUNCH_PAD_RUSTED.get());
                output.accept(ModItems.LAUNCH_CODE_PIECE.get());
                output.accept(ModItems.LAUNCH_CODE.get());
                output.accept(ModItems.LAUNCH_KEY.get());
            })
            .build());

    /** Turrets and their ammunition in a dedicated tab. */
    public static final RegistryObject<CreativeModeTab> TURRETS =
        CREATIVE_MODE_TABS.register("turrets",
            () -> CreativeModeTab.builder()
                .title(Component.literal("HBM Turrets"))
                .icon(() -> new ItemStack(ModItems.TURRET_CHEKHOV.get()))
                .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                    output.accept(ModItems.TURRET_CHEKHOV.get());
                    output.accept(ModItems.TURRET_SENTRY.get());
                    output.accept(ModItems.TURRET_FRITZ.get());
                    output.accept(ModItems.TURRET_RICHARD.get());
                    output.accept(ModItems.TURRET_JEREMY.get());
                    output.accept(ModItems.TURRET_FRIENDLY.get());
                    output.accept(ModItems.TURRET_HOWARD.get());
                    output.accept(ModItems.TURRET_MAXWELL.get());
                    output.accept(ModItems.TURRET_ARTY.get());
                    output.accept(ModItems.TURRET_TAUON.get());
                    output.accept(ModItems.TURRET_HIMARS.get());
                    output.accept(ModItems.TURRET_CHIP.get());
                    output.accept(ModItems.AMMO_BMG50.get());
                    output.accept(ModItems.AMMO_BMG50_SP.get());
                    output.accept(ModItems.AMMO_BMG50_JHP.get());
                    output.accept(ModItems.AMMO_BMG50_AP.get());
                    output.accept(ModItems.AMMO_BMG50_DU.get());
                    output.accept(ModItems.AMMO_9MM_SP.get());
                    output.accept(ModItems.AMMO_9MM_FMJ.get());
                    output.accept(ModItems.AMMO_9MM_JHP.get());
                    output.accept(ModItems.AMMO_9MM_AP.get());
                    output.accept(ModItems.AMMO_ROCKET_HE.get());
                    output.accept(ModItems.AMMO_ROCKET_HEAT.get());
                    output.accept(ModItems.AMMO_ROCKET_DEMO.get());
                    output.accept(ModItems.AMMO_ROCKET_INC.get());
                    output.accept(ModItems.AMMO_ROCKET_PHOSPHORUS.get());
                    output.accept(ModItems.AMMO_SHELL_STOCK.get());
                    output.accept(ModItems.AMMO_SHELL_EXPLOSIVE.get());
                    output.accept(ModItems.AMMO_SHELL_AP.get());
                    output.accept(ModItems.AMMO_SHELL_DU.get());
                    output.accept(ModItems.AMMO_SHELL_W9.get());
                    output.accept(ModItems.AMMO_556_SP.get());
                    output.accept(ModItems.AMMO_556_FMJ.get());
                    output.accept(ModItems.AMMO_556_JHP.get());
                    output.accept(ModItems.AMMO_556_AP.get());
                    output.accept(ModItems.AMMO_DGK.get());
                    output.accept(ModItems.AMMO_ARTY_CLASSIC.get());
                    output.accept(ModItems.AMMO_ARTY_HE.get());
                    output.accept(ModItems.AMMO_TAU_URANIUM.get());
                    output.accept(ModItems.AMMO_HIMARS_STANDARD.get());
                    output.accept(ModItems.AMMO_HIMARS_HE.get());
                    output.accept(ModItems.AMMO_HIMARS_WP.get());
                    output.accept(ModItems.AMMO_HIMARS_TB.get());
                    output.accept(ModItems.AMMO_HIMARS_LAVA.get());
                    output.accept(ModItems.AMMO_HIMARS_MINI_NUKE.get());
                    output.accept(ModItems.AMMO_HIMARS_SINGLE.get());
                    output.accept(ModItems.AMMO_HIMARS_SINGLE_TB.get());
                })
                .build());

    /**
     * All hand-held utility items in one place: the stage-1 legacy tools plus the machine/space
     * control tools that used to be scattered across the machine and space tabs.
     */
    public static final RegistryObject<CreativeModeTab> TOOLS = CREATIVE_MODE_TABS.register("tools",
        () -> CreativeModeTab.builder()
            .title(Component.literal("HBM Tools"))
            .icon(() -> new ItemStack(resourceItem("wrench")))
            .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                // Stage 1: wrench / screwdriver / hand drill families.
                output.accept(resourceItem("wrench"));
                output.accept(resourceItem("wrench_archineer"));
                output.accept(resourceItem("wrench_flipped"));
                output.accept(resourceItem("screwdriver"));
                output.accept(resourceItem("screwdriver_desh"));
                output.accept(resourceItem("hand_drill"));
                output.accept(resourceItem("hand_drill_desh"));
                // T1: steel/titanium/CMB/Desh/Schrabidium pickaxe-axe-shovel-hoe sets.
                for (RegistryObject<Item> tool : ModItems.TOOLS.values()) {
                    output.accept(tool.get());
                }
                // Machine configuration and linking tools.
                output.accept(ModItems.FLUID_IDENTIFIER.get());
                output.accept(ModItems.FLUID_CONFIGURATOR.get());
                output.accept(ModItems.NETWORK_ANALYZER.get());
                output.accept(ModItems.MIRROR_TOOL.get());
                output.accept(ModItems.LINKER.get());
                output.accept(ModItems.RADAR_LINKER.get());
                output.accept(ModItems.ANCHOR_REMOTE.get());
                // Space guidance tools.
                output.accept(ModItems.DESIGNATOR.get());
                output.accept(ModItems.SAT_INTERFACE.get());
                output.accept(ModItems.SAT_COORD.get());
                output.accept(ModItems.SAT_DESIGNATOR.get());
            })
            .build());

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(Hbm1201machine.MODID, path));
    }

    private static Item resourceItem(String path) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation("hbm1201resource", path));
    }

    private ModCreativeTabs() {}

    public static void register(IEventBus bus) {
        CREATIVE_MODE_TABS.register(bus);
    }
}
