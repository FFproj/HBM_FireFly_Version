package org.ffp.hbm1201machine.client.screen;

import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.Hbm1201machine;

/**
 * Old HBM GUI sheets used by the machine screens (paths match the 1.7.10 assets). Shared core
 * sheets ({@code gui_utility.png}, gauges, fluid icons) live in {@code fireflytechcore}.
 */
public final class MachineGuiTextures {

    /** Actual old fluid-tank/barrel panel (GUIBarrel); the tank inherits that GUI. */
    public static final ResourceLocation BARREL = texture("storage/gui_barrel.png");
    /** Old heat-exchanger panel (176x204), shared by heater_heatex and the electric heater. */
    public static final ResourceLocation HEATEX = texture("machine/gui_heatex.png");
    /** Battery sheet; its 52x52 fill at (176,0) is the old energy bar art. */
    public static final ResourceLocation BATTERY = texture("storage/gui_battery.png");
    /** Old battery socket panel (176x181): item charge bar at (62,17), two mode buttons. */
    public static final ResourceLocation BATTERY_SOCKET = texture("storage/gui_battery_socket.png");
    /** Heating-oven sheet; its 5 px strip at (176,0) is the old heat bar art. */
    public static final ResourceLocation HEATING_OVEN = texture("machine/gui_heating_oven.png");
    /** Old iron-furnace panel (176x166); progress/flame strips at u=176. */
    public static final ResourceLocation FURNACE_IRON = texture("processing/gui_furnace_iron.png");
    /** Old steel-furnace panel (176x166); three parallel progress/bonus strips + heat bar. */
    public static final ResourceLocation FURNACE_STEEL = texture("processing/gui_furnace_steel.png");
    /** Old firebox panel (176x168); heat + burn strips at u=176. */
    public static final ResourceLocation FIREBOX = texture("machine/gui_firebox.png");
    /** Old oil-burner panel (176x203); tank left, heat bar right, on/off button. */
    public static final ResourceLocation OILBURNER = texture("machine/gui_oilburner.png");
    /** Old arc-furnace panel (176x256); energy/progress bars at u=176/183. */
    public static final ResourceLocation ARC_FURNACE = texture("processing/gui_arc_furnace.png");
    /** Old wood-burner panel (176x186); energy/burn bars + on/off icon. */
    public static final ResourceLocation WOOD_BURNER = texture("generators/gui_wood_burner_alt.png");
    /** Old combinator funnel panel (176x168); mode icon at (176, mode*10). */
    public static final ResourceLocation FUNNEL = texture("processing/gui_funnel.png");
    /** Old crucible panel (176x214); progress/heat bars at u=176, molten gauges. */
    public static final ResourceLocation CRUCIBLE = texture("processing/gui_crucible.png");
    /** Old strand caster panel (176x214); molten gauge at u=176, water/steam tanks. */
    public static final ResourceLocation STRAND_CASTER = texture("processing/gui_strand_caster.png");
    /** Old oil-well panel (184x190); energy bar at u=184, indicator icons at v=34. */
    public static final ResourceLocation OIL_WELL = texture("machine/gui_well.png");
    /** Old mining-laser panel (176x222); energy bar u=176, progress u=192, on icon u=200. */
    public static final ResourceLocation LASER_MINER = texture("machine/gui_laser_miner.png");
    /** Old gas-flare panel (176x203); valve/ignition strips at u=176. */
    public static final ResourceLocation FLARE_STACK = texture("generators/gui_flare_stack.png");
    /** Old ashpit panel (176x168); five take-only ash slots. */
    public static final ResourceLocation ASHPIT = texture("machine/gui_ashpit.png");
    /** Old satellite ID manager panel (176x166); three chip slots. */
    public static final ResourceLocation LINKER = texture("gui_linker.png");
    /** Old cargo landing pad panel (176x168); 15 cargo slots + chip slot. */
    public static final ResourceLocation SAT_DOCK = texture("gui_dock.png");
    /** Old mass storage panel (176x221); stock text + provide/output buttons. */
    public static final ResourceLocation MASS_STORAGE = texture("storage/gui_mass_storage.png");
    /** 1.0.27 soyuz launcher panel (176x222); kerosene/oxygen tanks and energy bar. */
    public static final ResourceLocation SOYUZ = texture("gui_soyuz.png");
    /** Old soyuz capsule panel (176x168); 18 cargo slots + module slot. */
    public static final ResourceLocation SOYUZ_CAPSULE = texture("gui_soyuz_capsule.png");
    /** Old solid-fuel press panel (176x214); burn icon at v=214, press bar at (79,35). */
    public static final ResourceLocation PRESS = texture("gui_press.png");
    /** Old electric press panel (176x186); energy bar at u=176, press bar at (18,33). */
    public static final ResourceLocation EPRESS = texture("gui_epress.png");
    /** Old compressor panel (176x204); two tank gauges, energy, progress and pressure selector. */
    public static final ResourceLocation COMPRESSOR = texture("processing/gui_compressor.png");
    /** Old vacuum distillation panel (176x238); five tank gauges + energy bar at u=176. */
    public static final ResourceLocation VACUUM_DISTILL = texture("processing/gui_vacuum_distill.png");
    /** Old refinery panel (182x240); input column, four outputs, energy bar at u=182. */
    public static final ResourceLocation REFINERY = texture("processing/gui_refinery.png");
    /** Old catalytic reformer panel (176x238); four tank gauges + energy bar at u=176. */
    public static final ResourceLocation CATALYTIC_REFORMER = texture("processing/gui_catalytic_reformer.png");
    /** Old coker panel (176x204); two tanks, progress bar (u=176,v=0) and heat bar (v=5). */
    public static final ResourceLocation COKER = texture("processing/gui_coker.png");
    /** Old centrifuge panel (176x190): input, four outputs and two upgrade slots. */
    public static final ResourceLocation CENTRIFUGE = texture("processing/gui_centrifuge.png");
    /** Old gas-centrifuge panel (204x204): UF6 tank, 2x2 outputs, identifier and upgrade. */
    public static final ResourceLocation GASCENT = texture("processing/gui_centrifuge_gas.png");
    /** Old crystallizer panel (176x204): input/output, acid tank, identifier and two upgrades. */
    public static final ResourceLocation CRYSTALLIZER = texture("processing/gui_crystallizer_alt.png");
    /** Old rotary furnace panel (176x186): three inputs, identifier, fuel, steam and molten gauges. */
    public static final ResourceLocation ROTARY_FURNACE = texture("processing/gui_rotary_furnace.png");
    /** Old SILEX panel (176x222): laser buffer, peroxide tank and the output queue. */
    public static final ResourceLocation SILEX = texture("processing/gui_silex.png");
    /** Old FEL panel (203x169): energy bar, fire button and crystal slot. */
    public static final ResourceLocation FEL = texture("machine/gui_fel.png");
    /** Old radiolysis panel (230x166): 2x5 RTG slots, input tank and two output tanks. */
    public static final ResourceLocation RADIOLYSIS = texture("gui_radiolysis.png");
    /** Old RTG generator panel (176x184): twelve queue bars and the power bar. */
    public static final ResourceLocation RADGEN = texture("reactors/gui_radgen.png");
    /** Old grey RTG panel (176x188): 5x3 pellet grid, heat bar at u=176, power bar at u=192. */
    public static final ResourceLocation RTG = texture("gui_rtg.png");
    /** Old RTG furnace panel (176x166): heat icon at (176,0), progress strip at (176,16). */
    public static final ResourceLocation RTG_FURNACE = texture("gui_rtg_furnace.png");
    /** Old RTG blast furnace panel (176x166): progress at (176,14), heat icon at (176,31). */
    public static final ResourceLocation RTG_DIFURNACE = texture("processing/gui_rtg_difurnace.png");
    /** Old rock mill panel (176x220): power at (176,0), progress strip at (176,71). */
    public static final ResourceLocation ROCK_MILL = texture("processing/gui_rockmill.png");
    /** Old annihilator panel (176x208): pool text field at (31,85). */
    public static final ResourceLocation ANNIHILATOR = texture("processing/gui_annihilator.png");
    /** Old PUREX panel (176x256): three input tanks, output tank, energy and progress. */
    public static final ResourceLocation PUREX = texture("processing/gui_purex.png");
    /** Old supercomputer panel (176x211): energy, two tanks and progress. */
    public static final ResourceLocation SUPERCOMPUTER = texture("processing/gui_supercomputer.png");
    /** Old drive enclosure panel (176x186): 2x6 drive slots. */
    public static final ResourceLocation TAPE_DRIVE = texture("machine/gui_tape_drive.png");
    /** Old research reactor panel (176x222): diamond rods and the control-rod field. */
    public static final ResourceLocation RESEARCH_REACTOR =
        texture("reactors/gui_research_reactor.png");
    /** Old breeding reactor panel (176x166): rod in/out with the flux progress arrow. */
    public static final ResourceLocation BREEDER = texture("processing/gui_breeder.png");
    /** Old reactor controller panel (176x166): four curve fields and function buttons. */
    public static final ResourceLocation REACTOR_CONTROL = texture("gui_reactor_control.png");
    public static final ResourceLocation CRATE_IRON = texture("storage/gui_crate_iron.png");
    public static final ResourceLocation CRATE_STEEL = texture("storage/gui_crate_steel.png");
    public static final ResourceLocation CRATE_TUNGSTEN = texture("storage/gui_crate_tungsten.png");
    public static final ResourceLocation CRATE_DESH = texture("storage/gui_crate_desh.png");
    public static final ResourceLocation FILING_CABINET = texture("storage/gui_file_cabinet.png");
    /** Old storage drum panel (176x234): 4x6 waste slots and two waste tanks. */
    public static final ResourceLocation STORAGE_DRUM = texture("processing/gui_drum.png");
    /** Old waste drum panel (176x189): 12 single-item slots, no bars. */
    public static final ResourceLocation WASTE_DRUM = texture("gui_waste_drum.png");
    /** Old locksmith table panel (176x186): three key slots. */
    public static final ResourceLocation KEY_FORGE = texture("machine/gui_keyforge.png");
    /** Old blast-furnace panel (176x222), restored from the upstream 1.7.10 assets. */
    public static final ResourceLocation BLAST_FURNACE = texture("processing/gui_blast_furnace.png");
    /** Old exposure chamber panel (176x186): progress, particle cache and energy bars. */
    public static final ResourceLocation EXPOSURE_CHAMBER = texture("processing/gui_exposure_chamber.png");
    /** Old cyclotron panel (190x215): progress, energy and three fluid gauges. */
    public static final ResourceLocation CYCLOTRON = texture("machine/gui_cyclotron.png");
    /** Old liquefactor panel (176x204); input/battery/upgrades, tank (71,36), progress (u=192). */
    public static final ResourceLocation LIQUEFACTOR = texture("processing/gui_liquefactor.png");
    /** Old solidifier panel (176x204); output/identifier, tank (35,36), progress (u=192). */
    public static final ResourceLocation SOLIDIFIER = texture("processing/gui_solidifier.png");
    /** Old mixer panel (176x204); three tanks, energy (12,18), progress (u=192). */
    public static final ResourceLocation MIXER = texture("processing/gui_mixer.png");
    /** Old chemical plant panel (176x256); three input/output tanks, energy, recipe selector. */
    public static final ResourceLocation CHEMICAL_PLANT =
        texture("processing/gui_chemplant.png");
    /** Old chemical factory panel (248x216); four modules, 12+12 tanks, coolant and energy. */
    public static final ResourceLocation CHEMICAL_FACTORY =
        texture("processing/gui_chemical_factory.png");
    /** Old electrolyser fluid-mode panel (210x204); three tanks, energy bar (u=210) and progress. */
    public static final ResourceLocation ELECTROLYSER_FLUID =
        texture("processing/gui_electrolyser_fluid.png");
    /** Old electrolyser metal-mode panel (210x204); acid tank, two molten buffers and progress. */
    public static final ResourceLocation ELECTROLYSER_METAL =
        texture("processing/gui_electrolyser_metal.png");
    /** Old hydrotreater panel (176x238); four tanks and a 52 px energy bar at u=176. */
    public static final ResourceLocation HYDROTREATER = texture("processing/gui_hydrotreater.png");
    /** Old diesel generator panel (176x203); fuel tank, energy bar and on/off button. */
    public static final ResourceLocation DIESEL = texture("generators/gui_diesel.png");
    /** Old combustion engine panel (176x203); fuel tank, energy, slider and on/off button. */
    public static final ResourceLocation COMBUSTION = texture("generators/gui_combustion.png");
    /** Old large turbine panel (176x168); steam/spent tanks and a narrow energy bar. */
    public static final ResourceLocation LARGE_TURBINE =
        texture("generators/gui_turbine_large.png");
    /** Old gas turbine panel (176x223); four tanks, energy bar, dial, slider and buttons. */
    public static final ResourceLocation TURBINEGAS =
        texture("generators/gui_turbinegas.png");
    /** Old turbofan panel (176x203); kerosene tank, energy bar and five slots. */
    public static final ResourceLocation TURBOFAN =
        texture("generators/gui_turbofan.png");
    /** Old microwave panel (176x168); energy/progress/speed bars and two speed buttons. */
    public static final ResourceLocation MICROWAVE =
        texture("processing/gui_microwave.png");
    /** Old auto-crafter panel (176x240); template grid, preview, crafting grid and energy bar. */
    public static final ResourceLocation AUTOCRAFTER =
        texture("processing/gui_autocrafter.png");
    /** Old arc-welder panel (176x204); three inputs, fluid gauge, upgrades and energy bar. */
    public static final ResourceLocation ARC_WELDER =
        texture("processing/gui_arc_welder.png");
    /** Old shredder panel (176x233); 9+18 slots, two blade gauges and the 88 px energy bar. */
    public static final ResourceLocation SHREDDER =
        texture("processing/gui_shredder.png");
    /** Old assembly-machine panel (176x256); 12 inputs, two 4,000 mB tanks and a 61 px bar. */
    public static final ResourceLocation ASSEMBLY_MACHINE =
        texture("processing/gui_assembler.png");
    /** Old ore-slopper panel (176x204); water/slop gauges, energy bar and upward progress. */
    public static final ResourceLocation ORESLOPPER =
        texture("processing/gui_ore_slopper.png");
    /** Old excavator panel (242x204); five mode toggles, energy/tank gauges, drill warning. */
    public static final ResourceLocation MINING_DRILL =
        texture("machine/gui_mining_drill.png");
    /** Old brick-furnace panel (176x166); vertical flame + 24 px progress arrow. */
    public static final ResourceLocation FURNACE_BRICK =
        texture("processing/gui_furnace_brick.png");
    /** Old soldering-station panel (176x204); energy bar, horizontal tank and toggle. */
    public static final ResourceLocation SOLDERING_STATION =
        texture("processing/gui_soldering_station.png");
    /** Old pyrolysis-oven panel (176x204); two tank gauges and energy bar at u=176. */
    public static final ResourceLocation PYROOVEN =
        texture("processing/gui_pyrooven.png");
    /** Old combination-oven panel (176x186); progress/heat strips and output tank. */
    public static final ResourceLocation FURNACE_COMBINATION =
        texture("processing/gui_furnace_combination.png");
    /** Old precision-assembly panel (176x256); 9 inputs/outputs, two horizontal tanks. */
    public static final ResourceLocation PRECASS =
        texture("processing/gui_precass.png");
    /** Old blast-furnace panel (176x166); fuel bar at u=201 and progress at u=176. */
    public static final ResourceLocation DIFURNACE =
        texture("gui_difurnace.png");
    /** Old assembly-factory panel (256x240); four modules, 8 module tanks + water/LPS. */
    public static final ResourceLocation ASSEMBLY_FACTORY =
        texture("processing/gui_assembly_factory.png");
    /** Old radiorec panel (220x42) + the 18x18 "on" overlay at v=42. */
    public static final ResourceLocation RADIO =
        texture("machine/gui_radio.png");
    /** Old radar panel (216x234); side toggles at u=224, active states at u=238, blips at u=216. */
    public static final ResourceLocation RADAR =
        texture("machine/gui_radar_nt.png");
    /** Old radar slot view (176x184); power bar at v=185, switch-view button at (5,5). */
    public static final ResourceLocation RADAR_LINK =
        texture("machine/gui_radar_link.png");
    /** Old forcefield panel (176x168); energy/health bars at u=176/192, button overlay at (176,52). */
    public static final ResourceLocation FIELD =
        texture("machine/gui_field.png");
    /** Old ZIRNOX panel (203x256); active glow sprites at (220/238,238). */
    public static final ResourceLocation ZIRNOX =
        texture("reactors/gui_zirnox.png");
    /** Old missile-assembly panel (176x222); assemble button sprite at (176,0). */
    public static final ResourceLocation MISSILE_ASSEMBLY =
        texture("gui_missile_assembly.png");
    /** Old launch-table panel (176x222) used by the M2b-1 mast. */
    public static final ResourceLocation LAUNCH_TABLE =
        texture("weapon/gui_launch_table.png");
    /** Old compact-launcher panel (176x222); already present as the small launcher sheet. */
    public static final ResourceLocation COMPACT_LAUNCHER =
        texture("weapon/gui_launch_table_small.png");
    /** Old launch-pad panel (176x236), shared by the small silo and the large erector pad. */
    public static final ResourceLocation LAUNCH_PAD =
        texture("weapon/gui_launch_pad_large.png");
    /** Old rusted silo pad panel (176x236). */
    public static final ResourceLocation LAUNCH_PAD_RUSTED =
        texture("weapon/gui_launch_pad_rusted.png");

    private MachineGuiTextures() {
    }

    private static ResourceLocation texture(String path) {
        return new ResourceLocation(Hbm1201machine.MODID, "textures/gui/" + path);
    }
}
