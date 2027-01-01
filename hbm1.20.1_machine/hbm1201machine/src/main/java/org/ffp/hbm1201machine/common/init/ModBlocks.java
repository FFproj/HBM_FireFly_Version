package org.ffp.hbm1201machine.common.init;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import com.fireflytech.core.api.energy.CableTier;
import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.block.VentBlock;
import org.ffp.hbm1201machine.common.block.GasBlock;
import org.ffp.hbm1201machine.common.block.BoxDuctBlock;
import org.ffp.hbm1201machine.common.block.CableBlock;
import org.ffp.hbm1201machine.common.block.CableBoxBlock;
import org.ffp.hbm1201machine.common.block.CableClassicBlock;
import org.ffp.hbm1201machine.common.block.ExhaustDuctBlock;
import org.ffp.hbm1201machine.common.block.ExhaustPipeAnchorBlock;
import org.ffp.hbm1201machine.common.block.GaugeCableBlock;
import org.ffp.hbm1201machine.common.block.GaugeDuctBlock;
import org.ffp.hbm1201machine.common.block.PaintableCableBlock;
import org.ffp.hbm1201machine.common.block.PaintableDuctBlock;
import org.ffp.hbm1201machine.common.block.PipeAnchorBlock;
import org.ffp.hbm1201machine.common.block.ConveyorBlock;
import org.ffp.hbm1201machine.common.block.PoleSatelliteReceiverBlock;
import org.ffp.hbm1201machine.common.block.PribrisBlock;
import org.ffp.hbm1201machine.common.block.MeltdownGasBlock;
import org.ffp.hbm1201machine.common.block.ThinLayerBlock;
import org.ffp.hbm1201machine.common.block.TurretArtyBlock;
import org.ffp.hbm1201machine.common.block.TurretChekhovBlock;
import org.ffp.hbm1201machine.common.block.TurretFriendlyBlock;
import org.ffp.hbm1201machine.common.block.TurretFritzBlock;
import org.ffp.hbm1201machine.common.block.TurretHowardBlock;
import org.ffp.hbm1201machine.common.block.TurretMaxwellBlock;
import org.ffp.hbm1201machine.common.block.TurretJeremyBlock;
import org.ffp.hbm1201machine.common.block.TurretRichardBlock;
import org.ffp.hbm1201machine.common.block.TurretSentryBlock;
import org.ffp.hbm1201machine.common.block.TurretTauonBlock;
import org.ffp.hbm1201machine.common.block.TurretHimarsBlock;
import org.ffp.hbm1201machine.common.turret.TurretPartBlock;
import org.ffp.hbm1201machine.common.block.CrusherBlock;
import org.ffp.hbm1201machine.common.block.DetectorBlock;
import org.ffp.hbm1201machine.common.block.ElectricFurnaceBlock;
import org.ffp.hbm1201machine.common.block.FluidPipeBlock;
import org.ffp.hbm1201machine.common.block.FlowControlPumpBlock;
import org.ffp.hbm1201machine.common.block.FoundryChannelBlock;
import org.ffp.hbm1201machine.common.block.GeneratorBlock;
import org.ffp.hbm1201machine.common.block.ItemEndpointBlock;
import org.ffp.hbm1201machine.common.block.ItemPipeBlock;
import org.ffp.hbm1201machine.common.block.LegacyBoosterRailBlock;
import org.ffp.hbm1201machine.common.block.LegacyRailBlock;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.block.MissileAssemblyBlock;
import org.ffp.hbm1201machine.common.block.LaunchTableBlock;
import org.ffp.hbm1201machine.common.block.LaunchTablePartBlock;
import org.ffp.hbm1201machine.common.block.MassStorageBlock;
import org.ffp.hbm1201machine.common.reactor.pwr.PwrControllerBlock;
import org.ffp.hbm1201machine.common.reactor.pwr.PwrPartBlock;
import org.ffp.hbm1201machine.common.reactor.fusion.FusionComponentBlock;
import org.ffp.hbm1201machine.common.reactor.fusion.FusionKlystronBlock;
import org.ffp.hbm1201machine.common.reactor.fusion.FusionReceiverBlock;
import org.ffp.hbm1201machine.common.reactor.fusion.FusionStructBlock;
import org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusBlock;
import org.ffp.hbm1201machine.common.block.PestControlBlock;
import org.ffp.hbm1201machine.common.block.PlayerFacingMachineBlock;
import org.ffp.hbm1201machine.common.block.SixWayMachineBlock;
import org.ffp.hbm1201machine.common.block.SlagBlock;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkAutoControlBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkBoilerBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkControlBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkCoolerBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkDisplayBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkHeaterBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkRodBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkLoaderBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkSteamPortBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkStorageBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkStructurePartBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkTerminalBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkGaugeBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkGraphBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkIndicatorBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkKeypadBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkLeverBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkNumitronBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkAutoloaderBlock;
import org.ffp.hbm1201machine.common.ror.RadioTelexBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchControllerBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchCounterBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchLogicBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchReaderBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchReceiverBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchSenderBlock;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Block registry for the machine module. */
public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, Hbm1201machine.MODID);

    // --- RBMK R1: minimal playable column set -------------------------------------------------
    public static final RegistryObject<RbmkColumnBlock> RBMK_BLANK =
        BLOCKS.register("rbmk_blank", () -> new RbmkColumnBlock(RbmkColumnKind.BLANK));
    public static final RegistryObject<RbmkColumnBlock> RBMK_MODERATOR =
        BLOCKS.register("rbmk_moderator", () -> new RbmkColumnBlock(RbmkColumnKind.MODERATOR));
    public static final RegistryObject<RbmkColumnBlock> RBMK_REFLECTOR =
        BLOCKS.register("rbmk_reflector", () -> new RbmkColumnBlock(RbmkColumnKind.REFLECTOR));
    public static final RegistryObject<RbmkColumnBlock> RBMK_ABSORBER =
        BLOCKS.register("rbmk_absorber", () -> new RbmkColumnBlock(RbmkColumnKind.ABSORBER));
    public static final RegistryObject<RbmkRodBlock> RBMK_ROD =
        BLOCKS.register("rbmk_rod", RbmkRodBlock::new);
    public static final RegistryObject<RbmkRodBlock> RBMK_ROD_MOD =
        BLOCKS.register("rbmk_rod_mod", () -> new RbmkRodBlock(true));
    public static final RegistryObject<RbmkRodBlock> RBMK_ROD_REASIM =
        BLOCKS.register("rbmk_rod_reasim", () -> new RbmkRodBlock(false, true));
    public static final RegistryObject<RbmkRodBlock> RBMK_ROD_REASIM_MOD =
        BLOCKS.register("rbmk_rod_reasim_mod", () -> new RbmkRodBlock(true, true));
    public static final RegistryObject<RbmkControlBlock> RBMK_CONTROL =
        BLOCKS.register("rbmk_control", RbmkControlBlock::new);
    public static final RegistryObject<RbmkControlBlock> RBMK_CONTROL_MOD =
        BLOCKS.register("rbmk_control_mod", () -> new RbmkControlBlock(true));
    public static final RegistryObject<RbmkControlBlock> RBMK_CONTROL_REASIM =
        BLOCKS.register("rbmk_control_reasim", () -> new RbmkControlBlock(false, true));
    public static final RegistryObject<RbmkAutoControlBlock> RBMK_CONTROL_REASIM_AUTO =
        BLOCKS.register("rbmk_control_reasim_auto", () -> new RbmkAutoControlBlock(true));
    public static final RegistryObject<RbmkConsoleBlock> RBMK_CONSOLE =
        BLOCKS.register("rbmk_console", RbmkConsoleBlock::new);
    /** Missile line M2a: the six-slot custom-missile assembly bench. */
    public static final RegistryObject<MissileAssemblyBlock> MISSILE_ASSEMBLY =
        BLOCKS.register("machine_missile_assembly", MissileAssemblyBlock::new);
    /** Missile line M2b-1: 3x3 launch table mast and its eight platform cells. */
    public static final RegistryObject<LaunchTableBlock> LAUNCH_TABLE =
        BLOCKS.register("launch_table", LaunchTableBlock::new);
    public static final RegistryObject<LaunchTablePartBlock> LAUNCH_TABLE_PART =
        BLOCKS.register("launch_table_part", LaunchTablePartBlock::new);
    /** Missile line: the old 3x3 compact launcher and its port/plate dummies. */
    public static final RegistryObject<org.ffp.hbm1201machine.common.block.CompactLauncherBlock>
        COMPACT_LAUNCHER =
        BLOCKS.register("compact_launcher",
            org.ffp.hbm1201machine.common.block.CompactLauncherBlock::new);
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.CompactLauncherPartBlock> COMPACT_LAUNCHER_PORT =
        BLOCKS.register("compact_launcher_port",
            () -> new org.ffp.hbm1201machine.common.block.CompactLauncherPartBlock(true));
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.CompactLauncherPartBlock> COMPACT_LAUNCHER_PLATE =
        BLOCKS.register("compact_launcher_plate",
            () -> new org.ffp.hbm1201machine.common.block.CompactLauncherPartBlock(false));
    /** Missile line: the old 3x3 silo pad (small launch_pad) and its dummies. */
    public static final RegistryObject<org.ffp.hbm1201machine.common.block.LaunchPadBlock>
        LAUNCH_PAD = BLOCKS.register("launch_pad",
            org.ffp.hbm1201machine.common.block.LaunchPadBlock::new);
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.LaunchPadPartBlock> LAUNCH_PAD_PORT =
        BLOCKS.register("launch_pad_port",
            () -> new org.ffp.hbm1201machine.common.block.LaunchPadPartBlock(true));
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.LaunchPadPartBlock> LAUNCH_PAD_PLATE =
        BLOCKS.register("launch_pad_plate",
            () -> new org.ffp.hbm1201machine.common.block.LaunchPadPartBlock(false));
    /** Missile line: the old 9x9 erector pad and its eighty deck cells. */
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.LaunchPadLargeBlock> LAUNCH_PAD_LARGE =
        BLOCKS.register("launch_pad_large",
            org.ffp.hbm1201machine.common.block.LaunchPadLargeBlock::new);
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.LaunchPadPartBlock> LAUNCH_PAD_LARGE_PORT =
        BLOCKS.register("launch_pad_large_port",
            () -> new org.ffp.hbm1201machine.common.block.LaunchPadPartBlock(true, true));
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.LaunchPadPartBlock> LAUNCH_PAD_LARGE_PART =
        BLOCKS.register("launch_pad_large_part",
            () -> new org.ffp.hbm1201machine.common.block.LaunchPadPartBlock(false, true));
    /** Missile line: the old 3x3 rusted silo pad and its corner/plate cells. */
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.LaunchPadRustedBlock> LAUNCH_PAD_RUSTED =
        BLOCKS.register("launch_pad_rusted",
            org.ffp.hbm1201machine.common.block.LaunchPadRustedBlock::new);
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.LaunchPadRustedPartBlock>
        LAUNCH_PAD_RUSTED_CORNER =
        BLOCKS.register("launch_pad_rusted_corner",
            () -> new org.ffp.hbm1201machine.common.block.LaunchPadRustedPartBlock(true));
    public static final RegistryObject<
        org.ffp.hbm1201machine.common.block.LaunchPadRustedPartBlock>
        LAUNCH_PAD_RUSTED_PLATE =
        BLOCKS.register("launch_pad_rusted_plate",
            () -> new org.ffp.hbm1201machine.common.block.LaunchPadRustedPartBlock(false));
    /** Invisible structure cell of the old console / crane-console dummyable volumes. */
    public static final RegistryObject<RbmkStructurePartBlock> RBMK_STRUCTURE_PART =
        BLOCKS.register("rbmk_structure_part", RbmkStructurePartBlock::new);
    public static final RegistryObject<RbmkBoilerBlock> RBMK_BOILER =
        BLOCKS.register("rbmk_boiler", RbmkBoilerBlock::new);
    public static final RegistryObject<RbmkCoolerBlock> RBMK_COOLER =
        BLOCKS.register("rbmk_cooler", RbmkCoolerBlock::new);
    public static final RegistryObject<RbmkHeaterBlock> RBMK_HEATER =
        BLOCKS.register("rbmk_heater", RbmkHeaterBlock::new);
    public static final RegistryObject<RbmkAutoControlBlock> RBMK_CONTROL_AUTO =
        BLOCKS.register("rbmk_control_auto", RbmkAutoControlBlock::new);
    public static final RegistryObject<RbmkSteamPortBlock> RBMK_STEAM_INLET =
        BLOCKS.register("rbmk_steam_inlet", () -> new RbmkSteamPortBlock(true));
    public static final RegistryObject<RbmkSteamPortBlock> RBMK_STEAM_OUTLET =
        BLOCKS.register("rbmk_steam_outlet", () -> new RbmkSteamPortBlock(false));
    public static final RegistryObject<PribrisBlock> PRIBRIS =
        BLOCKS.register("pribris", () -> new PribrisBlock(PribrisBlock.Kind.BLANK));
    public static final RegistryObject<PribrisBlock> PRIBRIS_BURNING =
        BLOCKS.register("pribris_burning", () -> new PribrisBlock(PribrisBlock.Kind.BURNING));
    public static final RegistryObject<PribrisBlock> PRIBRIS_RADIATING =
        BLOCKS.register("pribris_radiating", () -> new PribrisBlock(PribrisBlock.Kind.RADIATING));
    public static final RegistryObject<PribrisBlock> PRIBRIS_DIGAMMA =
        BLOCKS.register("pribris_digamma", () -> new PribrisBlock(PribrisBlock.Kind.DIGAMMA));
    public static final RegistryObject<MeltdownGasBlock> MELTDOWN_GAS =
        BLOCKS.register("gas_meltdown", MeltdownGasBlock::new);

    /** Old {@code BlockGasBase} family (chlorine, coal dust, asbestos, monoxide, ...). */
    public static final Map<String, RegistryObject<Block>> GAS_BLOCKS = registerGasBlocks();

    private static Map<String, RegistryObject<Block>> registerGasBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        gas(map, "chlorine_gas", GasBlock.Kind.CHLORINE);
        gas(map, "gas_coal", GasBlock.Kind.COAL);
        gas(map, "gas_asbestos", GasBlock.Kind.ASBESTOS);
        gas(map, "gas_monoxide", GasBlock.Kind.MONOXIDE);
        gas(map, "gas_flammable", GasBlock.Kind.FLAMMABLE);
        gas(map, "gas_explosive", GasBlock.Kind.EXPLOSIVE);
        gas(map, "gas_radon_tomb", GasBlock.Kind.RADON_TOMB);
        return map;
    }

    private static void gas(Map<String, RegistryObject<Block>> map, String id,
                            GasBlock.Kind kind) {
        map.put(id, BLOCKS.register(id, () -> new GasBlock(kind)));
    }

    /** Old redstone-powered vents and the chlorine seal. */
    public static final Map<String, RegistryObject<Block>> VENT_BLOCKS = registerVentBlocks();

    private static Map<String, RegistryObject<Block>> registerVentBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        map.put("vent_chlorine", BLOCKS.register("vent_chlorine",
            () -> new VentBlock(VentBlock.Kind.CHLORINE)));
        map.put("vent_cloud", BLOCKS.register("vent_cloud",
            () -> new VentBlock(VentBlock.Kind.CLOUD)));
        map.put("vent_pink_cloud", BLOCKS.register("vent_pink_cloud",
            () -> new VentBlock(VentBlock.Kind.PINK)));
        map.put("vent_chlorine_seal", BLOCKS.register("vent_chlorine_seal",
            () -> new VentBlock(VentBlock.Kind.SEAL)));
        return map;
    }
    public static final RegistryObject<Block> BLOCK_FOAM =
        BLOCKS.register("block_foam", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.SNOW).strength(0.5F, 0.0F).sound(SoundType.SNOW)));
    public static final RegistryObject<ThinLayerBlock> FOAM_LAYER =
        BLOCKS.register("foam_layer",
            () -> new ThinLayerBlock(MapColor.SNOW, SoundType.SNOW));
    public static final RegistryObject<ThinLayerBlock> SAND_BORON_LAYER =
        BLOCKS.register("sand_boron_layer",
            () -> new ThinLayerBlock(MapColor.SAND, SoundType.SAND));
    public static final RegistryObject<RbmkCraneConsoleBlock> RBMK_CRANE_CONSOLE =
        BLOCKS.register("rbmk_crane_console", RbmkCraneConsoleBlock::new);
    public static final RegistryObject<RbmkLoaderBlock> RBMK_LOADER =
        BLOCKS.register("rbmk_loader", RbmkLoaderBlock::new);
    public static final RegistryObject<RbmkStorageBlock> RBMK_STORAGE =
        BLOCKS.register("rbmk_storage", RbmkStorageBlock::new);
    public static final RegistryObject<RbmkOutgasserBlock> RBMK_OUTGASSER =
        BLOCKS.register("rbmk_outgasser", RbmkOutgasserBlock::new);
    public static final RegistryObject<RbmkGaugeBlock> RBMK_GAUGE =
        BLOCKS.register("rbmk_gauge", RbmkGaugeBlock::new);
    public static final RegistryObject<RbmkIndicatorBlock> RBMK_INDICATOR =
        BLOCKS.register("rbmk_indicator", RbmkIndicatorBlock::new);
    public static final RegistryObject<RbmkNumitronBlock> RBMK_NUMITRON =
        BLOCKS.register("rbmk_numitron", RbmkNumitronBlock::new);
    public static final RegistryObject<RbmkGraphBlock> RBMK_GRAPH =
        BLOCKS.register("rbmk_graph", RbmkGraphBlock::new);
    public static final RegistryObject<RbmkKeypadBlock> RBMK_KEYPAD =
        BLOCKS.register("rbmk_key_pad", RbmkKeypadBlock::new);
    public static final RegistryObject<RbmkLeverBlock> RBMK_LEVER =
        BLOCKS.register("rbmk_lever", RbmkLeverBlock::new);
    public static final RegistryObject<RbmkDisplayBlock> RBMK_DISPLAY =
        BLOCKS.register("rbmk_display", RbmkDisplayBlock::new);
    public static final RegistryObject<RbmkTerminalBlock> RBMK_TERMINAL =
        BLOCKS.register("rbmk_terminal", RbmkTerminalBlock::new);
    public static final RegistryObject<RbmkAutoloaderBlock> RBMK_AUTOLOADER =
        BLOCKS.register("rbmk_autoloader", RbmkAutoloaderBlock::new);

    // --- PWR (R1): controller + ten player-placed shell/interior blocks + the assembled proxy ---
    public static final RegistryObject<PwrControllerBlock> PWR_CONTROLLER =
        BLOCKS.register("pwr_controller", PwrControllerBlock::new);
    public static final RegistryObject<PwrPartBlock> PWR_BLOCK =
        BLOCKS.register("pwr_block", PwrPartBlock::new);
    public static final RegistryObject<Block> PWR_CASING = pwrSimpleBlock("pwr_casing");
    public static final RegistryObject<Block> PWR_REFLECTOR = pwrSimpleBlock("pwr_reflector");
    public static final RegistryObject<Block> PWR_PORT = pwrSimpleBlock("pwr_port");
    public static final RegistryObject<Block> PWR_FUEL = pwrSimpleBlock("pwr_fuel");
    public static final RegistryObject<Block> PWR_CONTROL = pwrSimpleBlock("pwr_control");
    public static final RegistryObject<Block> PWR_CHANNEL = pwrSimpleBlock("pwr_channel");
    public static final RegistryObject<Block> PWR_HEATEX = pwrSimpleBlock("pwr_heatex");
    public static final RegistryObject<Block> PWR_HEATSINK = pwrSimpleBlock("pwr_heatsink");
    public static final RegistryObject<Block> PWR_NEUTRON_SOURCE =
        pwrSimpleBlock("pwr_neutron_source");

    private static RegistryObject<Block> pwrSimpleBlock(String id) {
        return BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(5.0F, 10.0F)));
    }

    // --- Fusion (R2a): shell component, structure core, torus and the ignition loop -------------
    public static final RegistryObject<FusionComponentBlock> FUSION_COMPONENT =
        BLOCKS.register("fusion_component", FusionComponentBlock::new);
    public static final RegistryObject<FusionTorusBlock> FUSION_TORUS =
        BLOCKS.register("fusion_torus", FusionTorusBlock::new);
    public static final RegistryObject<FusionStructBlock> FUSION_STRUCT =
        BLOCKS.register("struct_torus_core", FusionStructBlock::new);
    public static final RegistryObject<FusionKlystronBlock> FUSION_KLYSTRON =
        BLOCKS.register("fusion_klystron", () -> new FusionKlystronBlock(false));
    public static final RegistryObject<FusionKlystronBlock> FUSION_KLYSTRON_CREATIVE =
        BLOCKS.register("fusion_klystron_creative", () -> new FusionKlystronBlock(true));
    public static final RegistryObject<FusionReceiverBlock> FUSION_COLLECTOR =
        BLOCKS.register("fusion_collector",
            () -> new FusionReceiverBlock(FusionReceiverBlock.Kind.COLLECTOR));
    public static final RegistryObject<FusionReceiverBlock> FUSION_COUPLER =
        BLOCKS.register("fusion_coupler",
            () -> new FusionReceiverBlock(FusionReceiverBlock.Kind.COUPLER));
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.fusion
        .FusionBreederBlock> FUSION_BREEDER =
        BLOCKS.register("fusion_breeder",
            org.ffp.hbm1201machine.common.reactor.fusion.FusionBreederBlock::new);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.fusion
        .FusionBoilerBlock> FUSION_BOILER =
        BLOCKS.register("fusion_boiler",
            org.ffp.hbm1201machine.common.reactor.fusion.FusionBoilerBlock::new);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.fusion
        .FusionMhdtBlock> FUSION_MHDT =
        BLOCKS.register("fusion_mhdt",
            org.ffp.hbm1201machine.common.reactor.fusion.FusionMhdtBlock::new);

    // --- Albion particle accelerator (PA): six components, one block each ----------------------
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.albion.PaBlock>
        PA_SOURCE = paBlock("pa_source",
            org.ffp.hbm1201machine.common.reactor.albion.PaKind.SOURCE);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.albion.PaBlock>
        PA_BEAMLINE = paBlock("pa_beamline",
            org.ffp.hbm1201machine.common.reactor.albion.PaKind.BEAMLINE);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.albion.PaBlock>
        PA_RFC = paBlock("pa_rfc",
            org.ffp.hbm1201machine.common.reactor.albion.PaKind.RFC);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.albion.PaBlock>
        PA_QUADRUPOLE = paBlock("pa_quadrupole",
            org.ffp.hbm1201machine.common.reactor.albion.PaKind.QUADRUPOLE);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.albion.PaBlock>
        PA_DIPOLE = paBlock("pa_dipole",
            org.ffp.hbm1201machine.common.reactor.albion.PaKind.DIPOLE);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.albion.PaBlock>
        PA_DETECTOR = paBlock("pa_detector",
            org.ffp.hbm1201machine.common.reactor.albion.PaKind.DETECTOR);

    private static RegistryObject<org.ffp.hbm1201machine.common.reactor.albion.PaBlock> paBlock(
        String id, org.ffp.hbm1201machine.common.reactor.albion.PaKind kind) {
        return BLOCKS.register(id,
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaBlock(kind));
    }

    // --- Watz (R3) -----------------------------------------------------------------------------
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.watz.WatzBlock>
        WATZ = BLOCKS.register("watz",
            org.ffp.hbm1201machine.common.reactor.watz.WatzBlock::new);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.watz
        .WatzStructBlock> WATZ_STRUCT =
        BLOCKS.register("struct_watz_core",
            org.ffp.hbm1201machine.common.reactor.watz.WatzStructBlock::new);
    public static final RegistryObject<Block> WATZ_ELEMENT = watzPart("watz_element");
    public static final RegistryObject<Block> WATZ_COOLER = watzPart("watz_cooler");
    public static final RegistryObject<Block> WATZ_END = watzPart("watz_end");
    public static final RegistryObject<Block> WATZ_PUMP = watzPart("watz_pump");

    private static RegistryObject<Block> watzPart(String id) {
        return BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(5.0F, 10.0F)));
    }

    // --- ICF (R4) ------------------------------------------------------------------------------
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.icf.IcfBlock> ICF =
        BLOCKS.register("icf", org.ffp.hbm1201machine.common.reactor.icf.IcfBlock::new);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.icf.IcfControllerBlock>
        ICF_CONTROLLER = BLOCKS.register("icf_controller",
            org.ffp.hbm1201machine.common.reactor.icf.IcfControllerBlock::new);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.icf.IcfPressBlock>
        ICF_PRESS = BLOCKS.register("machine_icf_press",
            org.ffp.hbm1201machine.common.reactor.icf.IcfPressBlock::new);
    public static final RegistryObject<Block> ICF_COMPONENT = icfPart("icf_component");
    public static final RegistryObject<Block> ICF_COMPONENT_VESSEL =
        icfPart("icf_component_vessel");
    public static final RegistryObject<Block> ICF_COMPONENT_VESSEL_WELDED =
        icfPart("icf_component_vessel_welded");
    public static final RegistryObject<Block> ICF_COMPONENT_STRUCTURE =
        icfPart("icf_component_structure");
    public static final RegistryObject<Block> ICF_COMPONENT_STRUCTURE_BOLTED =
        icfPart("icf_component_structure_bolted");
    public static final RegistryObject<Block> ICF_LASER_COMPONENT =
        icfPart("icf_laser_component");
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.icf
        .IcfLaserPortBlock> ICF_LASER_PORT = BLOCKS.register("icf_laser_port",
            org.ffp.hbm1201machine.common.reactor.icf.IcfLaserPortBlock::new);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.icf.IcfFillBlock>
        ICF_FILL = BLOCKS.register("icf_fill",
            org.ffp.hbm1201machine.common.reactor.icf.IcfFillBlock::new);
    public static final RegistryObject<Block> ICF_LASER_CELL = icfPart("icf_laser_cell");
    public static final RegistryObject<Block> ICF_LASER_EMITTER = icfPart("icf_laser_emitter");
    public static final RegistryObject<Block> ICF_LASER_CAPACITOR =
        icfPart("icf_laser_capacitor");
    public static final RegistryObject<Block> ICF_LASER_TURBO = icfPart("icf_laser_turbo");
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.icf.IcfProxyBlock>
        ICF_BLOCK = BLOCKS.register("icf_block",
            org.ffp.hbm1201machine.common.reactor.icf.IcfProxyBlock::new);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.icf.IcfStructBlock>
        ICF_STRUCT = BLOCKS.register("struct_icf_core",
            org.ffp.hbm1201machine.common.reactor.icf.IcfStructBlock::new);

    private static RegistryObject<Block> icfPart(String id) {
        return BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(5.0F, 10.0F)));
    }

    // --- Turrets --------------------------------------------------------------------------------
    public static final RegistryObject<TurretChekhovBlock> TURRET_CHEKHOV =
        BLOCKS.register("turret_chekhov", TurretChekhovBlock::new);
    public static final RegistryObject<TurretSentryBlock> TURRET_SENTRY =
        BLOCKS.register("turret_sentry", TurretSentryBlock::new);
    public static final RegistryObject<TurretFritzBlock> TURRET_FRITZ =
        BLOCKS.register("turret_fritz", TurretFritzBlock::new);
    public static final RegistryObject<TurretRichardBlock> TURRET_RICHARD =
        BLOCKS.register("turret_richard", TurretRichardBlock::new);
    public static final RegistryObject<TurretJeremyBlock> TURRET_JEREMY =
        BLOCKS.register("turret_jeremy", TurretJeremyBlock::new);
    public static final RegistryObject<TurretFriendlyBlock> TURRET_FRIENDLY =
        BLOCKS.register("turret_friendly", TurretFriendlyBlock::new);
    public static final RegistryObject<TurretHowardBlock> TURRET_HOWARD =
        BLOCKS.register("turret_howard", TurretHowardBlock::new);
    public static final RegistryObject<TurretMaxwellBlock> TURRET_MAXWELL =
        BLOCKS.register("turret_maxwell", TurretMaxwellBlock::new);
    public static final RegistryObject<TurretTauonBlock> TURRET_TAUON =
        BLOCKS.register("turret_tauon", TurretTauonBlock::new);
    public static final RegistryObject<TurretHimarsBlock> TURRET_HIMARS =
        BLOCKS.register("turret_himars", TurretHimarsBlock::new);
    /** Dummy cells of the 2x2 turret; no item, no block entity. */
    public static final RegistryObject<TurretPartBlock> TURRET_PART =
        BLOCKS.register("turret_part", TurretPartBlock::new);
    public static final RegistryObject<TurretArtyBlock> TURRET_ARTY =
        BLOCKS.register("turret_arty", TurretArtyBlock::new);
    /** Dummy cells of the 4x4 artillery turret; no item, no block entity. */
    public static final RegistryObject<org.ffp.hbm1201machine.common.turret.TurretLargePartBlock>
        TURRET_PART_LARGE =
        BLOCKS.register("turret_part_large",
            org.ffp.hbm1201machine.common.turret.TurretLargePartBlock::new);

    // --- DFC (R5) ------------------------------------------------------------------------------
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlock>
        DFC_CORE = BLOCKS.register("dfc_core",
            org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlock::new);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.dfc.DfcEmitterBlock>
        DFC_EMITTER = BLOCKS.register("dfc_emitter",
            org.ffp.hbm1201machine.common.reactor.dfc.DfcEmitterBlock::new);
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock>
        DFC_INJECTOR = BLOCKS.register("dfc_injector",
            () -> new org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock(
                org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock.Kind.INJECTOR));
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock>
        DFC_STABILIZER = BLOCKS.register("dfc_stabilizer",
            () -> new org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock(
                org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock.Kind.STABILIZER));
    public static final RegistryObject<org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock>
        DFC_RECEIVER = BLOCKS.register("dfc_receiver",
            () -> new org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock(
                org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock.Kind.RECEIVER));

    // --- Legacy Chicago Pile (graphite) --------------------------------------------------------
    public static final RegistryObject<Block> GRAPHITE = legacyGraphite("block_graphite");
    public static final RegistryObject<Block> GRAPHITE_DRILLED =
        legacyGraphite("block_graphite_drilled");
    public static final RegistryObject<Block> GRAPHITE_FUEL = legacyGraphite("block_graphite_fuel");
    public static final RegistryObject<Block> GRAPHITE_PLUTONIUM =
        legacyGraphite("block_graphite_plutonium");
    public static final RegistryObject<Block> GRAPHITE_SOURCE =
        legacyGraphite("block_graphite_source");
    public static final RegistryObject<Block> GRAPHITE_ROD = legacyGraphite("block_graphite_rod");
    public static final RegistryObject<Block> GRAPHITE_LITHIUM =
        legacyGraphite("block_graphite_lithium");
    public static final RegistryObject<Block> GRAPHITE_TRITIUM =
        legacyGraphite("block_graphite_tritium");
    public static final RegistryObject<Block> GRAPHITE_DETECTOR =
        legacyGraphite("block_graphite_detector");

    private static RegistryObject<Block> legacyGraphite(String id) {
        return BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(5.0F, 10.0F)));
    }

    // --- ROR torches: the old reader/controller bridge between RBMK columns and RTTY ----------
    public static final RegistryObject<RadioTorchReaderBlock> RADIO_TORCH_READER =
        BLOCKS.register("radio_torch_reader", RadioTorchReaderBlock::new);
    public static final RegistryObject<RadioTorchControllerBlock> RADIO_TORCH_CONTROLLER =
        BLOCKS.register("radio_torch_controller", RadioTorchControllerBlock::new);
    public static final RegistryObject<RadioTorchSenderBlock> RADIO_TORCH_SENDER =
        BLOCKS.register("radio_torch_sender", RadioTorchSenderBlock::new);
    public static final RegistryObject<RadioTorchReceiverBlock> RADIO_TORCH_RECEIVER =
        BLOCKS.register("radio_torch_receiver", RadioTorchReceiverBlock::new);
    public static final RegistryObject<RadioTorchCounterBlock> RADIO_TORCH_COUNTER =
        BLOCKS.register("radio_torch_counter", RadioTorchCounterBlock::new);
    public static final RegistryObject<RadioTorchLogicBlock> RADIO_TORCH_LOGIC =
        BLOCKS.register("radio_torch_logic", RadioTorchLogicBlock::new);
    public static final RegistryObject<RadioTelexBlock> RADIO_TELEX =
        BLOCKS.register("radio_telex", RadioTelexBlock::new);

    /** Burns solid fuel into a native FE buffer (see {@link GeneratorBlock}). */
    public static final RegistryObject<GeneratorBlock> GENERATOR = BLOCKS.register("generator", GeneratorBlock::new);

    /** FE-powered smelter running vanilla smelting recipes (see {@link ElectricFurnaceBlock}). */
    public static final RegistryObject<ElectricFurnaceBlock> ELECTRIC_FURNACE =
        BLOCKS.register("electric_furnace", ElectricFurnaceBlock::new);

    /** FE conduits between generators and machines (see {@link CableBlock}). */
    public static final RegistryObject<CableBlock> CABLE =
        BLOCKS.register("cable", () -> new CableBlock(CableTier.LV));
    public static final RegistryObject<CableBlock> CABLE_MV =
        BLOCKS.register("cable_mv", () -> new CableBlock(CableTier.MV));
    public static final RegistryObject<CableBlock> CABLE_HV =
        BLOCKS.register("cable_hv", () -> new CableBlock(CableTier.HV));
    public static final RegistryObject<CableBlock> CABLE_EV =
        BLOCKS.register("cable_ev", () -> new CableBlock(CableTier.EV));

    /** Old classic cable skin (LV conductor). */
    public static final RegistryObject<CableClassicBlock> CABLE_CLASSIC =
        BLOCKS.register("red_cable_classic", CableClassicBlock::new);

    /** Old PowerCableBox: five sizes. */
    @SuppressWarnings("unchecked")
    public static final RegistryObject<CableBoxBlock>[] CABLE_BOXES =
        new RegistryObject[5];

    static {
        for (int size = 0; size < 5; size++) {
            final int s = size;
            CABLE_BOXES[s] = BLOCKS.register("red_cable_box_" + s,
                () -> new CableBoxBlock(s));
        }
    }

    /** FE-powered crusher: raw ore -> dust (see {@link CrusherBlock}). */
    public static final RegistryObject<CrusherBlock> CRUSHER = BLOCKS.register("crusher", CrusherBlock::new);

    /** Water pipe: zero-buffer conduit of the HBM fluid net (see {@link FluidPipeBlock}). */
    public static final RegistryObject<FluidPipeBlock> FLUID_PIPE =
        BLOCKS.register("fluid_pipe", FluidPipeBlock::new);

    /** Old {@code FluidDuctBox}: 3 materials × 5 sizes, indexed [material][size]. */
    @SuppressWarnings("unchecked")
    public static final RegistryObject<BoxDuctBlock>[][] BOX_DUCTS =
        new RegistryObject[3][5];

    static {
        String[] materials = {"silver", "copper", "white"};
        for (int material = 0; material < materials.length; material++) {
            for (int size = 0; size < 5; size++) {
                final int m = material;
                final int s = size;
                BOX_DUCTS[m][s] = BLOCKS.register(
                    "fluid_duct_box_" + materials[m] + "_" + s,
                    () -> new BoxDuctBlock(m, s));
            }
        }
    }

    /** Old {@code FluidDuctBoxExhaust}: five sizes, smoke-only default filter. */
    @SuppressWarnings("unchecked")
    public static final RegistryObject<ExhaustDuctBlock>[] EXHAUST_DUCTS =
        new RegistryObject[5];

    static {
        for (int size = 0; size < 5; size++) {
            final int s = size;
            EXHAUST_DUCTS[s] = BLOCKS.register("fluid_duct_exhaust_" + s,
                () -> new ExhaustDuctBlock(s));
        }
    }

    /** Old single-face pipe anchors (local endpoint; remote 10 m links not ported yet). */
    public static final RegistryObject<PipeAnchorBlock> PIPE_ANCHOR =
        BLOCKS.register("pipe_anchor", PipeAnchorBlock::new);
    public static final RegistryObject<ExhaustPipeAnchorBlock> EXHAUST_PIPE_ANCHOR =
        BLOCKS.register("exhaust_pipe_anchor", ExhaustPipeAnchorBlock::new);

    /** Full-cube gauge/paintable fluid duct and cable variants. */
    public static final RegistryObject<GaugeDuctBlock> GAUGE_DUCT =
        BLOCKS.register("fluid_duct_gauge", GaugeDuctBlock::new);
    public static final RegistryObject<PaintableDuctBlock> PAINTABLE_DUCT =
        BLOCKS.register("fluid_duct_paintable", PaintableDuctBlock::new);
    public static final RegistryObject<GaugeCableBlock> GAUGE_CABLE =
        BLOCKS.register("red_cable_gauge", GaugeCableBlock::new);
    public static final RegistryObject<PaintableCableBlock> PAINTABLE_CABLE =
        BLOCKS.register("red_cable_paintable", PaintableCableBlock::new);

    /** Active inline fluid pump: two halves, throughput/pressure GUI (分析/210). */
    public static final RegistryObject<FlowControlPumpBlock> FLOW_CONTROL_PUMP =
        BLOCKS.register("flow_control_pump", FlowControlPumpBlock::new);

    /** Pneumatic item pipe (N1): connectivity-only conduit (see {@link ItemPipeBlock}). */
    public static final RegistryObject<ItemPipeBlock> ITEM_PIPE =
        BLOCKS.register("item_pipe", ItemPipeBlock::new);

    /** Item endpoint (N1): extractor/inserter next to a container (see {@link ItemEndpointBlock}). */
    public static final RegistryObject<ItemEndpointBlock> ITEM_ENDPOINT =
        BLOCKS.register("item_endpoint", ItemEndpointBlock::new);

    /** Dynamic molten slag pool (old {@code BlockDynamicSlag}); flows and returns scrap. */
    public static final RegistryObject<SlagBlock> SLAG = BLOCKS.register("slag", SlagBlock::new);

    /**
     * Old {@code press_preheater}: a plain block with no tile entity. The solid-fuel press checks
     * for it on any adjacent face and accelerates four times faster.
     */
    public static final RegistryObject<Block> PRESS_PREHEATER = BLOCKS.register("press_preheater",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f)));

    /**
     * Old rail family ({@code RailGeneric}/{@code RailBooster}): vanilla rail semantics, so they
     * are real {@link net.minecraft.world.level.block.RailBlock}s rather than machine blocks.
     */
    public static final Map<String, RegistryObject<LegacyRailBlock>> RAILS = registerRails();

    /** Ids that live in {@link #RAILS} instead of {@link #MACHINES}. */
    private static final Set<String> RAIL_IDS = RAILS.keySet();

    /** Skeleton-landed machine batch: registry id -> block, in {@link MachineRegistry} order. */
    public static final Map<String, RegistryObject<MachineBlock>> MACHINES = registerMachines();

    /** Sliced large-machine part blocks: machine id -> block (only machines with a slice manifest). */
    public static final Map<String, RegistryObject<SlicedMachinePartBlock>> SLICED_PARTS = registerSlicedParts();

    /** Classic straight conveyor belt (not a machine-registry entry). */
    public static final RegistryObject<Block> CONVEYOR = BLOCKS.register("conveyor",
        ConveyorBlock::new);

    /** Decorative satellite dish (old DecoPoleSatelliteReceiver). */
    public static final RegistryObject<Block> POLE_SATELLITE_RECEIVER =
        BLOCKS.register("pole_satellite_receiver", PoleSatelliteReceiverBlock::new);

    /** Decorative UF6/PUF6 storage tanks (old MachineUF6Tank/MachinePuF6Tank). */
    public static final RegistryObject<Block> UF6_TANK = BLOCKS.register("machine_uf6_tank",
        () -> new org.ffp.hbm1201machine.common.block.LegacyTankBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0F, 10.0F)
                .noOcclusion().dynamicShape()));
    public static final RegistryObject<Block> PUF6_TANK = BLOCKS.register("machine_puf6_tank",
        () -> new org.ffp.hbm1201machine.common.block.LegacyTankBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0F, 10.0F)
                .noOcclusion().dynamicShape()));

    private static Map<String, RegistryObject<LegacyRailBlock>> registerRails() {
        Map<String, RegistryObject<LegacyRailBlock>> map = new LinkedHashMap<>();
        // Old RailGeneric: wood 0.2 (axe), narrow 0.4, highspeed 1.0 inflexible; booster 1.0.
        map.put("rail_wood", BLOCKS.register("rail_wood",
            () -> new LegacyRailBlock(railProperties(SoundType.WOOD), 0.2F, true)));
        map.put("rail_narrow", BLOCKS.register("rail_narrow",
            () -> new LegacyRailBlock(railProperties(SoundType.METAL), 0.4F, true)));
        map.put("rail_highspeed", BLOCKS.register("rail_highspeed",
            () -> new LegacyRailBlock(railProperties(SoundType.METAL), 1.0F, false)));
        map.put("rail_booster", BLOCKS.register("rail_booster",
            () -> new LegacyBoosterRailBlock(railProperties(SoundType.METAL))));
        return map;
    }

    private static BlockBehaviour.Properties railProperties(SoundType sound) {
        return BlockBehaviour.Properties.of()
            .noCollission()
            .strength(5.0F, 10.0F)
            .sound(sound)
            .requiresCorrectToolForDrops();
    }

    public static final RegistryObject<Block> CRATE_CAN = BLOCKS.register("crate_can",
        () -> new org.ffp.hbm1201machine.common.block.CanCrateBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F, 2.5F)
                .noOcclusion()));
    public static final RegistryObject<Block> CRATE_JUNGLE = BLOCKS.register("crate_jungle",
        () -> new org.ffp.hbm1201machine.common.block.JungleCrateBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0F, 2.5F)
                .noOcclusion()));

    public static final RegistryObject<Block> DOOR_METAL = BLOCKS.register("door_metal",
        () -> new net.minecraft.world.level.block.DoorBlock(doorProperties(), net.minecraft.world.level.block.state.properties.BlockSetType.STONE));
    public static final RegistryObject<Block> DOOR_OFFICE = BLOCKS.register("door_office",
        () -> new net.minecraft.world.level.block.DoorBlock(doorProperties(), net.minecraft.world.level.block.state.properties.BlockSetType.STONE));
    public static final RegistryObject<Block> DOOR_BUNKER = BLOCKS.register("door_bunker",
        () -> new net.minecraft.world.level.block.DoorBlock(doorProperties(), net.minecraft.world.level.block.state.properties.BlockSetType.STONE));
    public static final RegistryObject<Block> DOOR_RED = BLOCKS.register("door_red",
        () -> new net.minecraft.world.level.block.DoorBlock(doorProperties(), net.minecraft.world.level.block.state.properties.BlockSetType.STONE));

    /** Decorative metal blocks (old deco_* family). */
    public static final Map<String, RegistryObject<Block>> DECO_BLOCKS = registerDecoBlocks();

    private static Map<String, RegistryObject<Block>> registerDecoBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"deco_aluminium", "deco_beryllium", "deco_lead",
                "deco_red_copper", "deco_rusty_steel", "deco_steel", "deco_titanium",
                "deco_tungsten"}) {
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(5.0F, 10.0F))));
        }
        return map;
    }

    /** Legacy glass family: translucent, some light-emitting. */
    public static final Map<String, RegistryObject<Block>> GLASS_BLOCKS = registerGlassBlocks();

    private static Map<String, RegistryObject<Block>> registerGlassBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"glass_boron", "glass_lead", "glass_uranium",
                "glass_trinitite", "glass_polonium", "glass_ash", "glass_quartz",
                "glass_polarized"}) {
            boolean lit = id.equals("glass_uranium") || id.equals("glass_trinitite")
                || id.equals("glass_polonium");
            float strength = id.equals("glass_ash") ? 3.0F : 0.3F;
            BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.NONE).strength(strength, strength)
                .sound(SoundType.GLASS).noOcclusion();
            if (lit) props.lightLevel(state -> 5);
            map.put(id, BLOCKS.register(id, () -> new Block(props)));
        }
        return map;
    }

    public static final RegistryObject<Block> DECO_COMPUTER = BLOCKS.register("deco_computer",
        () -> new org.ffp.hbm1201machine.common.block.FacingDecoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0F, 10.0F)
                .noOcclusion(),
            Block.box(2.0D, 0.0D, 0.0D, 14.0D, 14.0D, 16.0D)));
    public static final RegistryObject<Block> TAPE_RECORDER = BLOCKS.register("tape_recorder",
        () -> new org.ffp.hbm1201machine.common.block.FacingDecoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0F, 15.0F)
                .noOcclusion(),
            Block.box(0.0D, 0.0D, 0.0D, 14.0D, 16.0D, 16.0D)));

    /** CRT and toaster variants (old metadata subtypes split into separate blocks). */
    public static final Map<String, RegistryObject<Block>> DECO_VARIANTS = registerDecoVariants();

    private static Map<String, RegistryObject<Block>> registerDecoVariants() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"deco_crt", "deco_crt_broken", "deco_crt_blinking",
                "deco_crt_bsod", "deco_toaster", "deco_toaster_steel", "deco_toaster_wood"}) {
            boolean toaster = id.startsWith("deco_toaster");
            map.put(id, BLOCKS.register(id,
                () -> new org.ffp.hbm1201machine.common.block.FacingDecoBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                        .strength(5.0F, 10.0F).noOcclusion(),
                    toaster ? Block.box(6.0D, 0.0D, 3.0D, 10.0D, 5.0D, 12.0D) : null)));
        }
        return map;
    }

    /** Gneiss / laboratory decoration and the tritium lamps (old gneiss_*, tile_lab, lamp_*). */
    public static final Map<String, RegistryObject<Block>> DECO_STONE_BLOCKS =
        registerDecoStoneBlocks();

    private static Map<String, RegistryObject<Block>> registerDecoStoneBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"gneiss_tile", "gneiss_brick", "gneiss_chiseled",
                "tile_lab", "tile_lab_cracked", "tile_lab_broken"}) {
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE))));
        }
        for (String id : new String[]{"lamp_tritium_green_off", "lamp_tritium_blue_off",
                "lamp_tritium_green_on", "lamp_tritium_blue_on"}) {
            boolean lit = id.endsWith("_on");
            BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.GLASS);
            if (lit) props.lightLevel(state -> 15);
            map.put(id, BLOCKS.register(id, () -> new Block(props)));
        }
        return map;
    }

    /** Basalt decoration family (old basalt + polished/brick/tiles). */
    public static final Map<String, RegistryObject<Block>> BASALT_BLOCKS = registerBasaltBlocks();

    private static Map<String, RegistryObject<Block>> registerBasaltBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"basalt", "basalt_smooth", "basalt_polished",
                "basalt_brick", "basalt_tiles"}) {
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE))));
        }
        return map;
    }

    /** Reinforced decoration batch: light, sand, redstone lamp pair, laminate and its pane. */
    public static final Map<String, RegistryObject<Block>> REINFORCED_DECO_BLOCKS =
        registerReinforcedDecoBlocks();

    private static Map<String, RegistryObject<Block>> registerReinforcedDecoBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        BlockBehaviour.Properties lightProps = BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.GLASS)
            .lightLevel(state -> 15);
        map.put("reinforced_light", BLOCKS.register("reinforced_light", () -> new Block(lightProps)));
        map.put("reinforced_lamp_off", BLOCKS.register("reinforced_lamp_off",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(3.0F, 6.0F).sound(SoundType.GLASS))));
        map.put("reinforced_lamp_on", BLOCKS.register("reinforced_lamp_on",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(3.0F, 6.0F).sound(SoundType.GLASS).lightLevel(state -> 15))));
        map.put("reinforced_sand", BLOCKS.register("reinforced_sand",
            () -> new net.minecraft.world.level.block.FallingBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .strength(0.6F, 3.0F).sound(SoundType.SAND))));
        map.put("reinforced_laminate", BLOCKS.register("reinforced_laminate",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                .strength(5.0F, 30.0F).sound(SoundType.GLASS))));
        map.put("reinforced_laminate_pane", BLOCKS.register("reinforced_laminate_pane",
            () -> new net.minecraft.world.level.block.IronBarsBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(5.0F, 30.0F).sound(SoundType.GLASS).noOcclusion())));
        map.put("ancient_scrap", BLOCKS.register("ancient_scrap",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(5.0F, 10.0F).sound(SoundType.METAL))));
        return map;
    }

    /** Barbed wire family (old generic.BarbedWire, six damage variants). */
    public static final Map<String, RegistryObject<Block>> BARBED_WIRE_BLOCKS =
        registerBarbedWireBlocks();

    private static Map<String, RegistryObject<Block>> registerBarbedWireBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        String[] ids = {"barbed_wire", "barbed_wire_fire", "barbed_wire_poison",
                "barbed_wire_acid", "barbed_wire_wither", "barbed_wire_ultradeath"};
        org.ffp.hbm1201machine.common.block.BarbedWireBlock.Kind[] kinds = {
            org.ffp.hbm1201machine.common.block.BarbedWireBlock.Kind.NORMAL,
            org.ffp.hbm1201machine.common.block.BarbedWireBlock.Kind.FIRE,
            org.ffp.hbm1201machine.common.block.BarbedWireBlock.Kind.POISON,
            org.ffp.hbm1201machine.common.block.BarbedWireBlock.Kind.ACID,
            org.ffp.hbm1201machine.common.block.BarbedWireBlock.Kind.WITHER,
            org.ffp.hbm1201machine.common.block.BarbedWireBlock.Kind.ULTRA
        };
        for (int i = 0; i < ids.length; i++) {
            final org.ffp.hbm1201machine.common.block.BarbedWireBlock.Kind kind = kinds[i];
            map.put(ids[i], BLOCKS.register(ids[i],
                () -> new org.ffp.hbm1201machine.common.block.BarbedWireBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                        .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion(), kind)));
        }
        return map;
    }

    /** Unbreakable depth-rock decoration (old generic.BlockDepth). */
    public static final Map<String, RegistryObject<Block>> DEPTH_BLOCKS = registerDepthBlocks();

    private static Map<String, RegistryObject<Block>> registerDepthBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"depth_brick", "depth_tiles", "depth_nether_brick",
                "depth_nether_tiles", "depth_dnt"}) {
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(-1.0F, 3_600_000.0F).sound(SoundType.STONE))));
        }
        return map;
    }

    /** Enargite (jungle) bricks; the animated lava/ooze/mystic variants glow faintly. */
    public static final Map<String, RegistryObject<Block>> JUNGLE_BRICK_BLOCKS =
        registerJungleBrickBlocks();

    private static Map<String, RegistryObject<Block>> registerJungleBrickBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"brick_jungle", "brick_jungle_cracked",
                "brick_jungle_circle"}) {
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(15.0F, 360.0F).requiresCorrectToolForDrops().sound(SoundType.STONE))));
        }
        for (String id : new String[]{"brick_jungle_lava", "brick_jungle_ooze",
                "brick_jungle_mystic"}) {
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(15.0F, 360.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)
                    .lightLevel(state -> 5))));
        }
        map.put("brick_jungle_fragile", BLOCKS.register("brick_jungle_fragile",
            () -> new org.ffp.hbm1201machine.common.block.FragileBrickBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(15.0F, 360.0F).requiresCorrectToolForDrops().sound(SoundType.STONE))));
        for (int i = 0; i < 16; i++) {
            String id = "brick_jungle_glyph_" + i;
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(15.0F, 360.0F).requiresCorrectToolForDrops().sound(SoundType.STONE))));
        }
        return map;
    }

    /** Concrete / ducrete / asphalt family (old BlockNoSpawn / brick blocks). */
    public static final Map<String, RegistryObject<Block>> CONCRETE_BLOCKS =
        registerConcreteBlocks();

    private static Map<String, RegistryObject<Block>> registerConcreteBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        Object[][] defs = {
            {"concrete_asbestos", 15.0F, 150.0F, 0},
            {"concrete_rebar", 50.0F, 240.0F, 0},
            {"concrete_super", 150.0F, 1000.0F, 0},
            {"concrete_super_broken", 10.0F, 20.0F, 0},
            {"brick_concrete", 15.0F, 160.0F, 0},
            {"brick_concrete_mossy", 15.0F, 160.0F, 0},
            {"brick_concrete_cracked", 15.0F, 60.0F, 0},
            {"brick_concrete_broken", 15.0F, 45.0F, 0},
            {"brick_concrete_marked", 15.0F, 160.0F, 0},
            {"ducrete_smooth", 20.0F, 500.0F, 0},
            {"ducrete", 20.0F, 500.0F, 0},
            {"brick_ducrete", 15.0F, 750.0F, 0},
            {"reinforced_ducrete", 20.0F, 1000.0F, 0},
            {"asphalt", 15.0F, 120.0F, 0},
            {"asphalt_light", 15.0F, 120.0F, 1},
        };
        for (Object[] def : defs) {
            String id = (String) def[0];
            float hardness = (Float) def[1];
            float resistance = (Float) def[2];
            int light = (Integer) def[3];
            BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE).strength(hardness, resistance)
                .sound(SoundType.STONE);
            if (light > 0) props.lightLevel(state -> light);
            map.put(id, BLOCKS.register(id, () -> new Block(props)));
        }
        return map;
    }

    public static final RegistryObject<Block> CONCRETE_PILLAR = BLOCKS.register(
        "concrete_pillar", () -> new net.minecraft.world.level.block.RotatedPillarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(15.0F, 180.0F).sound(SoundType.STONE)));

    /** Steel building blocks and the fiberglass roll. */
    public static final Map<String, RegistryObject<Block>> STEEL_BLOCKS = registerSteelBlocks();

    private static Map<String, RegistryObject<Block>> registerSteelBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        // Old RenderSteelWall / RenderSteelCorner / RenderSteelRoof / RenderSteelBeam shapes:
        // a 2px wall plate on one face, a 3-piece corner trim, a 1px roof/ceiling plate and a
        // centered 2x2x16 beam post.
        net.minecraft.world.phys.shapes.VoxelShape wallShape =
            Block.box(0.0D, 0.0D, 14.0D, 16.0D, 16.0D, 16.0D);
        net.minecraft.world.phys.shapes.VoxelShape cornerShape =
            net.minecraft.world.phys.shapes.Shapes.or(
                Block.box(4.0D, 0.0D, 14.0D, 16.0D, 16.0D, 16.0D),
                Block.box(0.0D, 0.0D, 12.0D, 4.0D, 16.0D, 16.0D),
                Block.box(0.0D, 0.0D, 0.0D, 2.0D, 16.0D, 12.0D));
        net.minecraft.world.phys.shapes.VoxelShape roofShape =
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D);
        net.minecraft.world.phys.shapes.VoxelShape beamShape =
            Block.box(7.0D, 0.0D, 7.0D, 9.0D, 16.0D, 9.0D);

        BlockBehaviour.Properties wallProps = BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(5.0F, 15.0F).sound(SoundType.METAL).noOcclusion();
        BlockBehaviour.Properties cornerProps = BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(15.0F, 15.0F).sound(SoundType.METAL).noOcclusion();
        BlockBehaviour.Properties roofProps = BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(5.0F, 15.0F).sound(SoundType.METAL).noOcclusion();
        BlockBehaviour.Properties beamProps = BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(5.0F, 15.0F).sound(SoundType.METAL).noOcclusion();

        map.put("steel_wall", BLOCKS.register("steel_wall",
            () -> new org.ffp.hbm1201machine.common.block.FacingDecoBlock(wallProps, wallShape)));
        map.put("steel_corner", BLOCKS.register("steel_corner",
            () -> new org.ffp.hbm1201machine.common.block.FacingDecoBlock(cornerProps, cornerShape)));
        map.put("steel_roof", BLOCKS.register("steel_roof",
            () -> new org.ffp.hbm1201machine.common.block.FixedShapeBlock(roofProps, roofShape)));
        map.put("steel_beam", BLOCKS.register("steel_beam",
            () -> new org.ffp.hbm1201machine.common.block.FixedShapeBlock(beamProps, beamShape)));
        return map;
    }

    public static final RegistryObject<Block> BLOCK_FIBERGLASS = BLOCKS.register(
        "block_fiberglass", () -> new net.minecraft.world.level.block.RotatedPillarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                .strength(5.0F, 15.0F).sound(SoundType.WOOL)));

    public static final RegistryObject<Block> DECO_ASBESTOS = BLOCKS.register("deco_asbestos",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
            .strength(5.0F, 10.0F)));
    public static final RegistryObject<Block> DECO_RBMK = BLOCKS.register("deco_rbmk",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(5.0F, 100.0F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> DECO_RBMK_SMOOTH = BLOCKS.register("deco_rbmk_smooth",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(5.0F, 100.0F).sound(SoundType.METAL)));

    public static final RegistryObject<Block> TRAPDOOR_STEEL = BLOCKS.register("trapdoor_steel",
        () -> new net.minecraft.world.level.block.TrapDoorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(3.0F, 8.0F).sound(SoundType.METAL).noOcclusion(),
            net.minecraft.world.level.block.state.properties.BlockSetType.STONE));

    /** Concrete-family slabs: old multi-subtype slabs split into separate ids. */
    public static final Map<String, RegistryObject<Block>> CONCRETE_SLABS = registerConcreteSlabs();
    /** Concrete-family stairs (old BlockGenericStairs). */
    public static final Map<String, RegistryObject<Block>> CONCRETE_STAIRS = registerConcreteStairs();

    private static Map<String, RegistryObject<Block>> registerConcreteSlabs() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        Object[][] defs = {
            {"concrete_smooth_slab", 15.0F, 140.0F},
            {"concrete_slab", 15.0F, 140.0F},
            {"concrete_asbestos_slab", 15.0F, 150.0F},
            {"ducrete_smooth_slab", 20.0F, 500.0F},
            {"ducrete_slab", 20.0F, 500.0F},
            {"asphalt_slab", 15.0F, 120.0F},
        };
        for (Object[] def : defs) {
            String id = (String) def[0];
            float hardness = (Float) def[1];
            float resistance = (Float) def[2];
            map.put(id, BLOCKS.register(id,
                () -> new net.minecraft.world.level.block.SlabBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                        .strength(hardness, resistance).sound(SoundType.STONE))));
        }
        return map;
    }

    private static Map<String, RegistryObject<Block>> registerConcreteStairs() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        Object[][] defs = {
            {"concrete_smooth_stairs", 15.0F, 140.0F},
            {"concrete_stairs", 15.0F, 140.0F},
            {"concrete_asbestos_stairs", 15.0F, 150.0F},
            {"ducrete_smooth_stairs", 20.0F, 500.0F},
            {"ducrete_stairs", 20.0F, 500.0F},
        };
        for (Object[] def : defs) {
            String id = (String) def[0];
            float hardness = (Float) def[1];
            float resistance = (Float) def[2];
            map.put(id, BLOCKS.register(id,
                () -> new net.minecraft.world.level.block.StairBlock(
                    net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                        .strength(hardness, resistance).sound(SoundType.STONE))));
        }
        return map;
    }

    /** Old concrete_brick_slab subtypes (5). */
    public static final Map<String, RegistryObject<Block>> CONCRETE_BRICK_SLABS =
        registerConcreteBrickSlabs();
    /** Concrete-brick stairs (old BlockGenericStairs family). */
    public static final Map<String, RegistryObject<Block>> CONCRETE_BRICK_STAIRS =
        registerConcreteBrickStairs();

    private static Map<String, RegistryObject<Block>> registerConcreteBrickSlabs() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        Object[][] defs = {
            {"brick_concrete_slab", 15.0F, 160.0F},
            {"brick_concrete_mossy_slab", 15.0F, 160.0F},
            {"brick_concrete_cracked_slab", 15.0F, 60.0F},
            {"brick_concrete_broken_slab", 15.0F, 45.0F},
            {"brick_ducrete_slab", 15.0F, 750.0F},
        };
        for (Object[] def : defs) {
            String id = (String) def[0];
            float hardness = (Float) def[1];
            float resistance = (Float) def[2];
            map.put(id, BLOCKS.register(id,
                () -> new net.minecraft.world.level.block.SlabBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                        .strength(hardness, resistance).sound(SoundType.STONE))));
        }
        return map;
    }

    private static Map<String, RegistryObject<Block>> registerConcreteBrickStairs() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        Object[][] defs = {
            {"brick_concrete_stairs", 15.0F, 160.0F},
            {"brick_concrete_mossy_stairs", 15.0F, 160.0F},
            {"brick_concrete_cracked_stairs", 15.0F, 60.0F},
            {"brick_concrete_broken_stairs", 15.0F, 45.0F},
            {"brick_ducrete_stairs", 15.0F, 750.0F},
        };
        for (Object[] def : defs) {
            String id = (String) def[0];
            float hardness = (Float) def[1];
            float resistance = (Float) def[2];
            map.put(id, BLOCKS.register(id,
                () -> new net.minecraft.world.level.block.StairBlock(
                    net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                        .strength(hardness, resistance).sound(SoundType.STONE))));
        }
        return map;
    }

    /** Old concrete_colored: 16 dye variants split into separate ids. */
    public static final Map<String, RegistryObject<Block>> COLORED_CONCRETE =
        registerColoredConcrete();
    /** Old concrete_colored_ext: 8 special variants. */
    public static final Map<String, RegistryObject<Block>> COLORED_CONCRETE_EXT =
        registerColoredConcreteExt();
    /** Old platemetal: 15 colour variants of the metal-plate decorative block. */
    public static final Map<String, RegistryObject<Block>> PLATEMETAL =
        registerPlatemetal();

    private static Map<String, RegistryObject<Block>> registerColoredConcrete() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String color : new String[]{"black", "red", "green", "brown", "blue", "purple",
                "cyan", "silver", "gray", "pink", "lime", "yellow", "light_blue", "magenta",
                "orange", "white"}) {
            String id = "concrete_" + color;
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(15.0F, 140.0F).sound(SoundType.STONE))));
        }
        return map;
    }

    private static Map<String, RegistryObject<Block>> registerColoredConcreteExt() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String ext : new String[]{"bronze", "hazard", "indigo", "machine",
                "machine_stripe", "pink", "purple", "sand"}) {
            String id = "concrete_colored_" + ext;
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(15.0F, 140.0F).sound(SoundType.STONE))));
        }
        return map;
    }

    private static Map<String, RegistryObject<Block>> registerPlatemetal() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String color : new String[]{"base", "black", "white", "red", "green",
                "light_gray", "blue", "purple", "cyan", "pink", "lime", "yellow",
                "light_blue", "magenta", "orange"}) {
            String id = "platemetal_" + color;
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(5.0F, 10.0F).sound(SoundType.METAL))));
        }
        return map;
    }

    /** L20: Red Room brick (six-way facing + plain), vinyl tiles and the five-tall lantern post. */
    public static final RegistryObject<Block> BRICK_RED = BLOCKS.register("brick_red",
        () -> new org.ffp.hbm1201machine.common.block.RedBrickBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(0.0F, 6000.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    public static final Map<String, RegistryObject<Block>> VINYL_TILES = registerVinylTiles();

    private static Map<String, RegistryObject<Block>> registerVinylTiles() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"vinyl_tile_large", "vinyl_tile_small"}) {
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(10.0F, 36.0F).sound(SoundType.GLASS)
                    .requiresCorrectToolForDrops())));
        }
        return map;
    }

    public static final RegistryObject<org.ffp.hbm1201machine.common.block.LanternBlock> LANTERN =
        BLOCKS.register("lantern", org.ffp.hbm1201machine.common.block.LanternBlock::new);

    private static final String[][] BRICK_DEFS = {
        {"reinforced_stone", "15.0", "100.0"},
        {"reinforced_brick", "15.0", "300.0"},
        {"brick_obsidian", "15.0", "120.0"},
        {"brick_light", "5.0", "20.0"},
        {"brick_compound", "15.0", "400.0"},
        {"brick_asbestos", "5.0", "1000.0"},
    };

    /** Remaining brick-family base blocks, slabs and stairs. */
    public static final Map<String, RegistryObject<Block>> BRICK_BLOCKS = registerBrickFamily();
    public static final Map<String, RegistryObject<Block>> BRICK_SLABS =
        registerBrickSlabs();
    public static final Map<String, RegistryObject<Block>> BRICK_STAIRS =
        registerBrickStairs();

    private static Map<String, RegistryObject<Block>> registerBrickFamily() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String[] def : BRICK_DEFS) {
            String id = def[0];
            float hardness = Float.parseFloat(def[1]);
            float resistance = Float.parseFloat(def[2]);
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(hardness, resistance).sound(SoundType.STONE))));
        }
        return map;
    }

    private static Map<String, RegistryObject<Block>> registerBrickSlabs() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String[] def : BRICK_DEFS) {
            String id = def[0] + "_slab";
            float hardness = Float.parseFloat(def[1]);
            float resistance = Float.parseFloat(def[2]);
            map.put(id, BLOCKS.register(id,
                () -> new net.minecraft.world.level.block.SlabBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                        .strength(hardness, resistance).sound(SoundType.STONE))));
        }
        return map;
    }

    private static Map<String, RegistryObject<Block>> registerBrickStairs() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String[] def : BRICK_DEFS) {
            String id = def[0] + "_stairs";
            float hardness = Float.parseFloat(def[1]);
            float resistance = Float.parseFloat(def[2]);
            map.put(id, BLOCKS.register(id,
                () -> new net.minecraft.world.level.block.StairBlock(
                    net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                        .strength(hardness, resistance).sound(SoundType.STONE))));
        }
        return map;
    }

    /** brick_fire slab/stairs reuse the resource-module brick_fire block texture. */
    public static final RegistryObject<Block> BRICK_FIRE_SLAB = BLOCKS.register(
        "brick_fire_slab", () -> new net.minecraft.world.level.block.SlabBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(5.0F, 35.0F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> BRICK_FIRE_STAIRS = BLOCKS.register(
        "brick_fire_stairs", () -> new net.minecraft.world.level.block.StairBlock(
            net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(5.0F, 35.0F).sound(SoundType.STONE)));

    /** Steel scaffold, four colors (old BlockScaffold metadata variants). */
    public static final Map<String, RegistryObject<Block>> SCAFFOLDS = registerScaffolds();

    private static Map<String, RegistryObject<Block>> registerScaffolds() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String color : new String[]{"steel", "red", "white", "yellow"}) {
            String id = "steel_scaffold_" + color;
            map.put(id, BLOCKS.register(id,
                () -> new org.ffp.hbm1201machine.common.block.ScaffoldBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                        .strength(5.0F, 15.0F).sound(SoundType.METAL).noOcclusion())));
        }
        return map;
    }

    public static final RegistryObject<Block> STEEL_POLES = BLOCKS.register("steel_poles",
        () -> new org.ffp.hbm1201machine.common.block.FacingDecoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(5.0F, 15.0F).sound(SoundType.METAL).noOcclusion(),
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D)));

    /** Lightstone family: five base variants plus tile/brick slabs and stairs. */
    public static final Map<String, RegistryObject<Block>> LIGHTSTONE_BLOCKS =
        registerLightstoneBlocks();
    public static final Map<String, RegistryObject<Block>> LIGHTSTONE_SLABS =
        registerLightstoneSlabs();
    public static final Map<String, RegistryObject<Block>> LIGHTSTONE_STAIRS =
        registerLightstoneStairs();

    private static Map<String, RegistryObject<Block>> registerLightstoneBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"lightstone_unrefined", "lightstone_tile",
                "lightstone_bricks", "lightstone_bricks_chiseled", "lightstone_chiseled"}) {
            map.put(id, BLOCKS.register(id, () -> new Block(
                BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .strength(2.0F, 15.0F).sound(SoundType.STONE))));
        }
        return map;
    }

    private static Map<String, RegistryObject<Block>> registerLightstoneSlabs() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"lightstone_tile_slab", "lightstone_bricks_slab"}) {
            map.put(id, BLOCKS.register(id, () -> new net.minecraft.world.level.block.SlabBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .strength(2.0F, 15.0F).sound(SoundType.STONE))));
        }
        return map;
    }

    private static Map<String, RegistryObject<Block>> registerLightstoneStairs() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"lightstone_tile_stairs", "lightstone_bricks_stairs"}) {
            map.put(id, BLOCKS.register(id, () -> new net.minecraft.world.level.block.StairBlock(
                net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),
                BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .strength(2.0F, 15.0F).sound(SoundType.STONE))));
        }
        return map;
    }

    public static final RegistryObject<Block> REINFORCED_GLASS = BLOCKS.register(
        "reinforced_glass", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.NONE).strength(2.0F, 25.0F).sound(SoundType.GLASS)
            .noOcclusion()));
    public static final RegistryObject<Block> REINFORCED_GLASS_PANE = BLOCKS.register(
        "reinforced_glass_pane", () -> new net.minecraft.world.level.block.IronBarsBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
                .strength(2.0F, 25.0F).sound(SoundType.GLASS).noOcclusion()));

    public static final RegistryObject<Block> STEEL_GRATE = BLOCKS.register("steel_grate",
        () -> new org.ffp.hbm1201machine.common.block.GrateBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(2.0F, 5.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Block> STEEL_GRATE_WIDE = BLOCKS.register("steel_grate_wide",
        () -> new org.ffp.hbm1201machine.common.block.GrateWideBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(2.0F, 5.0F).sound(SoundType.METAL).noOcclusion()));

    /** Meteorite family: five raw types plus polished and four brick variants. */
    public static final Map<String, RegistryObject<Block>> METEOR_BLOCKS = registerMeteorBlocks();

    private static Map<String, RegistryObject<Block>> registerMeteorBlocks() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"block_meteor", "block_meteor_cobble",
                "block_meteor_broken", "block_meteor_molten", "block_meteor_treasure",
                "meteor_polished", "meteor_brick", "meteor_brick_mossy",
                "meteor_brick_cracked", "meteor_brick_chiseled"}) {
            boolean lit = id.equals("block_meteor_molten");
            BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE).strength(15.0F, 360.0F)
                .sound(SoundType.STONE).requiresCorrectToolForDrops();
            if (lit) props.lightLevel(state -> 11);
            map.put(id, BLOCKS.register(id, () -> new Block(props)));
        }
        return map;
    }

    /** Meteorological decorative pillar (axis) and the static-electricity block. */
    public static final RegistryObject<RotatedPillarBlock> METEOR_PILLAR = BLOCKS.register(
        "meteor_pillar", () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(15.0F, 360.0F)
            .sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> METEOR_BATTERY = BLOCKS.register(
        "meteor_battery", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(15.0F, 360.0F)
            .sound(SoundType.METAL).requiresCorrectToolForDrops()));

    /** Old {@code fence_metal}: chainlink fence (BlockMetalFence). */
    public static final RegistryObject<FenceBlock> FENCE_METAL = BLOCKS.register(
        "fence_metal", () -> new FenceBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(15.0F, 0.25F).sound(SoundType.METAL)));

    public static final RegistryObject<Block> BRICK_FORGOTTEN = BLOCKS.register(
        "brick_forgotten", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 666666.0F)
            .sound(SoundType.STONE)));
    public static final RegistryObject<Block> BRICK_FORGOTTEN_LOCK = BLOCKS.register(
        "brick_forgotten_lock", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 666666.0F)
            .sound(SoundType.STONE)));

    /** Wall lamps (old Spotlight family): on/off pairs, on variants emit light. */
    public static final Map<String, RegistryObject<Block>> SPOTLIGHTS = registerSpotlights();

    private static Map<String, RegistryObject<Block>> registerSpotlights() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        Object[][] defs = {
            {"spotlight_incandescent", "true", org.ffp.hbm1201machine.common.block.SpotlightBlock.Kind.CAGE},
            {"spotlight_incandescent_off", "false", org.ffp.hbm1201machine.common.block.SpotlightBlock.Kind.CAGE},
            {"spotlight_fluoro", "true", org.ffp.hbm1201machine.common.block.SpotlightBlock.Kind.FLUORO},
            {"spotlight_fluoro_off", "false", org.ffp.hbm1201machine.common.block.SpotlightBlock.Kind.FLUORO},
            {"spotlight_halogen", "true", org.ffp.hbm1201machine.common.block.SpotlightBlock.Kind.HALOGEN},
            {"spotlight_halogen_off", "false", org.ffp.hbm1201machine.common.block.SpotlightBlock.Kind.HALOGEN},
        };
        for (Object[] def : defs) {
            String id = (String) def[0];
            boolean lit = Boolean.parseBoolean((String) def[1]);
            org.ffp.hbm1201machine.common.block.SpotlightBlock.Kind kind =
                (org.ffp.hbm1201machine.common.block.SpotlightBlock.Kind) def[2];
            BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL).strength(0.5F).sound(SoundType.METAL)
                .noOcclusion();
            if (lit) props.lightLevel(state -> 15);
            map.put(id, BLOCKS.register(id,
                () -> new org.ffp.hbm1201machine.common.block.SpotlightBlock(props, kind)));
        }
        return map;
    }

    public static final RegistryObject<Block> MUSH = BLOCKS.register("mush",
        () -> new org.ffp.hbm1201machine.common.block.MushBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN)
                .strength(0.0F).sound(SoundType.GRASS).noCollission()
                .lightLevel(state -> 7).randomTicks()));

    public static final RegistryObject<Block> MUSH_BLOCK = BLOCKS.register("mush_block",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
            .strength(0.2F).sound(SoundType.GRASS).lightLevel(state -> 15)));
    public static final RegistryObject<Block> MUSH_BLOCK_STEM = BLOCKS.register("mush_block_stem",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
            .strength(0.2F).sound(SoundType.GRASS).lightLevel(state -> 15)));

    /** Legacy metal ladders (old BlockNTMLadder). */
    public static final Map<String, RegistryObject<Block>> LADDERS = registerLadders();

    private static Map<String, RegistryObject<Block>> registerLadders() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"ladder_sturdy", "ladder_gold", "ladder_copper",
                "ladder_titanium", "ladder_steel"}) {
            map.put(id, BLOCKS.register(id,
                () -> new net.minecraft.world.level.block.LadderBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                        .strength(0.25F, 2.0F).sound(SoundType.LADDER).noOcclusion())));
        }
        return map;
    }

    /** Large industrial doors (old DoorDecl family, animated multi-block doors). */
    public static final Map<String, RegistryObject<Block>> LARGE_DOORS = registerLargeDoors();

    private static Map<String, RegistryObject<Block>> registerLargeDoors() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"blast_door", "sliding_blast_door", "cargo_door",
                "sliding_seal_door", "vault_door", "fire_door", "transition_seal",
                "secure_access_door", "large_vehicle_door", "qe_containment",
                "qe_sliding_door", "round_airlock_door", "water_door"}) {
            final org.ffp.hbm1201machine.common.door.LegacyDoorDecl decl =
                org.ffp.hbm1201machine.common.door.LegacyDoorDecl.get(id);
            map.put(id, BLOCKS.register(id,
                () -> new org.ffp.hbm1201machine.common.door.LegacyDoorBlock(
                    legacyDoorProperties(id), decl)));
        }
        return map;
    }

    public static final Map<String, RegistryObject<Block>> LARGE_HATCHES = registerLargeHatches();

    private static Map<String, RegistryObject<Block>> registerLargeHatches() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (String id : new String[]{"silo_hatch", "silo_hatch_large"}) {
            final org.ffp.hbm1201machine.common.door.LegacyDoorDecl decl =
                org.ffp.hbm1201machine.common.door.LegacyDoorDecl.get(id);
            map.put(id, BLOCKS.register(id,
                () -> new org.ffp.hbm1201machine.common.door.LegacyDoorBlock(
                    legacyDoorProperties(id), decl)));
        }
        map.put("seal_hatch", BLOCKS.register("seal_hatch",
            () -> new net.minecraft.world.level.block.TrapDoorBlock(
                heavyDoorProperties(),
                net.minecraft.world.level.block.state.properties.BlockSetType.STONE)));
        return map;
    }

    /** Invisible collision/click shell cell of every legacy DoorDecl door. */
    public static final RegistryObject<Block> LEGACY_DOOR_PART = BLOCKS.register("legacy_door_part",
        () -> new org.ffp.hbm1201machine.common.door.LegacyDoorPartBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(10.0F, 100.0F).sound(SoundType.METAL).noOcclusion()));

    public static Block[] legacyDoorBlocks() {
        return java.util.stream.Stream.concat(LARGE_DOORS.values().stream(),
                LARGE_HATCHES.values().stream())
            .map(RegistryObject::get)
            .filter(block -> block instanceof org.ffp.hbm1201machine.common.door.LegacyDoorBlock)
            .toArray(Block[]::new);
    }

    private static BlockBehaviour.Properties legacyDoorProperties(String id) {
        float hardness = switch (id) {
            case "secure_access_door" -> 20.0F;
            case "cargo_door", "water_door" -> 5.0F;
            default -> 10.0F;
        };
        float resistance = switch (id) {
            case "blast_door", "vault_door", "fire_door", "transition_seal",
                 "secure_access_door", "large_vehicle_door", "qe_containment",
                 "qe_sliding_door", "round_airlock_door" -> 1000.0F;
            case "sliding_blast_door" -> 750.0F;
            case "cargo_door", "water_door", "silo_hatch", "silo_hatch_large" -> 50.0F;
            default -> 100.0F;
        };
        if (id.equals("secure_access_door")) resistance = 2000.0F;
        if (id.startsWith("silo_hatch")) resistance = 100.0F;
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(hardness, resistance).sound(SoundType.METAL).noOcclusion()
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK);
    }

    public static final RegistryObject<Block> SEAL_FRAME = BLOCKS.register("seal_frame",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(10.0F, 100.0F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> SEAL_CONTROLLER = BLOCKS.register("seal_controller",
        () -> new org.ffp.hbm1201machine.common.block.FacingDecoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(10.0F, 100.0F).sound(SoundType.METAL)));

    private static BlockBehaviour.Properties heavyDoorProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(10.0F, 100.0F).sound(SoundType.METAL).noOcclusion();
    }

    public static final RegistryObject<Block> POLE_TOP = BLOCKS.register("pole_top",
        () -> new org.ffp.hbm1201machine.common.block.FacingDecoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(5.0F, 15.0F).sound(SoundType.METAL).noOcclusion()));

    private static BlockBehaviour.Properties doorProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F).noOcclusion();
    }

    private static Map<String, RegistryObject<MachineBlock>> registerMachines() {
        Map<String, RegistryObject<MachineBlock>> map = new LinkedHashMap<>();
        for (MachineDef def : MachineRegistry.ALL) {
            if (RAIL_IDS.contains(def.name())) continue; // rails are registered in RAILS
            // The fan is the one old machine placed like a piston (6 directions), see SixWayMachineBlock.
            if (def.name().equals("fan")) {
                map.put(def.name(), BLOCKS.register(def.name(), () -> new SixWayMachineBlock(def)));
            } else if (def.name().equals("machine_detector")) {
                // Old PowerDetector switched its icon by metadata; the port uses a lit property.
                map.put(def.name(), BLOCKS.register(def.name(), () -> new DetectorBlock(def)));
            } else if (def.name().equals("radiobox")) {
                // Old Radiobox: metadata 2..5 / 6..9 stored on/off; now an ACTIVE property.
                map.put(def.name(), BLOCKS.register(def.name(), () -> new PestControlBlock(def)));
            } else if (def.name().equals("broadcaster_pc") || def.name().equals("radiorec")) {
                // Old RenderDecoBlock models (broadcaster_pc / radiorec) use the player's yaw.
                map.put(def.name(), BLOCKS.register(def.name(),
                    () -> new PlayerFacingMachineBlock(def)));
            } else if (def.name().equals("foundry_channel")) {
                // Four world-direction connection properties select one of 16 pre-generated models.
                map.put(def.name(), BLOCKS.register(def.name(), () -> new FoundryChannelBlock(def)));
            } else if (def.name().equals("mass_storage")) {
                // Old meta 0..3 -> a VARIANT blockstate property (wood/iron/steel/desh).
                map.put(def.name(), BLOCKS.register(def.name(), () -> new MassStorageBlock(def)));
            } else {
                map.put(def.name(), BLOCKS.register(def.name(), () -> new MachineBlock(def)));
            }
        }
        return map;
    }

    private static Map<String, RegistryObject<SlicedMachinePartBlock>> registerSlicedParts() {
        Map<String, RegistryObject<SlicedMachinePartBlock>> map = new LinkedHashMap<>();
        for (String machine : SliceManifests.CELLS.keySet().stream().sorted().toList()) {
            map.put(machine, BLOCKS.register("machine_part_" + machine,
                () -> new SlicedMachinePartBlock(machine)));
        }
        return map;
    }

    private ModBlocks() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
