package org.ffp.hbm1201machine.common.event;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import com.fireflytech.core.common.machine.MachineBehaviors;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.machine.behavior.ArcFurnaceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.BlastFurnaceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.BroadcasterBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.PestControlBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RadioRecBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.TeleporterBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ForceFieldBehavior;
import org.ffp.hbm1201machine.common.network.RadioControlPacket;
import org.ffp.hbm1201machine.common.machine.behavior.BatteryBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CatalyticCrackerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CatalyticReformerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ChargerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CoolingTowerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.DrainBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ChemicalFactoryBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ChemicalPlantBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ChungusBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CokerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.GasCentrifugeBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CombustionEngineBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CompressorBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CondenserBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CondenserPoweredBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CreativeSourceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.DieselBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.DifurnaceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ElectricPressBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ElectrolyserBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FluidTankBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceBrickBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceCombinationBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceIronBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FractionTowerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceSteelBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.PrecAssBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.PyroOvenBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SolderingStationBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.GasTurbineBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.HeaterElectricBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.HeaterFireboxBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.HeatBoilerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.HeaterHeatexBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.HeaterOilburnerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.HeaterOvenBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.HephaestusBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.HydrotreaterBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.IndustrialTurbineBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.IntakeBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.LargeTurbineBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.LiquefactorBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.MachinePressBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.MicrowaveBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.MiningLaserBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.AutocrafterBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FensuBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FunnelBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.MemorialBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.OldBoilerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SawmillBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.PumpjackBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.DetectorBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.DifurnaceExtensionBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FanBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FieldDisturberBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FractionSpacerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SirenBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.TeleanchorBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.TransformerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RadarBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RadarLargeBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RadarScreenBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.OilWellBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.OreSlopperBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ExcavatorBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FrackingTowerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.GasFlareBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.AshpitBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SatLinkBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SatLinkerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SatDockBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.MassStorageBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.StructSoyuzCoreBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SoyuzLauncherBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SoyuzCapsuleBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ConveyorPressBehavior;
import org.ffp.hbm1201machine.common.satellite.SatelliteTypes;
import org.ffp.hbm1201machine.common.machine.behavior.AutosawBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CrucibleBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.StrandCasterBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FoundryTankBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FoundrySlagtapBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FoundryOutletBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FoundryMoldBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FoundryChannelBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FoundryBasinBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.BrickChimneyBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.IndustrialChimneyBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ArcWelderBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.AssemblyFactoryBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.AssemblyMachineBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ShredderBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.MixerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.PumpElectricBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RefineryBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.DeuteriumBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FelBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.BatterySocketBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CyclotronBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ExposureChamberBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.KeyForgeBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RadgenBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RtgBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RockMillBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RtgDifurnaceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RtgFurnaceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.AnnihilatorBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CrateBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FilingCabinetBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.BreederBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.PurexBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ReactorControlBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ResearchReactorBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.StorageDrumBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SupercomputerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.TapeDriveBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ThresherBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.WasteDrumBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RadiolysisBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SilexBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SolarBoilerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SolarMirrorBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SolidifierBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SteamEngineBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SteamPumpBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.TurbofanBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.StirlingBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.WoodBurnerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.VacuumDistillBehavior;
import org.ffp.hbm1201machine.common.network.CrucibleContentsPacket;
import org.ffp.hbm1201machine.common.network.NetworkAnalyzerPacket;
import org.ffp.hbm1201machine.common.network.RecipeCatalogPacket;
import org.ffp.hbm1201machine.common.network.RecipeCatalogRequestPacket;
import org.ffp.hbm1201machine.common.network.RecipeSelectPacket;
import org.ffp.hbm1201machine.common.network.RecipeSelectionAckPacket;
import org.ffp.hbm1201machine.common.network.SetFilterSpecPacket;

