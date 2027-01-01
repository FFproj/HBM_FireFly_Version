package org.ffp.hbm1201machine.common.init;

import com.fireflytech.core.api.machine.MachineRole;

import java.util.List;

/**
 * Central list of skeleton-landed non-nuclear machines. Each entry is a
 * {@link MachineDef}; {@link ModBlocks}/{@link ModItems}/{@link ModBlockEntities}/{@link ModCreativeTabs}
 * register them in one pass. Names are the old HBM registry ids (reused textures + display names).
 */
public final class MachineRegistry {

    public static final List<MachineDef> ALL = List.of(
        new MachineDef("machine_diesel", MachineRole.SOURCE, 50_000L, 10_000L),
        new MachineDef("machine_combustion_engine", MachineRole.SOURCE, 2_500_000L, 250_000L),
        new MachineDef("machine_stirling", MachineRole.SOURCE),
        new MachineDef("machine_stirling_steel", MachineRole.SOURCE),
        // Creative Stirling: a refilling STORAGE buffer (see CreativeSourceBehavior) so it can feed
        // the grid indefinitely — the test source for the electric heater.
        new MachineDef("machine_stirling_creative", MachineRole.STORAGE, 1_000_000L, 100_000L),
        // First real FE source: 100k buffer, 100 FE/t while burning wood.
        new MachineDef("machine_wood_burner", MachineRole.SOURCE, 100_000L, 1_000L),
        new MachineDef("machine_industrial_generator", MachineRole.SOURCE),
        // Fluid-only heat converter: no FE ports (old setupFluidPorts only).
        new MachineDef("machine_solar_boiler", MachineRole.PASSIVE),
        new MachineDef("machine_steam_engine", MachineRole.SOURCE, 50_000L, 10_000L),
        // Legacy-id steam turbine: same FE buffer/extract as the large turbine (shared behaviour).
        new MachineDef("machine_turbine", MachineRole.SOURCE, 100_000_000L, 5_000_000L),
        new MachineDef("machine_large_turbine", MachineRole.SOURCE, 100_000_000L, 5_000_000L),
        // Old industrial turbine flywheel buffer (50M FE); large-turbine-style extract rate.
        new MachineDef("machine_industrial_turbine", MachineRole.SOURCE, 50_000_000L, 2_500_000L),
        // Old gas turbine maxPower 1M FE.
        new MachineDef("machine_turbinegas", MachineRole.SOURCE, 1_000_000L, 10_000L),
        // Turbofan: old maxPower 1M; first pass fixed at 1 mB/t (afterburner upgrades pending).
        new MachineDef("machine_turbofan", MachineRole.SOURCE, 1_000_000L, 10_000L),
        // Leviathan turbine: 1B tanks, all steam per tick; a large FE buffer for the burst.
        new MachineDef("machine_chungus", MachineRole.SOURCE, 2_000_000_000L, 100_000_000L),
        // Fluid-only heat exchanger: no FE ports (old setupFluidPorts only).
        new MachineDef("machine_hephaestus", MachineRole.PASSIVE),
        // Heat boilers: heat + fluid only, no FE.
        new MachineDef("machine_boiler", MachineRole.PASSIVE),
        // Old machine_boiler_off: the village decoration block from 1.7.10 (no TE, no function).
        // PASSIVE keeps a phantom FE buffer from being exposed until/unless it is ported.
        new MachineDef("old_boiler", MachineRole.PASSIVE),
        new MachineDef("machine_industrial_boiler", MachineRole.PASSIVE),
        // Heat sources: fuel/heat -> TU buffer, no FE.
        new MachineDef("heater_firebox", MachineRole.PASSIVE),
        new MachineDef("heater_oven", MachineRole.PASSIVE),
        new MachineDef("heater_oilburner", MachineRole.PASSIVE),
        // FE consumer. Old values (1 HE = 1 FE): consumption = setting^1.4 * 200 HE/t, capacity =
        // consumption * 20 at setting 10 (= 100,460), heat = setting * 100 TU/t.
        new MachineDef("heater_electric", MachineRole.CONSUMER, 100_460L, 10_000L),
        new MachineDef("heater_heatex", MachineRole.PASSIVE),
        // Solid-fuel furnace: no FE buffer; the behavior owns burn/progress and item slots.
        new MachineDef("furnace_iron", MachineRole.PASSIVE),
        // Heat consumer (pulls from IHeatSource below); no FE buffer.
        new MachineDef("furnace_steel", MachineRole.PASSIVE),
        // Combination oven is heat-driven (old IFluidStandardSenderMK2 only, no energy receiver).
        new MachineDef("furnace_combination", MachineRole.PASSIVE),
        // Brick blast furnace: solid fuel only, no FE.
        new MachineDef("machine_difurnace", MachineRole.PASSIVE),
        // Old machine_blast_furnace: coal-fired, airblast-boosted smelter with flue gas output.
        new MachineDef("machine_blast_furnace", MachineRole.PASSIVE),
        // Brick furnace burns solid fuel directly; no FE buffer.
        new MachineDef("machine_furnace_brick", MachineRole.PASSIVE),
        // Rotary furnace: solid fuel + steam alloying furnace, molten output; no FE.
        new MachineDef("machine_rotary_furnace", MachineRole.PASSIVE),
        // SILEX: laser isotope separation; the FEL supplies the beam, the machine itself has no FE.
        new MachineDef("machine_silex", MachineRole.PASSIVE),
        // FEL: 20M FE buffer, 1,250 FE/t base (x3 per wavelength step).
        new MachineDef("machine_fel", MachineRole.CONSUMER, 20_000_000L, 1_000_000L),
        // Deuterium extractor: 10k FE buffer, one conversion costs maxPower/20 (=500 FE).
        new MachineDef("machine_deuterium_extractor", MachineRole.CONSUMER, 10_000L, 1_000L),
        // Deuterium tower: 100k FE buffer, one conversion costs 5,000 FE.
        new MachineDef("machine_deuterium_tower", MachineRole.CONSUMER, 100_000L, 10_000L),
        // Radiolysis: RTG heat cracks fluids; the old FE buffer had no provider, kept as a gauge.
        new MachineDef("machine_radiolysis", MachineRole.PASSIVE),
        // RTG generator: 1M FE buffer, up to 300k FE/t with twelve full queues.
        new MachineDef("machine_radgen", MachineRole.SOURCE, 1_000_000L, 1_000_000L),
        // Old grey RTG: 15 pellet slots, 100k FE buffer, heat*5 FE/t (1,000 FE/t at the 200 cap).
        new MachineDef("machine_rtg_grey", MachineRole.SOURCE, 100_000L, 1_000L),
        // RTG furnace (old machine_rtg_furnace_off/_on): three pellets heat a vanilla smelter.
        new MachineDef("machine_rtg_furnace", MachineRole.PASSIVE),
        // RTG blast furnace (old machine_difurnace_rtg_off/_on): six pellets drive blast recipes.
        new MachineDef("machine_difurnace_rtg", MachineRole.PASSIVE),
        // Battery socket: the battery item is the buffer, so the block itself has no FE storage.
        new MachineDef("machine_battery_socket", MachineRole.PASSIVE),
        // Waste drum: 12 single-item slots, no energy; water only speeds up decay.
        new MachineDef("machine_waste_drum", MachineRole.PASSIVE),
        // Locksmith table: three key slots, no energy or fluids.
        new MachineDef("machine_keyforge", MachineRole.PASSIVE),
        // Exposure chamber: 1M FE buffer, 10k FE/t while a particle shot is processing.
        new MachineDef("machine_exposure_chamber", MachineRole.CONSUMER, 1_000_000L, 10_000L),
        // Cyclotron: 100M FE buffer, 1M FE/t while the 690-tick craft runs.
        new MachineDef("machine_cyclotron", MachineRole.CONSUMER, 100_000_000L, 1_000_000L),
        // Storage drum: 24 slots, two send-only waste tanks, no energy.
        new MachineDef("machine_storage_drum", MachineRole.PASSIVE),
        // Old shredder: 10,000 FE buffer, 5 FE/t while processing.
        new MachineDef("machine_shredder", MachineRole.CONSUMER, 10_000L, 10_000L),
        // Solid-fuel press: no FE buffer; the behavior owns fuel/burn/stamp state.
        new MachineDef("machine_press", MachineRole.PASSIVE),
        // Electric press: old maxPower 50,000; 100 FE per moving tick.
        new MachineDef("machine_epress", MachineRole.CONSUMER, 50_000L, 10_000L),
        // Conveyor press: old maxPower 50,000; 100 FE per press tick.
        new MachineDef("machine_conveyor_press", MachineRole.CONSUMER, 50_000L, 50_000L),
        // Heat-only sawmill (pulls TU from the block below, no FE).
        new MachineDef("machine_sawmill", MachineRole.PASSIVE),
        // Foundry casting machine: heat/fluid only, no FE.
        new MachineDef("machine_strand_caster", MachineRole.PASSIVE),
        // Crucible: heat-driven foundry block, no FE.
        new MachineDef("machine_crucible", MachineRole.PASSIVE),
        // 2.5M FE buffer, 100k FE/t input, solid-mode arc recipes via JSON.
        new MachineDef("machine_arc_furnace", MachineRole.CONSUMER, 2_500_000L, 100_000L),
        // Old microwave: 50k FE buffer, 50 FE/t while processing, speed 1-5 (5 explodes).
        new MachineDef("machine_microwave", MachineRole.CONSUMER, 50_000L, 10_000L),
        // Fluid-fueled saw: no FE.
        new MachineDef("machine_autosaw", MachineRole.PASSIVE),
        // Old compressor: 100k FE buffer, 2,500 FE/t base, 100 t base process time.
        new MachineDef("machine_compressor", MachineRole.CONSUMER, 100_000L, 100_000L),
        new MachineDef("machine_compressor_compact", MachineRole.CONSUMER, 100_000L, 100_000L),
        // Old electrolyser: 20M FE buffer, 10k FE per fluid/metal operation.
        new MachineDef("machine_electrolyser", MachineRole.CONSUMER, 20_000_000L, 1_000_000L),
        // A4 oil machines: old maxPower 100,000; 250 FE/t base.
        new MachineDef("machine_liquefactor", MachineRole.CONSUMER, 100_000L, 100_000L),
        new MachineDef("machine_solidifier", MachineRole.CONSUMER, 100_000L, 100_000L),
        // Old auto-crafter: 10k FE buffer, 100 FE per craft, one craft per tick.
        new MachineDef("machine_autocrafter", MachineRole.CONSUMER, 10_000L, 10_000L),
        new MachineDef("machine_chemical_plant", MachineRole.CONSUMER, 1_000_000L, 100_000L),
        new MachineDef("machine_chemical_factory", MachineRole.CONSUMER, 4_000_000L, 1_000_000L),
        // Old mixer: 10k FE buffer, 50 FE/t base.
        new MachineDef("machine_mixer", MachineRole.CONSUMER, 10_000L, 10_000L),
        // Refinery: old maxPower 1,000; 5 FE per 100 mB operation.
        new MachineDef("machine_refinery", MachineRole.CONSUMER, 1_000L, 1_000L),
        // Vacuum distillation: old maxPower 1,000,000; 10,000 FE per 100 mB operation.
        new MachineDef("machine_vacuum_distill", MachineRole.CONSUMER, 1_000_000L, 1_000_000L),
        // Fraction tower: no power, no item slots, passive fluid-to-fluid split.
        new MachineDef("machine_fraction_tower", MachineRole.PASSIVE),
        // Cracking tower is passive (old TE has no power); reformer has a 1M FE buffer.
        new MachineDef("machine_catalytic_cracker", MachineRole.PASSIVE),
        new MachineDef("machine_catalytic_reformer", MachineRole.CONSUMER, 1_000_000L, 1_000_000L),
        // Hydrotreater: old maxPower 1,000,000; 20,000 FE per operation.
        new MachineDef("machine_hydrotreater", MachineRole.CONSUMER, 1_000_000L, 1_000_000L),
        // Coker is heat-driven (no FE); the pyro oven keeps its FE role (old maxPower 10M).
        new MachineDef("machine_coker", MachineRole.PASSIVE),
        // Enrichment chain (分析/517): both old TEs have maxPower 100,000 and 200 FE/t base.
        new MachineDef("machine_centrifuge", MachineRole.CONSUMER, 100_000L, 10_000L),
        new MachineDef("machine_gascent", MachineRole.CONSUMER, 100_000L, 10_000L),
        // Crystallizer: old maxPower 1,000,000, 1,000 FE/t base demand (upgrades raise it).
        new MachineDef("machine_crystallizer", MachineRole.CONSUMER, 1_000_000L, 100_000L),
        // Rock mill: old dynamic maxPower = recipe.power * 100 (2,500); 25 FE/t per tick.
        new MachineDef("machine_rockmill", MachineRole.CONSUMER, 2_500L, 250L),
        // Thresher: fluid-fueled farm machine (wood oil et al.), no FE.
        new MachineDef("machine_thresher", MachineRole.PASSIVE),
        // Annihilator: item/fluid void with per-pool counters; no FE.
        new MachineDef("machine_annihilator", MachineRole.PASSIVE),
        // PUREX: 1M FE buffer, recipe.power FE/t (default recipes 1,000 FE/t).
        new MachineDef("machine_purex", MachineRole.CONSUMER, 1_000_000L, 100_000L),
        // Supercomputer: old dynamic buffer = recipe.power*100; klaus is 5M FE/t -> 500M.
        new MachineDef("machine_supercomputer", MachineRole.CONSUMER, 600_000_000L, 10_000_000L),
        // Research reactor (old machine_reactor_small): plate fuel, heat and water cooling.
        new MachineDef("machine_reactor_small", MachineRole.PASSIVE),
        // Breeding reactor (old machine_reactor): rod input/output, driven by adjacent flux.
        new MachineDef("machine_reactor_breeding", MachineRole.PASSIVE),
        // Reactor remote controller (old machine_controller): sensor slot + rod curve.
        new MachineDef("machine_controller", MachineRole.PASSIVE),
        // Drive enclosure: 12 drive slots, no FE.
        new MachineDef("machine_tape_drive", MachineRole.PASSIVE),
        new MachineDef("machine_pyrooven", MachineRole.CONSUMER, 10_000_000L, 1_000_000L),
        // Old assembly machine: dynamic maxPower = recipe.power * 100, min 100k; 25M covers the
        // largest old recipe (250k FE/t). Receive rate high enough for the whole range.
        new MachineDef("machine_assembly_machine", MachineRole.CONSUMER, 25_000_000L, 10_000_000L),
        // Old assembly factory: sum(recipe.power*100) over four modules, min 1M; 25M covers them.
        new MachineDef("machine_assembly_factory", MachineRole.CONSUMER, 25_000_000L, 10_000_000L),
        // Old precass: dynamic buffer = max(recipe.power*100, power, 100k); 5M covers the seeds.
        new MachineDef("machine_precass", MachineRole.CONSUMER, 5_000_000L, 100_000L),
        // Old arc welder: dynamic buffer = max(consumption*20, power); static 1G cap here.
        new MachineDef("machine_arc_welder", MachineRole.CONSUMER, 1_000_000_000L, 100_000_000L),
        // Old soldering station: dynamic buffer = max(consumption*20, power); 5M covers the
        // largest old recipe (quantum controller, 250k FE/t -> 5,000,000).
        new MachineDef("machine_soldering_station", MachineRole.CONSUMER, 5_000_000L, 250_000L),
        // Old oil derrick: 100k FE buffer, 100 FE/t.
        new MachineDef("machine_well", MachineRole.CONSUMER, 100_000L, 10_000L),
        // Old pumpjack: 250k FE buffer, 200 FE/t.
        new MachineDef("machine_pumpjack", MachineRole.CONSUMER, 250_000L, 10_000L),
        // Old fracking tower: 5M FE buffer, 5,000 FE/t.
        new MachineDef("machine_fracking_tower", MachineRole.CONSUMER, 5_000_000L, 100_000L),
        // Old excavator: 1M FE buffer, 10,000 FE/t base.
        new MachineDef("machine_excavator", MachineRole.CONSUMER, 1_000_000L, 100_000L),
        // Old mining laser: 100M FE buffer, 10,000 FE/t.
        new MachineDef("machine_mining_laser", MachineRole.CONSUMER, 100_000_000L, 1_000_000L),
        // Old ore slopper: 100k FE buffer, 200 FE/t base.
        new MachineDef("machine_ore_slopper", MachineRole.CONSUMER, 100_000L, 10_000L),
        // Electric water pump: old maxPower 10,000 HE, 1,000 FE/t per operation.
        new MachineDef("pump_electric", MachineRole.CONSUMER, 10_000L, 10_000L),
        new MachineDef("charger", MachineRole.CONSUMER),
        // Old MachineBattery capacities; provider speed = max/600, receiver speed = max/200.
        new MachineDef("machine_battery_potato", MachineRole.STORAGE, 10_000L, 50L, 16L),
        new MachineDef("machine_battery", MachineRole.STORAGE, 1_000_000L, 5_000L, 1_666L),
        new MachineDef("machine_lithium_battery", MachineRole.STORAGE, 50_000_000L, 250_000L, 83_333L),
        new MachineDef("machine_schrabidium_battery", MachineRole.STORAGE, 25_000_000_000L, 125_000_000L, 41_666_666L),
        new MachineDef("machine_dineutronium_battery", MachineRole.STORAGE, 1_000_000_000_000L, 5_000_000_000L, 1_666_666_666L),
        // FEnSU flywheel storage: old maxPower Long.MAX_VALUE, 1e16 transfer per tick.
        new MachineDef("machine_fensu", MachineRole.STORAGE, Long.MAX_VALUE,
            10_000_000_000_000_000L, 10_000_000_000_000_000L),
        // The legacy capacitor family (capacitor_bus + 5 capacitor blocks) was removed by user
        // decision (CMD-2026-11-06-293): the battery family covers storage and the old assets
        // were mis-UV'd. Do not re-add without a dedicated asset pass.
        new MachineDef("machine_fluidtank", MachineRole.PASSIVE),
        new MachineDef("filing_cabinet", MachineRole.PASSIVE),
        new MachineDef("crate_iron", MachineRole.PASSIVE),
        new MachineDef("crate_steel", MachineRole.PASSIVE),
        new MachineDef("crate_tungsten", MachineRole.PASSIVE),
        new MachineDef("crate_desh", MachineRole.PASSIVE),
        new MachineDef("machine_bat9000", MachineRole.PASSIVE),
        // Big-ass tank: 16,000,000 mB barrel-style storage (old TileEntityMachineBigAssTank).
        new MachineDef("machine_bigasstank", MachineRole.PASSIVE),
        new MachineDef("machine_orbus", MachineRole.PASSIVE),
        new MachineDef("machine_ashpit", MachineRole.PASSIVE),
        new MachineDef("machine_difurnace_extension", MachineRole.PASSIVE),
        new MachineDef("foundry_mold", MachineRole.PASSIVE),
        new MachineDef("foundry_basin", MachineRole.PASSIVE),
        new MachineDef("foundry_channel", MachineRole.PASSIVE),
        new MachineDef("foundry_tank", MachineRole.PASSIVE),
        new MachineDef("foundry_outlet", MachineRole.PASSIVE),
        new MachineDef("foundry_slagtap", MachineRole.PASSIVE),
        new MachineDef("barrel_plastic", MachineRole.PASSIVE),
        new MachineDef("barrel_corroded", MachineRole.PASSIVE),
        new MachineDef("barrel_iron", MachineRole.PASSIVE),
        new MachineDef("barrel_steel", MachineRole.PASSIVE),
        new MachineDef("barrel_tcalloy", MachineRole.PASSIVE),
        new MachineDef("barrel_antimatter", MachineRole.PASSIVE),
        new MachineDef("machine_condenser", MachineRole.PASSIVE),
        new MachineDef("machine_condenser_powered", MachineRole.CONSUMER, 10_000_000L, 100_000L),
        new MachineDef("machine_tower_small", MachineRole.PASSIVE),
        new MachineDef("machine_tower_large", MachineRole.PASSIVE),
        new MachineDef("solar_mirror", MachineRole.PASSIVE),
        new MachineDef("pump_steam", MachineRole.PASSIVE),
        new MachineDef("machine_drain", MachineRole.PASSIVE),
        new MachineDef("fan", MachineRole.PASSIVE),
        // Air intake: old maxPower 2,000; 100 FE/t while compressing.
        new MachineDef("machine_intake", MachineRole.CONSUMER, 2_000L, 100L),
        new MachineDef("machine_funnel", MachineRole.PASSIVE),
        // Old PowerDetector: 5 FE pulse buffer, drains 1 FE/t and emits redstone 15 while powered.
        new MachineDef("machine_detector", MachineRole.CONSUMER, 5L, 5L),
        new MachineDef("machine_transformer", MachineRole.PASSIVE),
        new MachineDef("machine_siren", MachineRole.PASSIVE),
        // Old forcefield: 1M FE buffer; drains 1k + 500/radius upgrade + 250/health upgrade per tick.
        new MachineDef("machine_forcefield", MachineRole.CONSUMER, 1_000_000L, 1_000_000L),
        // Old Radiobox: 500k FE buffer, drains 25k FE/t while switched on.
        new MachineDef("radiobox", MachineRole.CONSUMER, 500_000L, 500_000L),
        new MachineDef("radiorec", MachineRole.PASSIVE),
        new MachineDef("broadcaster_pc", MachineRole.PASSIVE),
        new MachineDef("field_disturber", MachineRole.PASSIVE),
        new MachineDef("machine_satlinker", MachineRole.PASSIVE),
        // Satellite ground station: no FE, like the old TE (it only reads the satellite saved data).
        new MachineDef("machine_satlink", MachineRole.PASSIVE),
        // Old radar: 100k FE buffer; the behaviour drains 500 FE/t while scanning.
        new MachineDef("machine_radar", MachineRole.CONSUMER, 100_000L, 100_000L),
        new MachineDef("machine_radar_large", MachineRole.CONSUMER, 100_000L, 100_000L),
        // Passive display: fed by a radar, no FE of its own.
        new MachineDef("radar_screen", MachineRole.PASSIVE),
        // First reactor (ZIRNOX): no FE, heat/coolant only; 5x2x5 footprint.
        new MachineDef("machine_zirnox", MachineRole.PASSIVE),
        // ZIRNOX wreck left behind by a meltdown (old ZirnoxDestroyed, 5x2x5 shell).
        new MachineDef("machine_zirnox_destroyed", MachineRole.PASSIVE),
        // Old teleporter: 1.5M FE buffer, 1M FE per entity per jump.
        new MachineDef("machine_teleporter", MachineRole.CONSUMER, 1_500_000L, 1_500_000L),
        new MachineDef("teleanchor", MachineRole.PASSIVE),
        new MachineDef("sat_dock", MachineRole.PASSIVE),
        // Old Soyuz launcher: 1M FE buffer (kerosene/oxygen tanks live in the behaviour).
        new MachineDef("soyuz_launcher", MachineRole.CONSUMER, 1_000_000L, 1_000_000L),
        new MachineDef("soyuz_capsule", MachineRole.PASSIVE),
        new MachineDef("struct_soyuz_core", MachineRole.PASSIVE),
        new MachineDef("mass_storage", MachineRole.PASSIVE),
        new MachineDef("rail_wood", MachineRole.PASSIVE),
        new MachineDef("rail_narrow", MachineRole.PASSIVE),
        new MachineDef("rail_highspeed", MachineRole.PASSIVE),
        new MachineDef("rail_booster", MachineRole.PASSIVE),
        new MachineDef("chimney_brick", MachineRole.PASSIVE),
        new MachineDef("chimney_industrial", MachineRole.PASSIVE),
        // Gas flare: burns gas into a 100k FE buffer (provider); the fluid side is an input.
        new MachineDef("machine_flare", MachineRole.SOURCE, 100_000L, 10_000L),
        new MachineDef("fraction_spacer", MachineRole.PASSIVE)
    );

    private MachineRegistry() {}
}
