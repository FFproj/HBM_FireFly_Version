package org.ffp.hbm1201machine.common.init;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.menu.RbmkAutoControlMenu;
import org.ffp.hbm1201machine.common.menu.TurretArtyMenu;
import org.ffp.hbm1201machine.common.menu.TurretChekhovMenu;
import org.ffp.hbm1201machine.common.menu.TurretFriendlyMenu;
import org.ffp.hbm1201machine.common.menu.TurretFritzMenu;
import org.ffp.hbm1201machine.common.menu.TurretHowardMenu;
import org.ffp.hbm1201machine.common.menu.TurretMaxwellMenu;
import org.ffp.hbm1201machine.common.menu.TurretJeremyMenu;
import org.ffp.hbm1201machine.common.menu.TurretRichardMenu;
import org.ffp.hbm1201machine.common.menu.TurretSentryMenu;
import org.ffp.hbm1201machine.common.menu.TurretTauonMenu;
import org.ffp.hbm1201machine.common.menu.TurretHimarsMenu;
import org.ffp.hbm1201machine.common.menu.RbmkBoilerMenu;
import org.ffp.hbm1201machine.common.menu.RbmkConsoleMenu;
import org.ffp.hbm1201machine.common.menu.RbmkControlMenu;
import org.ffp.hbm1201machine.common.menu.RbmkFuelMenu;
import org.ffp.hbm1201machine.common.menu.RbmkStorageMenu;
import org.ffp.hbm1201machine.common.menu.RbmkTerminalMenu;
import org.ffp.hbm1201machine.common.menu.RbmkGaugeMenu;
import org.ffp.hbm1201machine.common.menu.RbmkGraphMenu;
import org.ffp.hbm1201machine.common.menu.RbmkIndicatorMenu;
import org.ffp.hbm1201machine.common.menu.RbmkKeypadMenu;
import org.ffp.hbm1201machine.common.menu.RbmkLeverMenu;
import org.ffp.hbm1201machine.common.menu.RbmkNumitronMenu;
import org.ffp.hbm1201machine.common.menu.RbmkOutgasserMenu;
import org.ffp.hbm1201machine.common.menu.RbmkAutoloaderMenu;
import org.ffp.hbm1201machine.common.menu.RadioTelexMenu;
import org.ffp.hbm1201machine.common.menu.RadioTorchControllerMenu;
import org.ffp.hbm1201machine.common.menu.RadioTorchCounterMenu;
import org.ffp.hbm1201machine.common.menu.RadioTorchLogicMenu;
import org.ffp.hbm1201machine.common.menu.RadioTorchReaderMenu;
import org.ffp.hbm1201machine.common.menu.RadioTorchReceiverMenu;
import org.ffp.hbm1201machine.common.menu.RadioTorchSenderMenu;
import org.ffp.hbm1201machine.common.menu.PwrMenu;
import org.ffp.hbm1201machine.common.menu.FluidConfigMenu;
import org.ffp.hbm1201machine.common.menu.FluidPortMenu;
import org.ffp.hbm1201machine.common.menu.MachineFaceConfigMenu;
import org.ffp.hbm1201machine.common.menu.FlowControlPumpMenu;
import org.ffp.hbm1201machine.common.menu.RadarMenu;
import org.ffp.hbm1201machine.common.menu.FluidTankMenu;
import org.ffp.hbm1201machine.common.menu.BarrelMenu;
import org.ffp.hbm1201machine.common.menu.BatteryMenu;
import org.ffp.hbm1201machine.common.menu.BatterySocketMenu;
import org.ffp.hbm1201machine.common.menu.CatalyticReformerMenu;
import org.ffp.hbm1201machine.common.menu.CentrifugeMenu;
import org.ffp.hbm1201machine.common.menu.CokerMenu;
import org.ffp.hbm1201machine.common.menu.CrystallizerMenu;
import org.ffp.hbm1201machine.common.menu.FelMenu;
import org.ffp.hbm1201machine.common.menu.GasCentrifugeMenu;
import org.ffp.hbm1201machine.common.menu.RadgenMenu;
import org.ffp.hbm1201machine.common.menu.AnnihilatorMenu;
import org.ffp.hbm1201machine.common.menu.BreederMenu;
import org.ffp.hbm1201machine.common.menu.PurexMenu;
import org.ffp.hbm1201machine.common.menu.ReactorControlMenu;
import org.ffp.hbm1201machine.common.menu.CrateMenu;
import org.ffp.hbm1201machine.common.menu.FilingCabinetMenu;
import org.ffp.hbm1201machine.common.menu.ResearchReactorMenu;
import org.ffp.hbm1201machine.common.menu.RockMillMenu;
import org.ffp.hbm1201machine.common.menu.SupercomputerMenu;
import org.ffp.hbm1201machine.common.menu.TapeDriveMenu;
import org.ffp.hbm1201machine.common.menu.RtgDifurnaceMenu;
import org.ffp.hbm1201machine.common.menu.RtgFurnaceMenu;
import org.ffp.hbm1201machine.common.menu.RtgMenu;
import org.ffp.hbm1201machine.common.menu.StorageDrumMenu;
import org.ffp.hbm1201machine.common.menu.WasteDrumMenu;
import org.ffp.hbm1201machine.common.menu.KeyForgeMenu;
import org.ffp.hbm1201machine.common.menu.ExposureChamberMenu;
import org.ffp.hbm1201machine.common.menu.CyclotronMenu;
import org.ffp.hbm1201machine.common.menu.RadiolysisMenu;
import org.ffp.hbm1201machine.common.menu.RotaryFurnaceMenu;
import org.ffp.hbm1201machine.common.menu.SilexMenu;
import org.ffp.hbm1201machine.common.menu.ElectricPressMenu;
import org.ffp.hbm1201machine.common.menu.ElectrolyserMenu;
import org.ffp.hbm1201machine.common.menu.ElectrolyserMetalMenu;
import org.ffp.hbm1201machine.common.menu.CombustionEngineMenu;
import org.ffp.hbm1201machine.common.menu.CompressorMenu;
import org.ffp.hbm1201nuclear.common.menu.AnvilMenu;
import org.ffp.hbm1201machine.common.menu.DieselMenu;
import org.ffp.hbm1201machine.common.menu.DifurnaceMenu;
import org.ffp.hbm1201machine.common.menu.BlastFurnaceMenu;
import org.ffp.hbm1201machine.common.menu.FurnaceBrickMenu;
import org.ffp.hbm1201machine.common.menu.FurnaceCombinationMenu;
import org.ffp.hbm1201machine.common.menu.PrecAssMenu;
import org.ffp.hbm1201machine.common.menu.FurnaceIronMenu;
import org.ffp.hbm1201machine.common.menu.FurnaceSteelMenu;
import org.ffp.hbm1201machine.common.menu.GasTurbineMenu;
import org.ffp.hbm1201machine.common.menu.PyroOvenMenu;
import org.ffp.hbm1201machine.common.menu.SolderingStationMenu;
import org.ffp.hbm1201machine.common.menu.MachinePressMenu;
import org.ffp.hbm1201machine.common.menu.MicrowaveMenu;
import org.ffp.hbm1201machine.common.menu.ShredderMenu;
import org.ffp.hbm1201machine.common.menu.AssemblyFactoryMenu;
import org.ffp.hbm1201machine.common.menu.AssemblyMachineMenu;
import org.ffp.hbm1201machine.common.menu.AutocrafterMenu;
import org.ffp.hbm1201machine.common.menu.CrucibleMenu;
import org.ffp.hbm1201machine.common.menu.FunnelMenu;
import org.ffp.hbm1201machine.common.menu.StrandCasterMenu;
import org.ffp.hbm1201machine.common.menu.OilWellMenu;
import org.ffp.hbm1201machine.common.menu.ForceFieldMenu;
import org.ffp.hbm1201machine.common.menu.RadioRecMenu;
import org.ffp.hbm1201machine.common.menu.OreSlopperMenu;
import org.ffp.hbm1201machine.common.menu.ExcavatorMenu;
import org.ffp.hbm1201machine.common.menu.GasFlareMenu;
import org.ffp.hbm1201machine.common.menu.AshpitMenu;
import org.ffp.hbm1201machine.common.menu.SatLinkerMenu;
import org.ffp.hbm1201machine.common.menu.SatDockMenu;
import org.ffp.hbm1201machine.common.menu.MassStorageMenu;
import org.ffp.hbm1201machine.common.menu.SoyuzLauncherMenu;
import org.ffp.hbm1201machine.common.menu.SoyuzCapsuleMenu;
import org.ffp.hbm1201machine.common.menu.ArcWelderMenu;
import org.ffp.hbm1201machine.common.menu.HeaterElectricMenu;
import org.ffp.hbm1201machine.common.menu.HeaterHeatexMenu;
import org.ffp.hbm1201machine.common.menu.HeaterOilburnerMenu;
import org.ffp.hbm1201machine.common.menu.HeaterOvenMenu;
import org.ffp.hbm1201machine.common.menu.ArcFurnaceMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalFactoryMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalPlantMenu;
import org.ffp.hbm1201machine.common.menu.HeaterFireboxMenu;
import org.ffp.hbm1201machine.common.menu.HydrotreaterMenu;
import org.ffp.hbm1201machine.common.menu.LargeTurbineMenu;
import org.ffp.hbm1201machine.common.menu.LiquefactorMenu;
import org.ffp.hbm1201machine.common.menu.MiningLaserMenu;
import org.ffp.hbm1201machine.common.menu.MixerMenu;
import org.ffp.hbm1201machine.common.menu.SolidifierMenu;
import org.ffp.hbm1201machine.common.menu.TurbofanMenu;
import org.ffp.hbm1201machine.common.menu.WoodBurnerMenu;
import org.ffp.hbm1201machine.common.menu.PumpElectricMenu;
import org.ffp.hbm1201machine.common.menu.RefineryMenu;
import org.ffp.hbm1201machine.common.menu.VacuumDistillMenu;
import org.ffp.hbm1201nuclear.common.menu.ZirnoxMenu;