/** Loading-time (MOD bus) setup for the machine module, kept out of the @Mod main class. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CommonSetupEvents {

    private CommonSetupEvents() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // RBMK fuel definitions + the item-stack bridge (core API).
            org.ffp.hbm1201machine.common.rbmk.RbmkContent.register();
            com.fireflytech.core.api.rbmk.RbmkEvents.BUS.addListener(
                net.minecraftforge.eventbus.api.EventPriority.NORMAL, false,
                com.fireflytech.core.api.rbmk.RbmkEvents.MeltdownApplied.class,
                org.ffp.hbm1201machine.common.rbmk.RbmkMeltdownHandler::onMeltdown);
            // First-party behaviours; addons register their own through the same core registry.
            MachineBehaviors.register(HeaterElectricBehavior.MACHINE, HeaterElectricBehavior::new);
            MachineBehaviors.register(CreativeSourceBehavior.MACHINE, CreativeSourceBehavior::new);
            MachineBehaviors.register(PumpElectricBehavior.MACHINE, PumpElectricBehavior::new);
            MachineBehaviors.register(FluidTankBehavior.MACHINE, FluidTankBehavior::new);
            MachineBehaviors.register(StirlingBehavior.MACHINE, StirlingBehavior::new);
            MachineBehaviors.register(SteamEngineBehavior.MACHINE, SteamEngineBehavior::new);
            MachineBehaviors.register(SteamPumpBehavior.MACHINE, SteamPumpBehavior::new);
            MachineBehaviors.register(SolarBoilerBehavior.MACHINE, SolarBoilerBehavior::new);
            MachineBehaviors.register(SolarMirrorBehavior.MACHINE, SolarMirrorBehavior::new);
            for (String id : BarrelBehavior.CAPACITIES.keySet()) {
                MachineBehaviors.register(id, () -> new BarrelBehavior(id));
            }
            MachineBehaviors.register(DieselBehavior.MACHINE, DieselBehavior::new);
            MachineBehaviors.register(CombustionEngineBehavior.MACHINE,
                CombustionEngineBehavior::new);
            MachineBehaviors.register(LargeTurbineBehavior.MACHINE, LargeTurbineBehavior::new);
            // Legacy-id steam turbine (no old class): borrows the large-turbine behaviour, with
            // dedicated ports (west = steam in, east = spent out) instead of the legacy
            // "every tank on every port".
            MachineBehaviors.register("machine_turbine", () -> new LargeTurbineBehavior(true));
            MachineBehaviors.register(IndustrialTurbineBehavior.MACHINE,
                IndustrialTurbineBehavior::new);
            MachineBehaviors.register(ChungusBehavior.MACHINE, ChungusBehavior::new);
            MachineBehaviors.register(HephaestusBehavior.MACHINE, HephaestusBehavior::new);
            MachineBehaviors.register(IntakeBehavior.MACHINE, IntakeBehavior::new);
            MachineBehaviors.register(TurbofanBehavior.MACHINE, TurbofanBehavior::new);
            MachineBehaviors.register(GasTurbineBehavior.MACHINE, GasTurbineBehavior::new);
            MachineBehaviors.register(StirlingBehavior.MACHINE_STEEL, StirlingBehavior::new);
            MachineBehaviors.register(FurnaceIronBehavior.MACHINE, FurnaceIronBehavior::new);
            MachineBehaviors.register(FurnaceSteelBehavior.MACHINE, FurnaceSteelBehavior::new);
            MachineBehaviors.register(FurnaceBrickBehavior.MACHINE, FurnaceBrickBehavior::new);
            MachineBehaviors.register(FurnaceCombinationBehavior.MACHINE,
                FurnaceCombinationBehavior::new);
            MachineBehaviors.register(SolderingStationBehavior.MACHINE,
                SolderingStationBehavior::new);
            MachineBehaviors.register(PyroOvenBehavior.MACHINE, PyroOvenBehavior::new);
            MachineBehaviors.register(PrecAssBehavior.MACHINE, PrecAssBehavior::new);
            MachineBehaviors.register(DifurnaceBehavior.MACHINE, DifurnaceBehavior::new);
            MachineBehaviors.register(BlastFurnaceBehavior.MACHINE, BlastFurnaceBehavior::new);
            MachineBehaviors.register("machine_fensu", FensuBehavior::new);
            MachineBehaviors.register(MemorialBehavior.MACHINE, MemorialBehavior::new);
            MachineBehaviors.register(OldBoilerBehavior.MACHINE, OldBoilerBehavior::new);
            MachineBehaviors.register(RadarBehavior.MACHINE, RadarBehavior::new);
            MachineBehaviors.register(RadarLargeBehavior.MACHINE, RadarLargeBehavior::new);
            MachineBehaviors.register(RadarScreenBehavior.MACHINE, RadarScreenBehavior::new);
            // Radio batch A1 (CMD-305): radiobox + broadcaster_pc.
            MachineBehaviors.register(PestControlBehavior.MACHINE, PestControlBehavior::new);
            MachineBehaviors.register(BroadcasterBehavior.MACHINE, BroadcasterBehavior::new);
            // Radio batch A2 (CMD-306): radiorec + RTTY.
            MachineBehaviors.register(RadioRecBehavior.MACHINE, RadioRecBehavior::new);
            // Teleporter + forcefield batch (CMD-309).
            MachineBehaviors.register(TeleporterBehavior.MACHINE, TeleporterBehavior::new);
            MachineBehaviors.register(ForceFieldBehavior.MACHINE, ForceFieldBehavior::new);
            // Small-machine batch (CMD-300).
            MachineBehaviors.register(DetectorBehavior.MACHINE, DetectorBehavior::new);
            MachineBehaviors.register(FanBehavior.MACHINE, FanBehavior::new);
            MachineBehaviors.register(SirenBehavior.MACHINE, SirenBehavior::new);
            MachineBehaviors.register(TransformerBehavior.MACHINE, TransformerBehavior::new);
            MachineBehaviors.register(FieldDisturberBehavior.MACHINE, FieldDisturberBehavior::new);
            MachineBehaviors.register(TeleanchorBehavior.MACHINE, TeleanchorBehavior::new);
            MachineBehaviors.register(FractionSpacerBehavior.MACHINE, FractionSpacerBehavior::new);
            MachineBehaviors.register(DifurnaceExtensionBehavior.MACHINE,
                DifurnaceExtensionBehavior::new);
            MachineBehaviors.register(AutosawBehavior.MACHINE, AutosawBehavior::new);
            MachineBehaviors.register(CrucibleBehavior.MACHINE, CrucibleBehavior::new);
            MachineBehaviors.register(StrandCasterBehavior.MACHINE, StrandCasterBehavior::new);
            MachineBehaviors.register(FoundryMoldBehavior.MACHINE, FoundryMoldBehavior::new);
            MachineBehaviors.register(FoundryBasinBehavior.MACHINE, FoundryBasinBehavior::new);
            MachineBehaviors.register(FoundryChannelBehavior.MACHINE, FoundryChannelBehavior::new);
            MachineBehaviors.register(FoundryTankBehavior.MACHINE, FoundryTankBehavior::new);
            MachineBehaviors.register(FoundryOutletBehavior.MACHINE, FoundryOutletBehavior::new);
            MachineBehaviors.register(FoundrySlagtapBehavior.MACHINE, FoundrySlagtapBehavior::new);
            MachineBehaviors.register(HeaterFireboxBehavior.MACHINE, HeaterFireboxBehavior::new);
            MachineBehaviors.register(HeaterOvenBehavior.MACHINE, HeaterOvenBehavior::new);
            MachineBehaviors.register(HeaterOilburnerBehavior.MACHINE, HeaterOilburnerBehavior::new);
            MachineBehaviors.register(HeaterHeatexBehavior.MACHINE, HeaterHeatexBehavior::new);
            MachineBehaviors.register(ArcFurnaceBehavior.MACHINE, ArcFurnaceBehavior::new);
            MachineBehaviors.register(WoodBurnerBehavior.MACHINE, WoodBurnerBehavior::new);
            MachineBehaviors.register(VacuumDistillBehavior.MACHINE, VacuumDistillBehavior::new);
            MachineBehaviors.register(FractionTowerBehavior.MACHINE, FractionTowerBehavior::new);
            MachineBehaviors.register(RefineryBehavior.MACHINE, RefineryBehavior::new);
            MachineBehaviors.register(CatalyticCrackerBehavior.MACHINE, CatalyticCrackerBehavior::new);
            MachineBehaviors.register(CatalyticReformerBehavior.MACHINE, CatalyticReformerBehavior::new);
            MachineBehaviors.register(CokerBehavior.MACHINE, CokerBehavior::new);
            MachineBehaviors.register(CentrifugeBehavior.MACHINE, CentrifugeBehavior::new);
            MachineBehaviors.register(GasCentrifugeBehavior.MACHINE, GasCentrifugeBehavior::new);
            MachineBehaviors.register(CrystallizerBehavior.MACHINE, CrystallizerBehavior::new);
            MachineBehaviors.register(RotaryFurnaceBehavior.MACHINE, RotaryFurnaceBehavior::new);
            MachineBehaviors.register(SilexBehavior.MACHINE, SilexBehavior::new);
            MachineBehaviors.register(FelBehavior.MACHINE, FelBehavior::new);
            MachineBehaviors.register(DeuteriumBehavior.EXTRACTOR,
                () -> new DeuteriumBehavior(DeuteriumBehavior.EXTRACTOR, 10_000L, 1_000, 100));
            MachineBehaviors.register(DeuteriumBehavior.TOWER,
                () -> new DeuteriumBehavior(DeuteriumBehavior.TOWER, 100_000L, 50_000, 5_000));
            MachineBehaviors.register(RadiolysisBehavior.MACHINE, RadiolysisBehavior::new);
            MachineBehaviors.register(RadgenBehavior.MACHINE, RadgenBehavior::new);
            MachineBehaviors.register(RtgBehavior.MACHINE, RtgBehavior::new);
            MachineBehaviors.register(RtgFurnaceBehavior.MACHINE, RtgFurnaceBehavior::new);
            MachineBehaviors.register(RtgDifurnaceBehavior.MACHINE, RtgDifurnaceBehavior::new);
            MachineBehaviors.register(RockMillBehavior.MACHINE, RockMillBehavior::new);
            MachineBehaviors.register(ThresherBehavior.MACHINE, ThresherBehavior::new);
            MachineBehaviors.register(AnnihilatorBehavior.MACHINE, AnnihilatorBehavior::new);
            MachineBehaviors.register(PurexBehavior.MACHINE, PurexBehavior::new);
            MachineBehaviors.register(SupercomputerBehavior.MACHINE, SupercomputerBehavior::new);
            MachineBehaviors.register(TapeDriveBehavior.MACHINE, TapeDriveBehavior::new);
            MachineBehaviors.register(ResearchReactorBehavior.MACHINE, ResearchReactorBehavior::new);
            MachineBehaviors.register(BreederBehavior.MACHINE, BreederBehavior::new);
            MachineBehaviors.register(ReactorControlBehavior.MACHINE, ReactorControlBehavior::new);
            MachineBehaviors.register("filing_cabinet", FilingCabinetBehavior::new);
            MachineBehaviors.register("crate_iron", () -> new CrateBehavior(CrateBehavior.Kind.IRON));
            MachineBehaviors.register("crate_steel", () -> new CrateBehavior(CrateBehavior.Kind.STEEL));
            MachineBehaviors.register("crate_tungsten", () -> new CrateBehavior(CrateBehavior.Kind.TUNGSTEN));
            MachineBehaviors.register("crate_desh", () -> new CrateBehavior(CrateBehavior.Kind.DESH));
            MachineBehaviors.register(BatterySocketBehavior.MACHINE, BatterySocketBehavior::new);
            MachineBehaviors.register(WasteDrumBehavior.MACHINE, WasteDrumBehavior::new);
            MachineBehaviors.register(KeyForgeBehavior.MACHINE, KeyForgeBehavior::new);
            MachineBehaviors.register(ExposureChamberBehavior.MACHINE, ExposureChamberBehavior::new);
            MachineBehaviors.register(CyclotronBehavior.MACHINE, CyclotronBehavior::new);
            MachineBehaviors.register(StorageDrumBehavior.MACHINE, StorageDrumBehavior::new);
            MachineBehaviors.register(ElectrolyserBehavior.MACHINE, ElectrolyserBehavior::new);
            MachineBehaviors.register(HydrotreaterBehavior.MACHINE, HydrotreaterBehavior::new);
            MachineBehaviors.register(LiquefactorBehavior.MACHINE, LiquefactorBehavior::new);
            MachineBehaviors.register(SolidifierBehavior.MACHINE, SolidifierBehavior::new);
            MachineBehaviors.register(MixerBehavior.MACHINE, MixerBehavior::new);
            MachineBehaviors.register(ChemicalPlantBehavior.MACHINE, ChemicalPlantBehavior::new);
            MachineBehaviors.register(ChemicalFactoryBehavior.MACHINE, ChemicalFactoryBehavior::new);
            MachineBehaviors.register(CondenserBehavior.MACHINE, CondenserBehavior::new);
            MachineBehaviors.register(CondenserPoweredBehavior.MACHINE,
                CondenserPoweredBehavior::new);
            // Cooling towers are condensers with a bigger shell (old tank defaults).
            MachineBehaviors.register(CoolingTowerBehavior.TOWER_SMALL,
                () -> new CoolingTowerBehavior(CoolingTowerBehavior.SMALL_TANK));
            MachineBehaviors.register(CoolingTowerBehavior.TOWER_LARGE,
                () -> new CoolingTowerBehavior(CoolingTowerBehavior.LARGE_TANK));
            MachineBehaviors.register(ChargerBehavior.MACHINE, ChargerBehavior::new);
            MachineBehaviors.register(DrainBehavior.MACHINE, DrainBehavior::new);
            MachineBehaviors.register(HeatBoilerBehavior.BOILER,
                () -> new HeatBoilerBehavior(HeatBoilerBehavior.BOILER, 16_000, 3_200_000));
            MachineBehaviors.register(HeatBoilerBehavior.INDUSTRIAL_BOILER,
                () -> new HeatBoilerBehavior(HeatBoilerBehavior.INDUSTRIAL_BOILER, 64_000, 12_800_000));
            MachineBehaviors.register(MachinePressBehavior.MACHINE, MachinePressBehavior::new);
            MachineBehaviors.register(MicrowaveBehavior.MACHINE, MicrowaveBehavior::new);
            MachineBehaviors.register(MiningLaserBehavior.MACHINE, MiningLaserBehavior::new);
            MachineBehaviors.register(AutocrafterBehavior.MACHINE, AutocrafterBehavior::new);
            MachineBehaviors.register(FunnelBehavior.MACHINE, FunnelBehavior::new);
            MachineBehaviors.register(SawmillBehavior.MACHINE, SawmillBehavior::new);
            MachineBehaviors.register(PumpjackBehavior.MACHINE, PumpjackBehavior::new);
            MachineBehaviors.register(OilWellBehavior.MACHINE, OilWellBehavior::new);
            MachineBehaviors.register(FrackingTowerBehavior.MACHINE, FrackingTowerBehavior::new);
            MachineBehaviors.register(OreSlopperBehavior.MACHINE, OreSlopperBehavior::new);
            MachineBehaviors.register(ExcavatorBehavior.MACHINE, ExcavatorBehavior::new);
            MachineBehaviors.register(GasFlareBehavior.MACHINE, GasFlareBehavior::new);
            MachineBehaviors.register(AshpitBehavior.MACHINE, AshpitBehavior::new);
            // First reactor (ZIRNOX), registered from the nuclear module.
            MachineBehaviors.register(org.ffp.hbm1201nuclear.common.machine.ZirnoxBehavior.MACHINE,
                org.ffp.hbm1201nuclear.common.machine.ZirnoxBehavior::new);
            MachineBehaviors.register(
                org.ffp.hbm1201nuclear.common.machine.ZirnoxDestroyedBehavior.MACHINE,
                org.ffp.hbm1201nuclear.common.machine.ZirnoxDestroyedBehavior::new);
            MachineBehaviors.register(SatLinkerBehavior.MACHINE, SatLinkerBehavior::new);
            MachineBehaviors.register(SatLinkBehavior.MACHINE, SatLinkBehavior::new);
            MachineBehaviors.register(SatDockBehavior.MACHINE, SatDockBehavior::new);
            MachineBehaviors.register(MassStorageBehavior.MACHINE, MassStorageBehavior::new);
            MachineBehaviors.register(StructSoyuzCoreBehavior.MACHINE, StructSoyuzCoreBehavior::new);
            MachineBehaviors.register(SoyuzLauncherBehavior.MACHINE, SoyuzLauncherBehavior::new);
            MachineBehaviors.register(SoyuzCapsuleBehavior.MACHINE, SoyuzCapsuleBehavior::new);
            MachineBehaviors.register(ConveyorPressBehavior.MACHINE, ConveyorPressBehavior::new);
            SatelliteTypes.registerAll();
            MachineBehaviors.register(BrickChimneyBehavior.MACHINE, BrickChimneyBehavior::new);
            MachineBehaviors.register(IndustrialChimneyBehavior.MACHINE,
                IndustrialChimneyBehavior::new);
            MachineBehaviors.register(ArcWelderBehavior.MACHINE, ArcWelderBehavior::new);
            MachineBehaviors.register(ShredderBehavior.MACHINE, ShredderBehavior::new);
            MachineBehaviors.register(AssemblyMachineBehavior.MACHINE, AssemblyMachineBehavior::new);
            MachineBehaviors.register(AssemblyFactoryBehavior.MACHINE,
                AssemblyFactoryBehavior::new);
            MachineBehaviors.register(ElectricPressBehavior.MACHINE, ElectricPressBehavior::new);
            for (String id : BatteryBehavior.MACHINES) {
                MachineBehaviors.register(id, BatteryBehavior::new);
            }
            for (String id : CompressorBehavior.MACHINES) {
                MachineBehaviors.register(id, CompressorBehavior::new);
            }

            // Packet ids are allocated after the core's TestPacket in the shared channel.
            Network.registerMessage(NetworkAnalyzerPacket.class,
                NetworkAnalyzerPacket::encode, NetworkAnalyzerPacket::decode,
                NetworkAnalyzerPacket::handle);
            // Append-only: packet ids are assigned in registration order.
            Network.registerMessage(RecipeCatalogRequestPacket.class,
                RecipeCatalogRequestPacket::encode, RecipeCatalogRequestPacket::decode,
                RecipeCatalogRequestPacket::handle);
            Network.registerMessage(RecipeCatalogPacket.class,
                RecipeCatalogPacket::encode, RecipeCatalogPacket::decode,
                RecipeCatalogPacket::handle);
            Network.registerMessage(RecipeSelectPacket.class,
                RecipeSelectPacket::encode, RecipeSelectPacket::decode,
                RecipeSelectPacket::handle);
            Network.registerMessage(RecipeSelectionAckPacket.class,
                RecipeSelectionAckPacket::encode, RecipeSelectionAckPacket::decode,
                RecipeSelectionAckPacket::handle);
            Network.registerMessage(SetFilterSpecPacket.class,
                SetFilterSpecPacket::encode, SetFilterSpecPacket::decode,
                SetFilterSpecPacket::handle);
            // A2: radiorec channel/isOn control (append-only; ids follow the current sequence).
            Network.registerMessage(RadioControlPacket.class,
                RadioControlPacket::encode, RadioControlPacket::decode,
                RadioControlPacket::handle);
            // F9: crucible molten contents (append-only, after all existing ids).
            Network.registerMessage(CrucibleContentsPacket.class,
                CrucibleContentsPacket::encode, CrucibleContentsPacket::decode,
                CrucibleContentsPacket::handle);
            // S4: satellite panel/coordinate/laser packets (append-only).
            Network.registerMessage(org.ffp.hbm1201machine.common.network.SatPanelPacket.class,
                org.ffp.hbm1201machine.common.network.SatPanelPacket::encode,
                org.ffp.hbm1201machine.common.network.SatPanelPacket::decode,
                org.ffp.hbm1201machine.common.network.SatPanelPacket::handle);
            Network.registerMessage(org.ffp.hbm1201machine.common.network.SatCoordPacket.class,
                org.ffp.hbm1201machine.common.network.SatCoordPacket::encode,
                org.ffp.hbm1201machine.common.network.SatCoordPacket::decode,
                org.ffp.hbm1201machine.common.network.SatCoordPacket::handle);
            Network.registerMessage(org.ffp.hbm1201machine.common.network.SatLaserPacket.class,
                org.ffp.hbm1201machine.common.network.SatLaserPacket::encode,
                org.ffp.hbm1201machine.common.network.SatLaserPacket::decode,
                org.ffp.hbm1201machine.common.network.SatLaserPacket::handle);
            Network.registerMessage(org.ffp.hbm1201machine.common.network.RadarLinkPacket.class,
                org.ffp.hbm1201machine.common.network.RadarLinkPacket::encode,
                org.ffp.hbm1201machine.common.network.RadarLinkPacket::decode,
                org.ffp.hbm1201machine.common.network.RadarLinkPacket::handle);
            Network.registerMessage(org.ffp.hbm1201machine.common.network.RadarMapPacket.class,
                org.ffp.hbm1201machine.common.network.RadarMapPacket::encode,
                org.ffp.hbm1201machine.common.network.RadarMapPacket::decode,
                org.ffp.hbm1201machine.common.network.RadarMapPacket::handle);
            // Nuclear: radiation HUD sync. Registered here (append-only) rather than from the
            // nuclear setup listener so the id sequence cannot race another FMLCommonSetup handler.
            Network.registerMessage(org.ffp.hbm1201nuclear.common.network.RadiationSyncPacket.class,
                org.ffp.hbm1201nuclear.common.network.RadiationSyncPacket::encode,
                org.ffp.hbm1201nuclear.common.network.RadiationSyncPacket::decode,
                org.ffp.hbm1201nuclear.common.network.RadiationSyncPacket::handle);
            // Nuclear: radiation-sickness particles (vomit / sweat) on the client.
            Network.registerMessage(org.ffp.hbm1201nuclear.common.network.RadiationFxPacket.class,
                org.ffp.hbm1201nuclear.common.network.RadiationFxPacket::encode,
                org.ffp.hbm1201nuclear.common.network.RadiationFxPacket::decode,
                org.ffp.hbm1201nuclear.common.network.RadiationFxPacket::handle);
            // Nuclear: Balefire bomb GUI (start countdown / set timer), old AuxButtonPacket.
            Network.registerMessage(
                org.ffp.hbm1201nuclear.common.network.FstbmbControlPacket.class,
                org.ffp.hbm1201nuclear.common.network.FstbmbControlPacket::encode,
                org.ffp.hbm1201nuclear.common.network.FstbmbControlPacket::decode,
                org.ffp.hbm1201nuclear.common.network.FstbmbControlPacket::handle);
            // Armour B2b-2: held-key states (C→S) and the toggle mirror (S→C), old KeybindPacket
            // and the player half of ExtPropPacket. Append-only.
            Network.registerMessage(org.ffp.hbm1201nuclear.common.network.PlayerKeyPacket.class,
                org.ffp.hbm1201nuclear.common.network.PlayerKeyPacket::encode,
                org.ffp.hbm1201nuclear.common.network.PlayerKeyPacket::decode,
                org.ffp.hbm1201nuclear.common.network.PlayerKeyPacket::handle);
            Network.registerMessage(org.ffp.hbm1201nuclear.common.network.PlayerPropsPacket.class,
                org.ffp.hbm1201nuclear.common.network.PlayerPropsPacket::encode,
                org.ffp.hbm1201nuclear.common.network.PlayerPropsPacket::decode,
                org.ffp.hbm1201nuclear.common.network.PlayerPropsPacket::handle);
            // RBMK console: full 15x15 grid S->C and console actions C->S (append-only).
            Network.registerMessage(org.ffp.hbm1201machine.common.network.RbmkConsolePacket.class,
                org.ffp.hbm1201machine.common.network.RbmkConsolePacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkConsolePacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkConsolePacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RbmkConsoleControlPacket.class,
                org.ffp.hbm1201machine.common.network.RbmkConsoleControlPacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkConsoleControlPacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkConsoleControlPacket::handle);
            // RBMK auto-control curve fields (append-only).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RbmkAutoControlPacket.class,
                org.ffp.hbm1201machine.common.network.RbmkAutoControlPacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkAutoControlPacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkAutoControlPacket::handle);
            // RBMK gauge/RTTY panel configuration (append-only).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RbmkGaugeConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RbmkGaugeConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkGaugeConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkGaugeConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RbmkIndicatorConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RbmkIndicatorConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkIndicatorConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkIndicatorConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RbmkNumitronConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RbmkNumitronConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkNumitronConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkNumitronConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RbmkGraphConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RbmkGraphConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkGraphConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkGraphConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RbmkKeypadConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RbmkKeypadConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkKeypadConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkKeypadConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RbmkLeverConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RbmkLeverConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkLeverConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkLeverConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RbmkTerminalCommandPacket.class,
                org.ffp.hbm1201machine.common.network.RbmkTerminalCommandPacket::encode,
                org.ffp.hbm1201machine.common.network.RbmkTerminalCommandPacket::decode,
                org.ffp.hbm1201machine.common.network.RbmkTerminalCommandPacket::handle);
            // ROR torch configuration (append-only).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RadioTorchReaderConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RadioTorchReaderConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RadioTorchReaderConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RadioTorchReaderConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.AnnihilatorPoolPacket.class,
                org.ffp.hbm1201machine.common.network.AnnihilatorPoolPacket::encode,
                org.ffp.hbm1201machine.common.network.AnnihilatorPoolPacket::decode,
                org.ffp.hbm1201machine.common.network.AnnihilatorPoolPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.ResearchReactorControlPacket.class,
                org.ffp.hbm1201machine.common.network.ResearchReactorControlPacket::encode,
                org.ffp.hbm1201machine.common.network.ResearchReactorControlPacket::decode,
                org.ffp.hbm1201machine.common.network.ResearchReactorControlPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.ReactorControlPacket.class,
                org.ffp.hbm1201machine.common.network.ReactorControlPacket::encode,
                org.ffp.hbm1201machine.common.network.ReactorControlPacket::decode,
                org.ffp.hbm1201machine.common.network.ReactorControlPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RadioTorchControllerConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RadioTorchControllerConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RadioTorchControllerConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RadioTorchControllerConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RadioTorchSenderConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RadioTorchSenderConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RadioTorchSenderConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RadioTorchSenderConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RadioTorchReceiverConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RadioTorchReceiverConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RadioTorchReceiverConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RadioTorchReceiverConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RadioTorchCounterConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RadioTorchCounterConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RadioTorchCounterConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RadioTorchCounterConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RadioTorchLogicConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RadioTorchLogicConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RadioTorchLogicConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RadioTorchLogicConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RadioTelexConfigPacket.class,
                org.ffp.hbm1201machine.common.network.RadioTelexConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.RadioTelexConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.RadioTelexConfigPacket::handle);
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.RttyItemChannelPacket.class,
                org.ffp.hbm1201machine.common.network.RttyItemChannelPacket::encode,
                org.ffp.hbm1201machine.common.network.RttyItemChannelPacket::decode,
                org.ffp.hbm1201machine.common.network.RttyItemChannelPacket::handle);
            // Missile line M2b-1: launch-table target/fire (append-only).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.LaunchTablePacket.class,
                org.ffp.hbm1201machine.common.network.LaunchTablePacket::encode,
                org.ffp.hbm1201machine.common.network.LaunchTablePacket::decode,
                org.ffp.hbm1201machine.common.network.LaunchTablePacket::handle);
            // Missile line M2b-2: launch-table pad size (append-only).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.LaunchTableConfigPacket.class,
                org.ffp.hbm1201machine.common.network.LaunchTableConfigPacket::encode,
                org.ffp.hbm1201machine.common.network.LaunchTableConfigPacket::decode,
                org.ffp.hbm1201machine.common.network.LaunchTableConfigPacket::handle);
            // Missile previews: part names for the bench/pad renderers (append-only).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.MissileVisualPacket.class,
                org.ffp.hbm1201machine.common.network.MissileVisualPacket::encode,
                org.ffp.hbm1201machine.common.network.MissileVisualPacket::decode,
                org.ffp.hbm1201machine.common.network.MissileVisualPacket::handle);
            // Large launch pad: erector/lift pose (append-only).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.LaunchPadLargePacket.class,
                org.ffp.hbm1201machine.common.network.LaunchPadLargePacket::encode,
                org.ffp.hbm1201machine.common.network.LaunchPadLargePacket::decode,
                org.ffp.hbm1201machine.common.network.LaunchPadLargePacket::handle);
            // Launcher hull copy: replaces the unreliable block-entity data sync (append-only).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.LauncherMissilePacket.class,
                org.ffp.hbm1201machine.common.network.LauncherMissilePacket::encode,
                org.ffp.hbm1201machine.common.network.LauncherMissilePacket::decode,
                org.ffp.hbm1201machine.common.network.LauncherMissilePacket::handle);
            // Anvil construction mode: craft from the player's inventory (append-only).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.AnvilCraftPacket.class,
                org.ffp.hbm1201machine.common.network.AnvilCraftPacket::encode,
                org.ffp.hbm1201machine.common.network.AnvilCraftPacket::decode,
                org.ffp.hbm1201machine.common.network.AnvilCraftPacket::handle);
            // JEI assembly transfer: the client asks the server to fill the input grid
            // (append-only, after every existing id).
            Network.registerMessage(
                org.ffp.hbm1201machine.common.network.MachineFillPacket.class,
                org.ffp.hbm1201machine.common.network.MachineFillPacket::encode,
                org.ffp.hbm1201machine.common.network.MachineFillPacket::decode,
                org.ffp.hbm1201machine.common.network.MachineFillPacket::handle);
            // 1098: survey scanner waypoint markers (append-only, after every existing id).
            Network.registerMessage(org.ffp.hbm1201machine.common.network.SurveyMarkerPacket.class,
                org.ffp.hbm1201machine.common.network.SurveyMarkerPacket::encode,
                org.ffp.hbm1201machine.common.network.SurveyMarkerPacket::decode,
                org.ffp.hbm1201machine.common.network.SurveyMarkerPacket::handle);
        });
    }
}