/** Menu registry for the machine module (one entry per machine with a GUI). */
public final class ModMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(ForgeRegistries.MENU_TYPES, Hbm1201machine.MODID);

    public static final RegistryObject<MenuType<PwrMenu>> PWR_CONTROLLER =
        MENUS.register("pwr_controller", () -> IForgeMenuType.create(PwrMenu::new));

    public static final RegistryObject<MenuType<
        org.ffp.hbm1201machine.common.menu.FusionTorusMenu>> FUSION_TORUS =
        MENUS.register("fusion_torus", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.FusionTorusMenu::new));

    public static final RegistryObject<MenuType<
        org.ffp.hbm1201machine.common.menu.FusionKlystronMenu>> FUSION_KLYSTRON =
        MENUS.register("fusion_klystron", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.FusionKlystronMenu::new));

    // --- Albion particle accelerator GUIs ------------------------------------------------------
    public static final RegistryObject<MenuType<org.ffp.hbm1201machine.common.menu.PaMenu>>
        PA_SOURCE = MENUS.register("pa_source", () -> IForgeMenuType.create(
            (id, inv, buf) -> new org.ffp.hbm1201machine.common.menu.PaMenu(
                ModMenus.PA_SOURCE.get(), id, inv, buf)));
    public static final RegistryObject<MenuType<org.ffp.hbm1201machine.common.menu.PaMenu>>
        PA_RFC = MENUS.register("pa_rfc", () -> IForgeMenuType.create(
            (id, inv, buf) -> new org.ffp.hbm1201machine.common.menu.PaMenu(
                ModMenus.PA_RFC.get(), id, inv, buf)));
    public static final RegistryObject<MenuType<org.ffp.hbm1201machine.common.menu.PaMenu>>
        PA_QUADRUPOLE = MENUS.register("pa_quadrupole", () -> IForgeMenuType.create(
            (id, inv, buf) -> new org.ffp.hbm1201machine.common.menu.PaMenu(
                ModMenus.PA_QUADRUPOLE.get(), id, inv, buf)));
    public static final RegistryObject<MenuType<org.ffp.hbm1201machine.common.menu.PaMenu>>
        PA_DIPOLE = MENUS.register("pa_dipole", () -> IForgeMenuType.create(
            (id, inv, buf) -> new org.ffp.hbm1201machine.common.menu.PaMenu(
                ModMenus.PA_DIPOLE.get(), id, inv, buf)));
    public static final RegistryObject<MenuType<org.ffp.hbm1201machine.common.menu.PaMenu>>
        PA_DETECTOR = MENUS.register("pa_detector", () -> IForgeMenuType.create(
            (id, inv, buf) -> new org.ffp.hbm1201machine.common.menu.PaMenu(
                ModMenus.PA_DETECTOR.get(), id, inv, buf)));

    public static final RegistryObject<MenuType<
        org.ffp.hbm1201machine.common.menu.FusionBreederMenu>> FUSION_BREEDER =
        MENUS.register("fusion_breeder", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.FusionBreederMenu::new));

    public static final RegistryObject<MenuType<
        org.ffp.hbm1201machine.common.menu.WatzMenu>> WATZ =
        MENUS.register("watz", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.WatzMenu::new));

    public static final RegistryObject<MenuType<org.ffp.hbm1201machine.common.menu.IcfMenu>>
        ICF = MENUS.register("icf", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.IcfMenu::new));

    public static final RegistryObject<MenuType<org.ffp.hbm1201machine.common.menu.IcfPressMenu>>
        ICF_PRESS = MENUS.register("icf_press", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.IcfPressMenu::new));

    public static final RegistryObject<MenuType<org.ffp.hbm1201machine.common.menu.DfcCoreMenu>>
        DFC_CORE = MENUS.register("dfc_core", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.DfcCoreMenu::new));

    public static final RegistryObject<MenuType<
        org.ffp.hbm1201machine.common.menu.DfcEmitterMenu>> DFC_EMITTER =
        MENUS.register("dfc_emitter", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.DfcEmitterMenu::new));

    public static final RegistryObject<MenuType<
        org.ffp.hbm1201machine.common.menu.DfcStabilizerMenu>> DFC_STABILIZER =
        MENUS.register("dfc_stabilizer", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.DfcStabilizerMenu::new));

    public static final RegistryObject<MenuType<
        org.ffp.hbm1201machine.common.menu.DfcInjectorMenu>> DFC_INJECTOR =
        MENUS.register("dfc_injector", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.DfcInjectorMenu::new));

    public static final RegistryObject<MenuType<
        org.ffp.hbm1201machine.common.menu.DfcReceiverMenu>> DFC_RECEIVER =
        MENUS.register("dfc_receiver", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.DfcReceiverMenu::new));

    public static final RegistryObject<MenuType<RbmkFuelMenu>> RBMK_ROD =
        MENUS.register("rbmk_rod", () -> IForgeMenuType.create(RbmkFuelMenu::new));

    public static final RegistryObject<MenuType<RbmkControlMenu>> RBMK_CONTROL =
        MENUS.register("rbmk_control", () -> IForgeMenuType.create(RbmkControlMenu::new));

    public static final RegistryObject<MenuType<RbmkConsoleMenu>> RBMK_CONSOLE =
        MENUS.register("rbmk_console", () -> IForgeMenuType.create(RbmkConsoleMenu::new));

    public static final RegistryObject<
        MenuType<org.ffp.hbm1201machine.common.menu.MissileAssemblyMenu>> MISSILE_ASSEMBLY =
        MENUS.register("missile_assembly",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201machine.common.menu.MissileAssemblyMenu::new));

    public static final RegistryObject<
        MenuType<org.ffp.hbm1201machine.common.menu.LaunchTableMenu>> LAUNCH_TABLE =
        MENUS.register("launch_table",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201machine.common.menu.LaunchTableMenu::new));

    public static final RegistryObject<
        MenuType<org.ffp.hbm1201machine.common.menu.CompactLauncherMenu>>
        COMPACT_LAUNCHER =
        MENUS.register("compact_launcher",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201machine.common.menu.CompactLauncherMenu::new));

    public static final RegistryObject<
        MenuType<org.ffp.hbm1201machine.common.menu.LaunchPadMenu>> LAUNCH_PAD =
        MENUS.register("launch_pad",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201machine.common.menu.LaunchPadMenu::new));

    public static final RegistryObject<
        MenuType<org.ffp.hbm1201machine.common.menu.LaunchPadRustedMenu>>
        LAUNCH_PAD_RUSTED =
        MENUS.register("launch_pad_rusted",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201machine.common.menu.LaunchPadRustedMenu::new));

    public static final RegistryObject<MenuType<RbmkBoilerMenu>> RBMK_BOILER =
        MENUS.register("rbmk_boiler", () -> IForgeMenuType.create(RbmkBoilerMenu::new));

    public static final RegistryObject<
        MenuType<org.ffp.hbm1201machine.common.menu.RbmkHeaterMenu>> RBMK_HEATER =
        MENUS.register("rbmk_heater", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.RbmkHeaterMenu::new));

    public static final RegistryObject<MenuType<RbmkAutoControlMenu>> RBMK_CONTROL_AUTO =
        MENUS.register("rbmk_control_auto",
            () -> IForgeMenuType.create(RbmkAutoControlMenu::new));

    public static final RegistryObject<MenuType<RbmkStorageMenu>> RBMK_STORAGE =
        MENUS.register("rbmk_storage", () -> IForgeMenuType.create(RbmkStorageMenu::new));

    public static final RegistryObject<MenuType<RbmkOutgasserMenu>> RBMK_OUTGASSER =
        MENUS.register("rbmk_outgasser", () -> IForgeMenuType.create(RbmkOutgasserMenu::new));

    public static final RegistryObject<MenuType<RbmkGaugeMenu>> RBMK_GAUGE =
        MENUS.register("rbmk_gauge", () -> IForgeMenuType.create(RbmkGaugeMenu::new));

    public static final RegistryObject<MenuType<RbmkIndicatorMenu>> RBMK_INDICATOR =
        MENUS.register("rbmk_indicator",
            () -> IForgeMenuType.create(RbmkIndicatorMenu::new));

    public static final RegistryObject<MenuType<RbmkNumitronMenu>> RBMK_NUMITRON =
        MENUS.register("rbmk_numitron",
            () -> IForgeMenuType.create(RbmkNumitronMenu::new));

    public static final RegistryObject<MenuType<RbmkGraphMenu>> RBMK_GRAPH =
        MENUS.register("rbmk_graph",
            () -> IForgeMenuType.create(RbmkGraphMenu::new));

    public static final RegistryObject<MenuType<RbmkKeypadMenu>> RBMK_KEYPAD =
        MENUS.register("rbmk_key_pad",
            () -> IForgeMenuType.create(RbmkKeypadMenu::new));

    public static final RegistryObject<MenuType<RbmkLeverMenu>> RBMK_LEVER =
        MENUS.register("rbmk_lever",
            () -> IForgeMenuType.create(RbmkLeverMenu::new));

    public static final RegistryObject<MenuType<RbmkTerminalMenu>> RBMK_TERMINAL =
        MENUS.register("rbmk_terminal",
            () -> IForgeMenuType.create(RbmkTerminalMenu::new));

    public static final RegistryObject<
        MenuType<org.ffp.hbm1201machine.common.menu.RbmkCraneConsoleMenu>> RBMK_CRANE_CONSOLE =
        MENUS.register("rbmk_crane_console", () -> IForgeMenuType.create(
            org.ffp.hbm1201machine.common.menu.RbmkCraneConsoleMenu::new));

    public static final RegistryObject<MenuType<RbmkAutoloaderMenu>> RBMK_AUTOLOADER =
        MENUS.register("rbmk_autoloader",
            () -> IForgeMenuType.create(RbmkAutoloaderMenu::new));

    public static final RegistryObject<MenuType<RadioTorchReaderMenu>> RADIO_TORCH_READER =
        MENUS.register("radio_torch_reader",
            () -> IForgeMenuType.create(RadioTorchReaderMenu::new));

    public static final RegistryObject<MenuType<RadioTorchControllerMenu>>
        RADIO_TORCH_CONTROLLER = MENUS.register("radio_torch_controller",
            () -> IForgeMenuType.create(RadioTorchControllerMenu::new));

    public static final RegistryObject<MenuType<RadioTorchSenderMenu>> RADIO_TORCH_SENDER =
        MENUS.register("radio_torch_sender",
            () -> IForgeMenuType.create(RadioTorchSenderMenu::new));
    public static final RegistryObject<MenuType<RadioTorchReceiverMenu>> RADIO_TORCH_RECEIVER =
        MENUS.register("radio_torch_receiver",
            () -> IForgeMenuType.create(RadioTorchReceiverMenu::new));
    public static final RegistryObject<MenuType<RadioTorchCounterMenu>> RADIO_TORCH_COUNTER =
        MENUS.register("radio_torch_counter",
            () -> IForgeMenuType.create(RadioTorchCounterMenu::new));
    public static final RegistryObject<MenuType<RadioTorchLogicMenu>> RADIO_TORCH_LOGIC =
        MENUS.register("radio_torch_logic",
            () -> IForgeMenuType.create(RadioTorchLogicMenu::new));
    public static final RegistryObject<MenuType<RadioTelexMenu>> RADIO_TELEX =
        MENUS.register("radio_telex", () -> IForgeMenuType.create(RadioTelexMenu::new));

    public static final RegistryObject<MenuType<HeaterElectricMenu>> HEATER_ELECTRIC =
        MENUS.register("heater_electric", () -> IForgeMenuType.create(HeaterElectricMenu::new));

    public static final RegistryObject<MenuType<FluidTankMenu>> FLUID_TANK =
        MENUS.register("fluid_tank", () -> IForgeMenuType.create(FluidTankMenu::new));

    public static final RegistryObject<MenuType<MiningLaserMenu>> MINING_LASER =
        MENUS.register("mining_laser", () -> IForgeMenuType.create(MiningLaserMenu::new));

    public static final RegistryObject<MenuType<PumpElectricMenu>> PUMP_ELECTRIC =
        MENUS.register("pump_electric", () -> IForgeMenuType.create(PumpElectricMenu::new));

    public static final RegistryObject<MenuType<FurnaceIronMenu>> FURNACE_IRON =
        MENUS.register("furnace_iron", () -> IForgeMenuType.create(FurnaceIronMenu::new));

    public static final RegistryObject<MenuType<FurnaceSteelMenu>> FURNACE_STEEL =
        MENUS.register("furnace_steel", () -> IForgeMenuType.create(FurnaceSteelMenu::new));

    public static final RegistryObject<MenuType<FurnaceBrickMenu>> FURNACE_BRICK =
        MENUS.register("furnace_brick", () -> IForgeMenuType.create(FurnaceBrickMenu::new));

    public static final RegistryObject<MenuType<FurnaceCombinationMenu>> FURNACE_COMBINATION =
        MENUS.register("furnace_combination", () -> IForgeMenuType.create(FurnaceCombinationMenu::new));

    public static final RegistryObject<MenuType<SolderingStationMenu>> SOLDERING_STATION =
        MENUS.register("soldering_station", () -> IForgeMenuType.create(SolderingStationMenu::new));

    public static final RegistryObject<MenuType<PyroOvenMenu>> PYROOVEN =
        MENUS.register("pyrooven", () -> IForgeMenuType.create(PyroOvenMenu::new));

    public static final RegistryObject<MenuType<PrecAssMenu>> PRECASS =
        MENUS.register("precass", () -> IForgeMenuType.create(PrecAssMenu::new));

    public static final RegistryObject<MenuType<AnvilMenu>> ANVIL =
        MENUS.register("anvil", () -> IForgeMenuType.create(AnvilMenu::new));

    public static final RegistryObject<MenuType<DifurnaceMenu>> DIFURNACE =
        MENUS.register("difurnace", () -> IForgeMenuType.create(DifurnaceMenu::new));

    public static final RegistryObject<MenuType<BlastFurnaceMenu>> BLAST_FURNACE =
        MENUS.register("blast_furnace", () -> IForgeMenuType.create(BlastFurnaceMenu::new));

    public static final RegistryObject<MenuType<AssemblyFactoryMenu>> ASSEMBLY_FACTORY =
        MENUS.register("assembly_factory", () -> IForgeMenuType.create(AssemblyFactoryMenu::new));

    public static final RegistryObject<MenuType<HeaterFireboxMenu>> HEATER_FIREBOX =
        MENUS.register("heater_firebox", () -> IForgeMenuType.create(HeaterFireboxMenu::new));

    public static final RegistryObject<MenuType<HeaterOvenMenu>> HEATER_OVEN =
        MENUS.register("heater_oven", () -> IForgeMenuType.create(HeaterOvenMenu::new));

    public static final RegistryObject<MenuType<HeaterOilburnerMenu>> HEATER_OILBURNER =
        MENUS.register("heater_oilburner", () -> IForgeMenuType.create(HeaterOilburnerMenu::new));

    public static final RegistryObject<MenuType<HeaterHeatexMenu>> HEATER_HEATEX =
        MENUS.register("heater_heatex", () -> IForgeMenuType.create(HeaterHeatexMenu::new));

    public static final RegistryObject<MenuType<ArcFurnaceMenu>> ARC_FURNACE =
        MENUS.register("arc_furnace", () -> IForgeMenuType.create(ArcFurnaceMenu::new));

    public static final RegistryObject<MenuType<WoodBurnerMenu>> WOOD_BURNER =
        MENUS.register("wood_burner", () -> IForgeMenuType.create(WoodBurnerMenu::new));

    public static final RegistryObject<MenuType<MachinePressMenu>> MACHINE_PRESS =
        MENUS.register("machine_press", () -> IForgeMenuType.create(MachinePressMenu::new));

    public static final RegistryObject<MenuType<ElectricPressMenu>> ELECTRIC_PRESS =
        MENUS.register("electric_press", () -> IForgeMenuType.create(ElectricPressMenu::new));

    public static final RegistryObject<MenuType<BatteryMenu>> BATTERY =
        MENUS.register("battery", () -> IForgeMenuType.create(BatteryMenu::new));

    public static final RegistryObject<MenuType<BatterySocketMenu>> BATTERY_SOCKET =
        MENUS.register("battery_socket", () -> IForgeMenuType.create(BatterySocketMenu::new));

    public static final RegistryObject<MenuType<WasteDrumMenu>> WASTE_DRUM =
        MENUS.register("waste_drum", () -> IForgeMenuType.create(WasteDrumMenu::new));

    public static final RegistryObject<MenuType<KeyForgeMenu>> KEY_FORGE =
        MENUS.register("key_forge", () -> IForgeMenuType.create(KeyForgeMenu::new));

    public static final RegistryObject<MenuType<ExposureChamberMenu>> EXPOSURE_CHAMBER =
        MENUS.register("exposure_chamber", () -> IForgeMenuType.create(ExposureChamberMenu::new));

    public static final RegistryObject<MenuType<CyclotronMenu>> CYCLOTRON =
        MENUS.register("cyclotron", () -> IForgeMenuType.create(CyclotronMenu::new));

    public static final RegistryObject<MenuType<CompressorMenu>> COMPRESSOR =
        MENUS.register("compressor", () -> IForgeMenuType.create(CompressorMenu::new));

    public static final RegistryObject<MenuType<DieselMenu>> DIESEL =
        MENUS.register("diesel", () -> IForgeMenuType.create(DieselMenu::new));

    public static final RegistryObject<MenuType<CombustionEngineMenu>> COMBUSTION_ENGINE =
        MENUS.register("combustion_engine", () -> IForgeMenuType.create(CombustionEngineMenu::new));

    public static final RegistryObject<MenuType<LargeTurbineMenu>> LARGE_TURBINE =
        MENUS.register("large_turbine", () -> IForgeMenuType.create(LargeTurbineMenu::new));

    public static final RegistryObject<MenuType<GasTurbineMenu>> TURBINEGAS =
        MENUS.register("turbinegas", () -> IForgeMenuType.create(GasTurbineMenu::new));

    /** Shared by all fluid barrels (barrel_* / BAT9000 / Orbus). */
    public static final RegistryObject<MenuType<BarrelMenu>> BARREL =
        MENUS.register("barrel", () -> IForgeMenuType.create(BarrelMenu::new));

    public static final RegistryObject<MenuType<TurbofanMenu>> TURBOFAN =
        MENUS.register("turbofan", () -> IForgeMenuType.create(TurbofanMenu::new));

    public static final RegistryObject<MenuType<MicrowaveMenu>> MICROWAVE =
        MENUS.register("microwave", () -> IForgeMenuType.create(MicrowaveMenu::new));

    public static final RegistryObject<MenuType<AutocrafterMenu>> AUTOCRAFTER =
        MENUS.register("autocrafter", () -> IForgeMenuType.create(AutocrafterMenu::new));

    public static final RegistryObject<MenuType<FunnelMenu>> FUNNEL =
        MENUS.register("funnel", () -> IForgeMenuType.create(FunnelMenu::new));

    public static final RegistryObject<MenuType<OilWellMenu>> OIL_WELL =
        MENUS.register("oil_well", () -> IForgeMenuType.create(OilWellMenu::new));

    public static final RegistryObject<MenuType<GasFlareMenu>> GAS_FLARE =
        MENUS.register("gas_flare", () -> IForgeMenuType.create(GasFlareMenu::new));

    public static final RegistryObject<MenuType<AshpitMenu>> ASHPIT =
        MENUS.register("ashpit", () -> IForgeMenuType.create(AshpitMenu::new));

    public static final RegistryObject<MenuType<SatLinkerMenu>> SAT_LINKER =
        MENUS.register("sat_linker", () -> IForgeMenuType.create(SatLinkerMenu::new));

    public static final RegistryObject<MenuType<SatDockMenu>> SAT_DOCK =
        MENUS.register("sat_dock", () -> IForgeMenuType.create(SatDockMenu::new));

    public static final RegistryObject<MenuType<MassStorageMenu>> MASS_STORAGE =
        MENUS.register("mass_storage", () -> IForgeMenuType.create(MassStorageMenu::new));

    public static final RegistryObject<MenuType<SoyuzLauncherMenu>> SOYUZ_LAUNCHER =
        MENUS.register("soyuz_launcher", () -> IForgeMenuType.create(SoyuzLauncherMenu::new));

    public static final RegistryObject<MenuType<SoyuzCapsuleMenu>> SOYUZ_CAPSULE =
        MENUS.register("soyuz_capsule", () -> IForgeMenuType.create(SoyuzCapsuleMenu::new));

    public static final RegistryObject<MenuType<RadarMenu>> RADAR =
        MENUS.register("radar", () -> IForgeMenuType.create(RadarMenu::new));

    public static final RegistryObject<MenuType<ArcWelderMenu>> ARC_WELDER =
        MENUS.register("arc_welder", () -> IForgeMenuType.create(ArcWelderMenu::new));

    public static final RegistryObject<MenuType<ShredderMenu>> SHREDDER =
        MENUS.register("shredder", () -> IForgeMenuType.create(ShredderMenu::new));

    public static final RegistryObject<MenuType<AssemblyMachineMenu>> ASSEMBLY_MACHINE =
        MENUS.register("assembly_machine", () -> IForgeMenuType.create(AssemblyMachineMenu::new));

    public static final RegistryObject<MenuType<VacuumDistillMenu>> VACUUM_DISTILL =
        MENUS.register("vacuum_distill", () -> IForgeMenuType.create(VacuumDistillMenu::new));

    public static final RegistryObject<MenuType<RefineryMenu>> REFINERY =
        MENUS.register("refinery", () -> IForgeMenuType.create(RefineryMenu::new));

    public static final RegistryObject<MenuType<CatalyticReformerMenu>> CATALYTIC_REFORMER =
        MENUS.register("catalytic_reformer", () -> IForgeMenuType.create(CatalyticReformerMenu::new));

    public static final RegistryObject<MenuType<CokerMenu>> COKER =
        MENUS.register("coker", () -> IForgeMenuType.create(CokerMenu::new));

    public static final RegistryObject<MenuType<CentrifugeMenu>> CENTRIFUGE =
        MENUS.register("centrifuge", () -> IForgeMenuType.create(CentrifugeMenu::new));

    public static final RegistryObject<MenuType<GasCentrifugeMenu>> GASCENT =
        MENUS.register("gascent", () -> IForgeMenuType.create(GasCentrifugeMenu::new));

    public static final RegistryObject<MenuType<CrystallizerMenu>> CRYSTALLIZER =
        MENUS.register("crystallizer", () -> IForgeMenuType.create(CrystallizerMenu::new));

    public static final RegistryObject<MenuType<RotaryFurnaceMenu>> ROTARY_FURNACE =
        MENUS.register("rotary_furnace", () -> IForgeMenuType.create(RotaryFurnaceMenu::new));

    public static final RegistryObject<MenuType<SilexMenu>> SILEX =
        MENUS.register("silex", () -> IForgeMenuType.create(SilexMenu::new));

    public static final RegistryObject<MenuType<FelMenu>> FEL =
        MENUS.register("fel", () -> IForgeMenuType.create(FelMenu::new));

    public static final RegistryObject<MenuType<RadiolysisMenu>> RADIOLYSIS =
        MENUS.register("radiolysis", () -> IForgeMenuType.create(RadiolysisMenu::new));

    public static final RegistryObject<MenuType<StorageDrumMenu>> STORAGE_DRUM =
        MENUS.register("storage_drum", () -> IForgeMenuType.create(StorageDrumMenu::new));

    public static final RegistryObject<MenuType<RadgenMenu>> RADGEN =
        MENUS.register("radgen", () -> IForgeMenuType.create(RadgenMenu::new));

    public static final RegistryObject<MenuType<RtgMenu>> RTG =
        MENUS.register("rtg", () -> IForgeMenuType.create(RtgMenu::new));

    public static final RegistryObject<MenuType<RtgFurnaceMenu>> RTG_FURNACE =
        MENUS.register("rtg_furnace", () -> IForgeMenuType.create(RtgFurnaceMenu::new));

    public static final RegistryObject<MenuType<RtgDifurnaceMenu>> RTG_DIFURNACE =
        MENUS.register("rtg_difurnace", () -> IForgeMenuType.create(RtgDifurnaceMenu::new));

    public static final RegistryObject<MenuType<RockMillMenu>> ROCK_MILL =
        MENUS.register("rock_mill", () -> IForgeMenuType.create(RockMillMenu::new));

    public static final RegistryObject<MenuType<AnnihilatorMenu>> ANNIHILATOR =
        MENUS.register("annihilator", () -> IForgeMenuType.create(AnnihilatorMenu::new));

    public static final RegistryObject<MenuType<PurexMenu>> PUREX =
        MENUS.register("purex", () -> IForgeMenuType.create(PurexMenu::new));

    public static final RegistryObject<MenuType<SupercomputerMenu>> SUPERCOMPUTER =
        MENUS.register("supercomputer", () -> IForgeMenuType.create(SupercomputerMenu::new));

    public static final RegistryObject<MenuType<TapeDriveMenu>> TAPE_DRIVE =
        MENUS.register("tape_drive", () -> IForgeMenuType.create(TapeDriveMenu::new));

    public static final RegistryObject<MenuType<ResearchReactorMenu>> RESEARCH_REACTOR =
        MENUS.register("research_reactor",
            () -> IForgeMenuType.create(ResearchReactorMenu::new));

    public static final RegistryObject<MenuType<BreederMenu>> BREEDER =
        MENUS.register("breeder", () -> IForgeMenuType.create(BreederMenu::new));

    public static final RegistryObject<MenuType<ReactorControlMenu>> REACTOR_CONTROL =
        MENUS.register("reactor_control",
            () -> IForgeMenuType.create(ReactorControlMenu::new));

    public static final RegistryObject<MenuType<CrateMenu>> CRATE =
        MENUS.register("crate", () -> IForgeMenuType.create(CrateMenu::new));

    public static final RegistryObject<MenuType<FilingCabinetMenu>> FILING_CABINET =
        MENUS.register("filing_cabinet",
            () -> IForgeMenuType.create(FilingCabinetMenu::new));

    public static final RegistryObject<MenuType<ElectrolyserMenu>> ELECTROLYSER =
        MENUS.register("electrolyser", () -> IForgeMenuType.create(ElectrolyserMenu::new));

    public static final RegistryObject<MenuType<ElectrolyserMetalMenu>> ELECTROLYSER_METAL =
        MENUS.register("electrolyser_metal",
            () -> IForgeMenuType.create(ElectrolyserMetalMenu::new));

    public static final RegistryObject<MenuType<HydrotreaterMenu>> HYDROTREATER =
        MENUS.register("hydrotreater", () -> IForgeMenuType.create(HydrotreaterMenu::new));

    public static final RegistryObject<MenuType<LiquefactorMenu>> LIQUEFACTOR =
        MENUS.register("liquefactor", () -> IForgeMenuType.create(LiquefactorMenu::new));

    public static final RegistryObject<MenuType<OreSlopperMenu>> ORE_SLOPPER =
        MENUS.register("ore_slopper", () -> IForgeMenuType.create(OreSlopperMenu::new));

    public static final RegistryObject<MenuType<ExcavatorMenu>> EXCAVATOR =
        MENUS.register("excavator", () -> IForgeMenuType.create(ExcavatorMenu::new));

    public static final RegistryObject<MenuType<SolidifierMenu>> SOLIDIFIER =
        MENUS.register("solidifier", () -> IForgeMenuType.create(SolidifierMenu::new));

    public static final RegistryObject<MenuType<MixerMenu>> MIXER =
        MENUS.register("mixer", () -> IForgeMenuType.create(MixerMenu::new));

    public static final RegistryObject<MenuType<ChemicalPlantMenu>> CHEMICAL_PLANT =
        MENUS.register("chemical_plant", () -> IForgeMenuType.create(ChemicalPlantMenu::new));

    public static final RegistryObject<MenuType<ChemicalFactoryMenu>> CHEMICAL_FACTORY =
        MENUS.register("chemical_factory", () -> IForgeMenuType.create(ChemicalFactoryMenu::new));

    public static final RegistryObject<MenuType<FluidConfigMenu>> FLUID_CONFIG =
        MENUS.register("fluid_config", () -> IForgeMenuType.create(FluidConfigMenu::new));

    public static final RegistryObject<MenuType<FlowControlPumpMenu>> FLOW_CONTROL_PUMP =
        MENUS.register("flow_control_pump", () -> IForgeMenuType.create(FlowControlPumpMenu::new));

    public static final RegistryObject<MenuType<FluidPortMenu>> FLUID_PORTS =
        MENUS.register("fluid_ports", () -> IForgeMenuType.create(FluidPortMenu::new));

    public static final RegistryObject<MenuType<MachineFaceConfigMenu>> FACE_CONFIG =
        MENUS.register("face_config", () -> IForgeMenuType.create(MachineFaceConfigMenu::new));

    /** Old GUIRadioRec: 10-char frequency field + save/toggle, no slots. */
    public static final RegistryObject<MenuType<RadioRecMenu>> RADIOREC =
        MENUS.register("radiorec", () -> IForgeMenuType.create(RadioRecMenu::new));

    /** Old ContainerForceField (176x168). */
    public static final RegistryObject<MenuType<ForceFieldMenu>> FORCEFIELD =
        MENUS.register("forcefield", () -> IForgeMenuType.create(ForceFieldMenu::new));

    public static final RegistryObject<MenuType<CrucibleMenu>> CRUCIBLE =
        MENUS.register("crucible", () -> IForgeMenuType.create(CrucibleMenu::new));

    public static final RegistryObject<MenuType<StrandCasterMenu>> STRAND_CASTER =
        MENUS.register("strand_caster", () -> IForgeMenuType.create(StrandCasterMenu::new));

    /** Old ContainerReactorZirnox (203x256): 24 rods + CO₂/water containers. */
    public static final RegistryObject<MenuType<ZirnoxMenu>> ZIRNOX =
        MENUS.register("zirnox", () -> IForgeMenuType.create(ZirnoxMenu::new));

    /** Old ContainerNukeBoy (176x222): five bomb components. */
    public static final RegistryObject<MenuType<org.ffp.hbm1201nuclear.common.menu.NukeBoyMenu>>
        NUKE_BOY = MENUS.register("nuke_boy",
            () -> IForgeMenuType.create(org.ffp.hbm1201nuclear.common.menu.NukeBoyMenu::new));

    /** Old ContainerArmorTable (198x222): nine armor-mod slots + the armor piece. */
    public static final RegistryObject<
        MenuType<org.ffp.hbm1201nuclear.common.menu.ArmorTableMenu>>
        ARMOR_TABLE = MENUS.register("armor_table",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201nuclear.common.menu.ArmorTableMenu::new));

    /**
     * Shared container for the classic component-filling warheads: Gadget (176x166), Fat Man
     * (176x166), Ivy Mike (176x217), F.L.E.I.J.A. (176x222) and Blue Rinse (176x222). The slot
     * layout comes from each bomb's {@code ComponentNukeSpec}.
     */
    public static final RegistryObject<
        MenuType<org.ffp.hbm1201nuclear.common.menu.ComponentNukeMenu>>
        COMPONENT_NUKE = MENUS.register("component_nuke",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201nuclear.common.menu.ComponentNukeMenu::new));

    /** Old ContainerNukeTsar (256x233): four lenses + plutonium core + optional Tsar core. */
    public static final RegistryObject<MenuType<org.ffp.hbm1201nuclear.common.menu.NukeTsarMenu>>
        NUKE_TSAR = MENUS.register("nuke_tsar",
            () -> IForgeMenuType.create(org.ffp.hbm1201nuclear.common.menu.NukeTsarMenu::new));

    /** Old ContainerNukeN2 (176x222): twelve N² charges. */
    public static final RegistryObject<MenuType<org.ffp.hbm1201nuclear.common.menu.NukeN2Menu>>
        NUKE_N2 = MENUS.register("nuke_n2",
            () -> IForgeMenuType.create(org.ffp.hbm1201nuclear.common.menu.NukeN2Menu::new));

    /** Old ContainerNukeCustom (176x222): 27 data-driven rod slots. */
    public static final RegistryObject<MenuType<org.ffp.hbm1201nuclear.common.menu.NukeCustomMenu>>
        NUKE_CUSTOM = MENUS.register("nuke_custom",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201nuclear.common.menu.NukeCustomMenu::new));

    /** Old ContainerBombMulti (176x166): four TNT charges + two modifier slots. */
    public static final RegistryObject<MenuType<org.ffp.hbm1201nuclear.common.menu.BombMultiMenu>>
        BOMB_MULTI = MENUS.register("bomb_multi",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201nuclear.common.menu.BombMultiMenu::new));

    /** Old ContainerNukePrototype (176x166): fourteen fixed-order components. */
    public static final RegistryObject<
        MenuType<org.ffp.hbm1201nuclear.common.menu.NukePrototypeMenu>>
        NUKE_PROTOTYPE = MENUS.register("nuke_prototype",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201nuclear.common.menu.NukePrototypeMenu::new));

    /** Old ContainerNukeFstbmb (176x222): balefire egg + battery + timer field. */
    public static final RegistryObject<
        MenuType<org.ffp.hbm1201nuclear.common.menu.NukeFstbmbMenu>>
        NUKE_FSTBMB = MENUS.register("nuke_fstbmb",
            () -> IForgeMenuType.create(
                org.ffp.hbm1201nuclear.common.menu.NukeFstbmbMenu::new));

    /** Chekhov turret: ammo grid, FE gauge, four target toggles. */
    public static final RegistryObject<MenuType<TurretChekhovMenu>> TURRET_CHEKHOV =
        MENUS.register("turret_chekhov", () -> IForgeMenuType.create(TurretChekhovMenu::new));

    /** Sentry turret: same panel layout, 9mm ammo. */
    public static final RegistryObject<MenuType<TurretSentryMenu>> TURRET_SENTRY =
        MENUS.register("turret_sentry", () -> IForgeMenuType.create(TurretSentryMenu::new));

    /** Fritz turret: same panel plus the diesel tank gauge. */
    public static final RegistryObject<MenuType<TurretFritzMenu>> TURRET_FRITZ =
        MENUS.register("turret_fritz", () -> IForgeMenuType.create(TurretFritzMenu::new));

    /** Richard turret: same panel with rocket ammo. */
    public static final RegistryObject<MenuType<TurretRichardMenu>> TURRET_RICHARD =
        MENUS.register("turret_richard", () -> IForgeMenuType.create(TurretRichardMenu::new));

    /** Jeremy turret: same panel with 240mm shells. */
    public static final RegistryObject<MenuType<TurretJeremyMenu>> TURRET_JEREMY =
        MENUS.register("turret_jeremy", () -> IForgeMenuType.create(TurretJeremyMenu::new));

    /** Friendly turret: same panel with 5.56mm ammo. */
    public static final RegistryObject<MenuType<TurretFriendlyMenu>> TURRET_FRIENDLY =
        MENUS.register("turret_friendly", () -> IForgeMenuType.create(TurretFriendlyMenu::new));

    /** Howard turret: same panel with 30mm DGK belts. */
    public static final RegistryObject<MenuType<TurretHowardMenu>> TURRET_HOWARD =
        MENUS.register("turret_howard", () -> IForgeMenuType.create(TurretHowardMenu::new));

    /** Maxwell turret: same panel with machine upgrades. */
    public static final RegistryObject<MenuType<TurretMaxwellMenu>> TURRET_MAXWELL =
        MENUS.register("turret_maxwell", () -> IForgeMenuType.create(TurretMaxwellMenu::new));

    /** Arty emplacement: same panel with artillery shells. */
    public static final RegistryObject<MenuType<TurretArtyMenu>> TURRET_ARTY =
        MENUS.register("turret_arty", () -> IForgeMenuType.create(TurretArtyMenu::new));

    /** Tauon accelerator: same panel with uranium tau rounds. */
    public static final RegistryObject<MenuType<TurretTauonMenu>> TURRET_TAUON =
        MENUS.register("turret_tauon", () -> IForgeMenuType.create(TurretTauonMenu::new));

    /** HIMARS turret: same panel with rocket pods. */
    public static final RegistryObject<MenuType<TurretHimarsMenu>> TURRET_HIMARS =
        MENUS.register("turret_himars", () -> IForgeMenuType.create(TurretHimarsMenu::new));

    private ModMenus() {}

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }
}
