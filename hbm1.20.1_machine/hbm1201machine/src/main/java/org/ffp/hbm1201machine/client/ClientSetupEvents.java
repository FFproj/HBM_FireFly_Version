package org.ffp.hbm1201machine.client;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import com.fireflytech.core.client.machine.SliceManifestRegistry;
import org.ffp.hbm1201machine.client.render.RbmkStaticMeshes;
import com.fireflytech.core.client.render.api.MachineRenderRegistry;
import com.fireflytech.core.client.render.ber.MachineBerRenderer;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.client.model.MultiblockSliceLoader;
import org.ffp.hbm1201machine.client.particle.ChimneyPlumeParticle;
import org.ffp.hbm1201machine.client.particle.RocketFlameParticle;
import org.ffp.hbm1201machine.client.particle.SoyuzFlameParticle;
import org.ffp.hbm1201machine.client.particle.SoyuzSmokeParticle;
import org.ffp.hbm1201machine.client.render.ExcavatorAnimationController;
import org.ffp.hbm1201machine.client.render.MeteorRenderer;
import org.ffp.hbm1201machine.client.render.LaserAimController;
import org.ffp.hbm1201machine.client.render.FluidHazardLabelsController;
import org.ffp.hbm1201machine.client.render.FluidLevelBoxController;
import org.ffp.hbm1201machine.client.render.FluidSphereController;
import org.ffp.hbm1201machine.client.render.FluidTankSurfaceController;
import org.ffp.hbm1201machine.client.render.OvenDoorController;
import org.ffp.hbm1201machine.client.render.PestControlLeverController;
import org.ffp.hbm1201machine.client.render.ForceFieldOverlayRenderer;
import org.ffp.hbm1201machine.client.render.ForceFieldTopController;
import org.ffp.hbm1201machine.client.render.PumpArmsController;
import org.ffp.hbm1201machine.client.render.PumpPistonController;
import org.ffp.hbm1201machine.client.render.IndustrialTurbineGaugeController;
import org.ffp.hbm1201machine.client.render.PumpRotorController;
import org.ffp.hbm1201machine.client.screen.ArcFurnaceScreen;
import org.ffp.hbm1201machine.client.screen.BarrelScreen;
import org.ffp.hbm1201machine.client.screen.BatteryScreen;
import org.ffp.hbm1201machine.client.screen.BatterySocketScreen;
import org.ffp.hbm1201machine.client.screen.ChemicalFactoryScreen;
import org.ffp.hbm1201machine.client.screen.ChemicalPlantScreen;
import org.ffp.hbm1201machine.client.screen.CombustionEngineScreen;
import org.ffp.hbm1201machine.client.screen.CompressorScreen;
import org.ffp.hbm1201machine.client.screen.DieselScreen;
import org.ffp.hbm1201machine.client.screen.ElectricPressScreen;
import org.ffp.hbm1201machine.client.screen.ElectrolyserMetalScreen;
import org.ffp.hbm1201machine.client.screen.ElectrolyserScreen;
import org.ffp.hbm1201machine.client.screen.FluidConfigScreen;
import org.ffp.hbm1201machine.client.screen.FluidPortScreen;
import org.ffp.hbm1201machine.client.screen.FluidTankScreen;
import org.ffp.hbm1201machine.client.screen.MachineFaceConfigScreen;
import org.ffp.hbm1201machine.client.screen.FlowControlPumpScreen;
import org.ffp.hbm1201machine.client.screen.MachinePressScreen;
import org.ffp.hbm1201machine.client.render.AutosawArmController;
import org.ffp.hbm1201machine.client.render.FoundryMoltenController;
import org.ffp.hbm1201machine.client.render.MicrowavePlateController;
import org.ffp.hbm1201machine.client.render.SawmillSpinController;
import org.ffp.hbm1201machine.client.render.FanBladesController;
import org.ffp.hbm1201machine.client.render.PumpjackAnimationController;
import org.ffp.hbm1201machine.client.render.SoyuzLauncherAnimationController;
import org.ffp.hbm1201machine.client.render.RadarScreenController;
import org.ffp.hbm1201machine.client.render.SatLinkController;
import org.ffp.hbm1201machine.client.screen.MicrowaveScreen;
import org.ffp.hbm1201machine.client.screen.ForceFieldScreen;
import org.ffp.hbm1201machine.client.screen.RadioRecScreen;
import org.ffp.hbm1201machine.client.screen.AutocrafterScreen;
import org.ffp.hbm1201machine.client.screen.FunnelScreen;
import org.ffp.hbm1201machine.client.screen.OilWellScreen;
import org.ffp.hbm1201machine.client.screen.OreSlopperScreen;
import org.ffp.hbm1201machine.client.screen.ExcavatorScreen;
import org.ffp.hbm1201machine.client.screen.GasFlareScreen;
import org.ffp.hbm1201machine.client.screen.AshpitScreen;
import org.ffp.hbm1201machine.client.screen.SatLinkerScreen;
import org.ffp.hbm1201machine.client.screen.SatDockScreen;
import org.ffp.hbm1201machine.client.screen.MassStorageScreen;
import org.ffp.hbm1201machine.client.screen.RadarScreen;
import org.ffp.hbm1201machine.client.screen.SoyuzLauncherScreen;
import org.ffp.hbm1201machine.client.screen.SoyuzCapsuleScreen;
import org.ffp.hbm1201machine.client.render.MinerRocketRenderer;
import org.ffp.hbm1201machine.client.render.MovingItemRenderer;
import org.ffp.hbm1201machine.client.render.SoyuzRenderer;
import org.ffp.hbm1201machine.client.render.SoyuzCapsuleRenderer;
import org.ffp.hbm1201machine.client.screen.ArcWelderScreen;
import org.ffp.hbm1201machine.client.screen.ShredderScreen;
import org.ffp.hbm1201machine.client.screen.AssemblyMachineScreen;
import org.ffp.hbm1201machine.client.screen.AssemblyFactoryScreen;
import org.ffp.hbm1201machine.client.screen.BlastFurnaceScreen;
import org.ffp.hbm1201machine.client.screen.DifurnaceScreen;
import org.ffp.hbm1201machine.client.screen.FurnaceBrickScreen;
import org.ffp.hbm1201machine.client.screen.FurnaceCombinationScreen;
import org.ffp.hbm1201machine.client.screen.FurnaceIronScreen;
import org.ffp.hbm1201machine.client.screen.FurnaceSteelScreen;
import org.ffp.hbm1201machine.client.screen.GasTurbineScreen;
import org.ffp.hbm1201machine.client.screen.PrecAssScreen;
import org.ffp.hbm1201machine.client.screen.PyroOvenScreen;
import org.ffp.hbm1201machine.client.screen.SolderingStationScreen;
import org.ffp.hbm1201machine.client.screen.HeaterElectricScreen;
import org.ffp.hbm1201machine.client.screen.HeaterFireboxScreen;
import org.ffp.hbm1201machine.client.screen.HeaterHeatexScreen;
import org.ffp.hbm1201machine.client.screen.HeaterOilburnerScreen;
import org.ffp.hbm1201machine.client.screen.HeaterOvenScreen;
import org.ffp.hbm1201machine.client.screen.HydrotreaterScreen;
import org.ffp.hbm1201machine.client.screen.LargeTurbineScreen;
import org.ffp.hbm1201machine.client.screen.LiquefactorScreen;
import org.ffp.hbm1201machine.client.screen.LaunchTableScreen;
import org.ffp.hbm1201machine.client.screen.MissileAssemblyScreen;
import org.ffp.hbm1201machine.client.screen.MixerScreen;
import org.ffp.hbm1201machine.client.screen.SolidifierScreen;
import org.ffp.hbm1201machine.client.screen.TurbofanScreen;
import org.ffp.hbm1201machine.client.screen.WoodBurnerScreen;
import org.ffp.hbm1201machine.client.screen.PumpElectricScreen;
import org.ffp.hbm1201machine.client.screen.CatalyticReformerScreen;
import org.ffp.hbm1201machine.client.screen.CentrifugeScreen;
import org.ffp.hbm1201machine.client.screen.CokerScreen;
import org.ffp.hbm1201machine.client.screen.CrystallizerScreen;
import org.ffp.hbm1201machine.client.screen.GasCentrifugeScreen;
import org.ffp.hbm1201machine.client.screen.MiningLaserScreen;
import org.ffp.hbm1201machine.client.screen.RefineryScreen;
import org.ffp.hbm1201machine.client.screen.FelScreen;
import org.ffp.hbm1201machine.client.screen.RadgenScreen;
import org.ffp.hbm1201machine.client.screen.AnnihilatorScreen;
import org.ffp.hbm1201machine.client.screen.BreederScreen;
import org.ffp.hbm1201machine.client.screen.CrateScreen;
import org.ffp.hbm1201machine.client.screen.FilingCabinetScreen;
import org.ffp.hbm1201machine.client.screen.PurexScreen;
import org.ffp.hbm1201machine.client.screen.ReactorControlScreen;
import org.ffp.hbm1201machine.client.screen.ResearchReactorScreen;
import org.ffp.hbm1201machine.client.screen.SupercomputerScreen;
import org.ffp.hbm1201machine.client.screen.TapeDriveScreen;
import org.ffp.hbm1201machine.client.screen.RockMillScreen;
import org.ffp.hbm1201machine.client.screen.RtgDifurnaceScreen;
import org.ffp.hbm1201machine.client.screen.RtgFurnaceScreen;
import org.ffp.hbm1201machine.client.screen.RtgScreen;
import org.ffp.hbm1201machine.client.screen.StorageDrumScreen;
import org.ffp.hbm1201machine.client.screen.WasteDrumScreen;
import org.ffp.hbm1201machine.client.screen.KeyForgeScreen;
import org.ffp.hbm1201machine.client.screen.ExposureChamberScreen;
import org.ffp.hbm1201machine.client.screen.CyclotronScreen;
import org.ffp.hbm1201machine.client.screen.RadiolysisScreen;
import org.ffp.hbm1201machine.client.screen.RotaryFurnaceScreen;
import org.ffp.hbm1201machine.client.screen.SilexScreen;
import org.ffp.hbm1201machine.client.screen.VacuumDistillScreen;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.init.SliceManifests;

/** Client-only (MOD bus) setup: sliced-machine geometry loader + machine screens. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetupEvents {

    static {
        // Feed the first-party render cells into the generic core loader.
        SliceManifests.RENDER.forEach((name, cells) ->
            SliceManifestRegistry.register(new ResourceLocation(Hbm1201machine.MODID, name), cells));
    }

    private ClientSetupEvents() {}

    @SubscribeEvent
    public static void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register("slice", MultiblockSliceLoader.INSTANCE);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        // Old ParticleCoolingTower: brick base 0.5, industrial base 0.75; both grow to 3.0.
        event.registerSpriteSet(ModParticles.CHIMNEY_PLUME.get(),
            sprites -> new ChimneyPlumeParticle.Provider(sprites, 0.5F, 3.0F, 10.0F));
        event.registerSpriteSet(ModParticles.CHIMNEY_PLUME_INDUSTRIAL.get(),
            sprites -> new ChimneyPlumeParticle.Provider(sprites, 0.75F, 3.0F, 10.0F));
        event.registerSpriteSet(ModParticles.SOYUZ_SMOKE.get(),
            SoyuzSmokeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SOYUZ_FLAME.get(),
            SoyuzFlameParticle.Provider::new);
        event.registerSpriteSet(ModParticles.TURRET_CASING.get(),
            sprites -> new org.ffp.hbm1201machine.client.particle.CasingParticle.Provider(
                sprites, org.ffp.hbm1201machine.client.particle.CasingParticle.Variant.INCH16));
        event.registerSpriteSet(ModParticles.TURRET_CASING_240.get(),
            sprites -> new org.ffp.hbm1201machine.client.particle.CasingParticle.Provider(
                sprites, org.ffp.hbm1201machine.client.particle.CasingParticle.Variant.INCH240));
        // Old RocketFlameColor.FLAME = (1.0, 0.6, 0.0); the launch column lives 300..350 ticks,
        // a missile contrail only 60..80.
        event.registerSpriteSet(ModParticles.ROCKET_FLAME.get(),
            sprites -> new RocketFlameParticle.Provider(sprites, 300, 50, 1.0F,
                1.0F, 0.6F, 0.0F, true));
        event.registerSpriteSet(ModParticles.MISSILE_CONTRAIL.get(),
            sprites -> new RocketFlameParticle.Provider(sprites, 60, 20, 1.0F,
                1.0F, 0.6F, 0.0F, true));
        // Old ClientEffects.Contrail presets for custom-missile fuels; xenon had none. Those
        // contrail particles kept their colour for the whole life instead of cooling to grey.
        event.registerSpriteSet(ModParticles.MISSILE_CONTRAIL_KEROSENE.get(),
            sprites -> new RocketFlameParticle.Provider(sprites, 100, 40, 1.0F,
                0.0F, 0.0F, 0.0F, false));
        event.registerSpriteSet(ModParticles.MISSILE_CONTRAIL_SOLID.get(),
            sprites -> new RocketFlameParticle.Provider(sprites, 100, 40, 1.0F,
                0.3F, 0.2F, 0.05F, false));
        event.registerSpriteSet(ModParticles.MISSILE_CONTRAIL_HYDROGEN.get(),
            sprites -> new RocketFlameParticle.Provider(sprites, 100, 40, 1.0F,
                0.7F, 0.7F, 0.7F, false));
        event.registerSpriteSet(ModParticles.MISSILE_CONTRAIL_BALEFIRE.get(),
            sprites -> new RocketFlameParticle.Provider(sprites, 100, 40, 1.0F,
                0.2F, 0.7F, 0.2F, false));
        event.registerSpriteSet(ModParticles.RBMK_FLAME.get(),
            org.ffp.hbm1201nuclear.client.particle.RbmkFlameParticle.Provider::new);
        // Old ParticleRadiationFog (25-quad haze) and schrabfog (cyan EntityAuraFX).
        event.registerSpriteSet(ModParticles.RADIATION_FOG.get(),
            org.ffp.hbm1201nuclear.client.particle.RadiationFogParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SCHRAB_FOG.get(),
            org.ffp.hbm1201nuclear.client.particle.SchrabAuraParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SOLINIUM_FLAME.get(),
            org.ffp.hbm1201nuclear.client.particle.SoliniumFlameParticle.Provider::new);
    }

    @SubscribeEvent
    public static void registerItemColors(
            net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
        java.util.List<net.minecraft.world.item.Item> pellets = new java.util.ArrayList<>();
        for (var pellet : ModItems.WATZ_PELLETS.values()) pellets.add(pellet.get());
        for (var pellet : ModItems.WATZ_PELLETS_DEPLETED.values()) pellets.add(pellet.get());
        event.register((stack, tint) -> {
            if (tint != 0) return -1;
            if (!(stack.getItem()
                instanceof org.ffp.hbm1201machine.common.reactor.watz.WatzPelletItem pellet)) {
                return -1;
            }
            if (pellet.depleted()) return 0xFF555555;
            if (pellet.type()
                == org.ffp.hbm1201machine.common.reactor.watz.WatzPelletType.SCHRABIDIUM) {
                return -1;
            }
            return pellet.type().color();
        }, pellets.toArray(new net.minecraft.world.item.Item[0]));
        // Old ItemICFPellet: layer 0 is the background tinted by the averaged fuel colour, layer 1
        // is the untinted pellet shape.
        event.register((stack, tint) -> {
            if (tint != 0) return -1;
            if (!(stack.getItem()
                instanceof org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem)) {
                return -1;
            }
            return org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem.color(stack);
        }, ModItems.ICF_PELLET.get());
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Generic BER: only machines whose descriptor has animated groups do any work.
        event.registerBlockEntityRenderer(ModBlockEntities.MACHINE.get(), MachineBerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LEGACY_DOOR.get(),
            org.ffp.hbm1201machine.client.render.LegacyDoorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PAINTABLE_DUCT.get(),
            ctx -> new org.ffp.hbm1201machine.client.render.PaintRenderer<>());
        event.registerBlockEntityRenderer(ModBlockEntities.PAINTABLE_CABLE.get(),
            ctx -> new org.ffp.hbm1201machine.client.render.PaintRenderer<>());
        event.registerBlockEntityRenderer(ModBlockEntities.RBMK_COLUMN.get(),
            org.ffp.hbm1201machine.client.render.RbmkColumnRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RBMK_CRANE_CONSOLE.get(),
            org.ffp.hbm1201machine.client.render.RbmkCraneConsoleRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FUSION_TORUS.get(),
            org.ffp.hbm1201machine.client.render.FusionTorusRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ICF_CONTROLLER.get(),
            org.ffp.hbm1201machine.client.render.IcfControllerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DFC_EMITTER.get(),
            org.ffp.hbm1201machine.client.render.DfcEmitterRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DFC_PART.get(),
            org.ffp.hbm1201machine.client.render.DfcPartBeamRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ICF.get(),
            org.ffp.hbm1201machine.client.render.IcfCoreRenderer::new);
        event.registerBlockEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModBlockEntities.FLOODLIGHT.get(),
            org.ffp.hbm1201machine.client.render.FloodlightRenderer::new);
        event.registerBlockEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModBlockEntities.CARGO_ELEVATOR.get(),
            org.ffp.hbm1201machine.client.render.CargoElevatorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PA_SOURCE.get(),
            org.ffp.hbm1201machine.client.render.PaRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PA_BEAMLINE.get(),
            org.ffp.hbm1201machine.client.render.PaRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PA_RFC.get(),
            org.ffp.hbm1201machine.client.render.PaRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PA_QUADRUPOLE.get(),
            org.ffp.hbm1201machine.client.render.PaRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PA_DIPOLE.get(),
            org.ffp.hbm1201machine.client.render.PaRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PA_DETECTOR.get(),
            org.ffp.hbm1201machine.client.render.PaRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DFC_CORE.get(),
            org.ffp.hbm1201machine.client.render.DfcCoreRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MISSILE_ASSEMBLY.get(),
            org.ffp.hbm1201machine.client.render.MissileAssemblyRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LAUNCH_TABLE.get(),
            org.ffp.hbm1201machine.client.render.LaunchTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.COMPACT_LAUNCHER.get(),
            org.ffp.hbm1201machine.client.render.CompactLauncherRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LAUNCH_PAD.get(),
            org.ffp.hbm1201machine.client.render.LaunchPadRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LAUNCH_PAD_LARGE.get(),
            org.ffp.hbm1201machine.client.render.LaunchPadLargeRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LAUNCH_PAD_RUSTED.get(),
            org.ffp.hbm1201machine.client.render.LaunchPadRustedRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LANTERN.get(),
            org.ffp.hbm1201machine.client.render.LanternRenderer::new);
        event.registerBlockEntityRenderer(
            org.ffp.hbm1201resource.common.init.ModBlockEntities.TESLA.get(),
            org.ffp.hbm1201machine.client.render.TeslaRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_CHEKHOV.get(),
            org.ffp.hbm1201machine.client.render.TurretChekhovRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_SENTRY.get(),
            org.ffp.hbm1201machine.client.render.TurretSentryRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_FRITZ.get(),
            org.ffp.hbm1201machine.client.render.TurretFritzRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_RICHARD.get(),
            org.ffp.hbm1201machine.client.render.TurretRichardRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_JEREMY.get(),
            org.ffp.hbm1201machine.client.render.TurretJeremyRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_FRIENDLY.get(),
            org.ffp.hbm1201machine.client.render.TurretFriendlyRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_HOWARD.get(),
            org.ffp.hbm1201machine.client.render.TurretHowardRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_MAXWELL.get(),
            org.ffp.hbm1201machine.client.render.TurretMaxwellRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_ARTY.get(),
            org.ffp.hbm1201machine.client.render.TurretArtyRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_TAUON.get(),
            org.ffp.hbm1201machine.client.render.TurretTauonRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TURRET_HIMARS.get(),
            org.ffp.hbm1201machine.client.render.TurretHimarsRenderer::new);
        event.registerEntityRenderer(ModEntities.MISSILE_CUSTOM.get(),
            org.ffp.hbm1201machine.client.render.MissileCustomRenderer::new);
        event.registerEntityRenderer(ModEntities.MISSILE_PREBUILT.get(),
            org.ffp.hbm1201machine.client.render.MissilePrebuiltRenderer::new);
        event.registerEntityRenderer(ModEntities.MINER_ROCKET.get(), MinerRocketRenderer::new);
        event.registerEntityRenderer(ModEntities.MOVING_ITEM.get(), MovingItemRenderer::new);
        // Turret projectiles: the old projectiles.obj / turret_himars.obj rocket models. Without
        // any renderer the client NPEs as soon as one enters the frustum.
        event.registerEntityRenderer(ModEntities.TURRET_ROCKET.get(),
            org.ffp.hbm1201machine.client.render.TurretRocketRenderer::new);
        event.registerEntityRenderer(ModEntities.TURRET_SHELL.get(),
            org.ffp.hbm1201machine.client.render.TurretShellRenderer::new);
        event.registerEntityRenderer(ModEntities.ARTILLERY_ROCKET.get(),
            org.ffp.hbm1201machine.client.render.EntityArtilleryRocketRenderer::new);
        event.registerEntityRenderer(ModEntities.SOYUZ.get(), SoyuzRenderer::new);
        event.registerEntityRenderer(ModEntities.SOYUZ_CAPSULE.get(), SoyuzCapsuleRenderer::new);
        event.registerEntityRenderer(ModEntities.ZIRNOX_DEBRIS.get(),
            org.ffp.hbm1201nuclear.client.render.ZirnoxDebrisRenderer::new);
        event.registerEntityRenderer(ModEntities.RBMK_DEBRIS.get(),
            org.ffp.hbm1201machine.client.render.RbmkDebrisRenderer::new);
        event.registerEntityRenderer(ModEntities.METEOR.get(), MeteorRenderer::new);
        event.registerEntityRenderer(ModEntities.DIGAMMA_SPEAR.get(),
            org.ffp.hbm1201machine.client.render.DigammaSpearRenderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.NUCLEAR_CREEPER.get(),
            org.ffp.hbm1201nuclear.client.render.NuclearCreeperRenderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.GLOWING_ONE.get(),
            org.ffp.hbm1201nuclear.client.render.GlowingOneRenderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.WILDFIRE_CHICKEN.get(),
            ctx -> new org.ffp.hbm1201nuclear.client.render.TexturedChickenRenderer(
                ctx, "wildfire_chicken"));
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.SA328_CHICKEN.get(),
            ctx -> new org.ffp.hbm1201nuclear.client.render.TexturedChickenRenderer(
                ctx, "sa328_chicken"));
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.WILDFIRE_PHANTOM.get(),
            ctx -> new org.ffp.hbm1201nuclear.client.render.TexturedPhantomRenderer(
                ctx, "wildfire_phantom"));
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.SA328_PHANTOM.get(),
            ctx -> new org.ffp.hbm1201nuclear.client.render.TexturedPhantomRenderer(
                ctx, "sa328_phantom"));
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.FALLOUT_UNDERGROUND.get(),
            org.ffp.hbm1201nuclear.client.render.InvisibleEntityRenderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.FALLOUT_DRYING.get(),
            org.ffp.hbm1201nuclear.client.render.InvisibleEntityRenderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.NUKE_TOREX.get(),
            org.ffp.hbm1201nuclear.client.render.NukeTorexRenderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.SOLINIUM_CLOUD.get(),
            org.ffp.hbm1201nuclear.client.render.SoliniumCloudRenderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.FLEIJA_CLOUD.get(),
            org.ffp.hbm1201nuclear.client.render.FleijaCloudRenderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.NUKE_MUKE.get(),
            org.ffp.hbm1201nuclear.client.render.NukeMukeRenderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.NUKE_CLOUD_MK4.get(),
            org.ffp.hbm1201nuclear.client.render.NukeCloudMk4Renderer::new);
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.FALLOUT_RAIN.get(),
            org.ffp.hbm1201nuclear.client.render.FalloutRainRenderer::new);
        // Effect entities without a model: a missing renderer crashes the client in shouldRender.
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.FIREWORK_ROCKET.get(),
            context -> new org.ffp.hbm1201nuclear.client.render.ItemStackEntityRenderer<>(
                context, new net.minecraft.world.item.ItemStack(
                    net.minecraft.world.item.Items.FIREWORK_ROCKET), 0.6F, 0.15D));
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.SHRAPNEL.get(),
            context -> new org.ffp.hbm1201nuclear.client.render.ItemStackEntityRenderer<>(
                context, new net.minecraft.world.item.ItemStack(
                    net.minecraft.world.item.Items.IRON_NUGGET), 0.35F, 0.1D));
        event.registerEntityRenderer(
            org.ffp.hbm1201nuclear.common.init.ModEntities.FALLING_NUKE.get(),
            org.ffp.hbm1201nuclear.client.render.InvisibleEntityRenderer::new);
        Hbm1201machine.LOGGER.info("Registered MachineBerRenderer for machine block entities");
    }

    /**
     * The static-mesh shader: vanilla's entity-cutout fragment stage plus a vertex stage that takes
     * the pose and the per-part colour/light/overlay from uniforms (see {@link RbmkStaticMeshes}).
     */
    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws java.io.IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            "hbm1201machine:rbmk_static_mesh", RbmkStaticMeshes.FORMAT),
            RbmkStaticMeshes::setShader);
    }

    /** A resource reload replaces the shader instance; the baked GPU meshes go with it. */
    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager manager, ProfilerFiller profiler) {
                return null;
            }

            @Override
            protected void apply(Void unused, ResourceManager manager, ProfilerFiller profiler) {
                RbmkStaticMeshes.close();
                // Runtime OBJ tables are cached outside the model bakery; drop and re-check them.
                org.ffp.hbm1201machine.client.render.MissilePrebuiltVisuals.reload();
                org.ffp.hbm1201machine.client.render.MissilePrebuiltVisuals.validate();
                org.ffp.hbm1201machine.client.render.CompactLauncherRenderer.validate();
                org.ffp.hbm1201machine.client.render.LaunchPadRenderer.validate();
                org.ffp.hbm1201machine.client.render.LaunchPadLargeRenderer.validate();
                org.ffp.hbm1201machine.client.render.LaunchPadRustedRenderer.validate();
                org.ffp.hbm1201machine.client.render.LanternRenderer.validate();
                org.ffp.hbm1201machine.client.render.PanelObj.clearCache();
                org.ffp.hbm1201machine.client.render.TeslaRenderer.validate();
            }
        });
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "pump_rotor"), PumpRotorController::new);
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "pump_arms"), PumpArmsController::new);
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "pump_piston"), PumpPistonController::new);
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "oven_door"), OvenDoorController::new);
            // Radiobox lever: old rotation 20° (off) / 160° (on), see PestControlLeverController.
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "pest_control_lever"),
                PestControlLeverController::new);
            // Forcefield: spinning top ring + procedural wireframe field sphere.
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "forcefield_top"),
                ForceFieldTopController::new);
            MachineRenderRegistry.registerOverlay(
                new ResourceLocation(Hbm1201machine.MODID, "machine_forcefield"),
                ForceFieldOverlayRenderer::new);
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "microwave_plate"),
                MicrowavePlateController::new);
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "sawmill_blade"),
                () -> new SawmillSpinController("Blade", -2.0F));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "sawmill_gear_left"),
                () -> new SawmillSpinController("GearLeft", 1.0F));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "sawmill_gear_right"),
                () -> new SawmillSpinController("GearRight", -1.0F));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "pumpjack_rotor"),
                () -> new PumpjackAnimationController("Rotor"));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "pumpjack_head"),
                () -> new PumpjackAnimationController("Head"));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "pumpjack_carriage"),
                () -> new PumpjackAnimationController("Carriage"));
            // Soyuz launcher: old SoyuzLauncherPronter rotates the tower +45 deg and support -45 deg.
            // The 2026-11-10 flip was wrong; keep the source signs (outward opening).
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "soyuz_launcher_tower"),
                () -> new SoyuzLauncherAnimationController("tower", 1.0F));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "soyuz_launcher_support"),
                () -> new SoyuzLauncherAnimationController("support", -1.0F));
            // Excavator: two crusher wheels, the rotating/extending drill and its shaft segments.
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "excavator_crusher_1"),
                () -> new ExcavatorAnimationController("Crusher1"));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "excavator_crusher_2"),
                () -> new ExcavatorAnimationController("Crusher2"));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "excavator_drill"),
                () -> new ExcavatorAnimationController("Drillbit"));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "excavator_shaft"),
                () -> new ExcavatorAnimationController("Shaft"));
            // Mining laser: pivot yaw / laser pitch, plus the spiral beam in the Laser controller.
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "laser_pivot"),
                () -> new LaserAimController("Pivot"));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "laser_laser"),
                () -> new LaserAimController("Laser"));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "fluid_tank_surface"),
                FluidTankSurfaceController::new);
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "fluid_hazard_labels"),
                FluidHazardLabelsController::new);
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "fluid_sphere"),
                FluidSphereController::new);
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "fluid_level_box"),
                FluidLevelBoxController::new);
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "autosaw_arm"),
                AutosawArmController::new);
            // FEnSU flywheel: reuses the sawmill spin integrator (speed comes from renderSpeed).
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "fensu_disc"),
                () -> new SawmillSpinController("Disc", 1.0F));
            for (String kind : new String[]{"basin", "mold", "tank", "channel", "crucible", "caster"}) {
                MachineRenderRegistry.registerController(
                    new ResourceLocation(Hbm1201machine.MODID, "foundry_molten_" + kind),
                    () -> new FoundryMoltenController(FoundryMoltenController.Kind.valueOf(
                        kind.toUpperCase(java.util.Locale.ROOT))));
            }
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "industrial_turbine_gauge"),
                IndustrialTurbineGaugeController::new);
            // Radar screen: blip sprites from the old GUI atlas, driven by RadarDataPacket.
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "radar_screen"),
                RadarScreenController::new);
            // Satellite ground station: rotor yaw and dish pitch, driven by the synced state.
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "satlink_rotor"),
                () -> new SatLinkController("Rotor"));
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "satlink_dish"),
                () -> new SatLinkController("Dish"));
            // Fan: spin around the six-way facing axis (pre-rotated blade models).
            MachineRenderRegistry.registerController(
                new ResourceLocation(Hbm1201machine.MODID, "fan_blades"),
                FanBladesController::new);

            MenuScreens.register(ModMenus.TURRET_CHEKHOV.get(),
                org.ffp.hbm1201machine.client.screen.TurretChekhovScreen::new);
            MenuScreens.register(ModMenus.TURRET_SENTRY.get(),
                org.ffp.hbm1201machine.client.screen.TurretSentryScreen::new);
            MenuScreens.register(ModMenus.TURRET_FRITZ.get(),
                org.ffp.hbm1201machine.client.screen.TurretFritzScreen::new);
            MenuScreens.register(ModMenus.TURRET_RICHARD.get(),
                org.ffp.hbm1201machine.client.screen.TurretRichardScreen::new);
            MenuScreens.register(ModMenus.TURRET_JEREMY.get(),
                org.ffp.hbm1201machine.client.screen.TurretJeremyScreen::new);
            MenuScreens.register(ModMenus.TURRET_FRIENDLY.get(),
                org.ffp.hbm1201machine.client.screen.TurretFriendlyScreen::new);
            MenuScreens.register(ModMenus.TURRET_HOWARD.get(),
                org.ffp.hbm1201machine.client.screen.TurretHowardScreen::new);
            MenuScreens.register(ModMenus.TURRET_MAXWELL.get(),
                org.ffp.hbm1201machine.client.screen.TurretMaxwellScreen::new);
            MenuScreens.register(ModMenus.TURRET_ARTY.get(),
                org.ffp.hbm1201machine.client.screen.TurretArtyScreen::new);
            MenuScreens.register(ModMenus.TURRET_TAUON.get(),
                org.ffp.hbm1201machine.client.screen.TurretTauonScreen::new);
            MenuScreens.register(ModMenus.TURRET_HIMARS.get(),
                org.ffp.hbm1201machine.client.screen.TurretHimarsScreen::new);
            MenuScreens.register(ModMenus.PWR_CONTROLLER.get(),
                org.ffp.hbm1201machine.client.screen.PwrScreen::new);
            MenuScreens.register(ModMenus.FUSION_TORUS.get(),
                org.ffp.hbm1201machine.client.screen.FusionTorusScreen::new);
            MenuScreens.register(ModMenus.FUSION_KLYSTRON.get(),
                org.ffp.hbm1201machine.client.screen.FusionKlystronScreen::new);
            MenuScreens.register(ModMenus.FUSION_BREEDER.get(),
                org.ffp.hbm1201machine.client.screen.FusionBreederScreen::new);
            MenuScreens.register(ModMenus.ICF.get(),
                org.ffp.hbm1201machine.client.screen.IcfScreen::new);
            MenuScreens.register(ModMenus.PA_SOURCE.get(),
                org.ffp.hbm1201machine.client.screen.PaScreen::new);
            MenuScreens.register(ModMenus.PA_RFC.get(),
                org.ffp.hbm1201machine.client.screen.PaScreen::new);
            MenuScreens.register(ModMenus.PA_QUADRUPOLE.get(),
                org.ffp.hbm1201machine.client.screen.PaScreen::new);
            MenuScreens.register(ModMenus.PA_DIPOLE.get(),
                org.ffp.hbm1201machine.client.screen.PaScreen::new);
            MenuScreens.register(ModMenus.PA_DETECTOR.get(),
                org.ffp.hbm1201machine.client.screen.PaScreen::new);
            MenuScreens.register(ModMenus.ICF_PRESS.get(),
                org.ffp.hbm1201machine.client.screen.IcfPressScreen::new);
            MenuScreens.register(ModMenus.DFC_CORE.get(),
                org.ffp.hbm1201machine.client.screen.DfcCoreScreen::new);
            MenuScreens.register(ModMenus.DFC_EMITTER.get(),
                org.ffp.hbm1201machine.client.screen.DfcEmitterScreen::new);
            MenuScreens.register(ModMenus.DFC_STABILIZER.get(),
                org.ffp.hbm1201machine.client.screen.DfcStabilizerScreen::new);
            MenuScreens.register(ModMenus.DFC_INJECTOR.get(),
                org.ffp.hbm1201machine.client.screen.DfcInjectorScreen::new);
            MenuScreens.register(ModMenus.DFC_RECEIVER.get(),
                org.ffp.hbm1201machine.client.screen.DfcReceiverScreen::new);
            MenuScreens.register(ModMenus.WATZ.get(),
                org.ffp.hbm1201machine.client.screen.WatzScreen::new);
            MenuScreens.register(ModMenus.RBMK_ROD.get(),
                org.ffp.hbm1201machine.client.screen.RbmkFuelScreen::new);
            MenuScreens.register(ModMenus.RBMK_CONTROL.get(),
                org.ffp.hbm1201machine.client.screen.RbmkControlScreen::new);
            MenuScreens.register(ModMenus.RBMK_CONSOLE.get(),
                org.ffp.hbm1201machine.client.screen.RbmkConsoleScreen::new);
            MenuScreens.register(ModMenus.RBMK_BOILER.get(),
                org.ffp.hbm1201machine.client.screen.RbmkBoilerScreen::new);
            MenuScreens.register(ModMenus.RBMK_HEATER.get(),
                org.ffp.hbm1201machine.client.screen.RbmkHeaterScreen::new);
            MenuScreens.register(ModMenus.RBMK_CONTROL_AUTO.get(),
                org.ffp.hbm1201machine.client.screen.RbmkAutoControlScreen::new);
            MenuScreens.register(ModMenus.RBMK_STORAGE.get(),
                org.ffp.hbm1201machine.client.screen.RbmkStorageScreen::new);
            MenuScreens.register(ModMenus.RBMK_OUTGASSER.get(),
                org.ffp.hbm1201machine.client.screen.RbmkOutgasserScreen::new);
            MenuScreens.register(ModMenus.RBMK_GAUGE.get(),
                org.ffp.hbm1201machine.client.screen.RbmkGaugeScreen::new);
            MenuScreens.register(ModMenus.RBMK_INDICATOR.get(),
                org.ffp.hbm1201machine.client.screen.RbmkIndicatorScreen::new);
            MenuScreens.register(ModMenus.RBMK_NUMITRON.get(),
                org.ffp.hbm1201machine.client.screen.RbmkNumitronScreen::new);
            MenuScreens.register(ModMenus.RBMK_GRAPH.get(),
                org.ffp.hbm1201machine.client.screen.RbmkGraphScreen::new);
            MenuScreens.register(ModMenus.RBMK_KEYPAD.get(),
                org.ffp.hbm1201machine.client.screen.RbmkKeypadScreen::new);
            MenuScreens.register(ModMenus.RBMK_LEVER.get(),
                org.ffp.hbm1201machine.client.screen.RbmkLeverScreen::new);
            MenuScreens.register(ModMenus.RBMK_TERMINAL.get(),
                org.ffp.hbm1201machine.client.screen.RbmkTerminalScreen::new);
            MenuScreens.register(ModMenus.RBMK_CRANE_CONSOLE.get(),
                org.ffp.hbm1201machine.client.screen.RbmkCraneConsoleScreen::new);
            MenuScreens.register(ModMenus.RBMK_AUTOLOADER.get(),
                org.ffp.hbm1201machine.client.screen.RbmkAutoloaderScreen::new);
            MenuScreens.register(ModMenus.RADIO_TORCH_READER.get(),
                org.ffp.hbm1201machine.client.screen.RadioTorchReaderScreen::new);
            MenuScreens.register(ModMenus.RADIO_TORCH_CONTROLLER.get(),
                org.ffp.hbm1201machine.client.screen.RadioTorchControllerScreen::new);
            MenuScreens.register(ModMenus.RADIO_TORCH_SENDER.get(),
                org.ffp.hbm1201machine.client.screen.RadioTorchSenderScreen::new);
            MenuScreens.register(ModMenus.RADIO_TORCH_RECEIVER.get(),
                org.ffp.hbm1201machine.client.screen.RadioTorchReceiverScreen::new);
            MenuScreens.register(ModMenus.RADIO_TORCH_COUNTER.get(),
                org.ffp.hbm1201machine.client.screen.RadioTorchCounterScreen::new);
            MenuScreens.register(ModMenus.RADIO_TORCH_LOGIC.get(),
                org.ffp.hbm1201machine.client.screen.RadioTorchLogicScreen::new);
            MenuScreens.register(ModMenus.RADIO_TELEX.get(),
                org.ffp.hbm1201machine.client.screen.RadioTelexScreen::new);
            MenuScreens.register(ModMenus.FLUID_CONFIG.get(), FluidConfigScreen::new);
            MenuScreens.register(ModMenus.FLOW_CONTROL_PUMP.get(), FlowControlPumpScreen::new);
            MenuScreens.register(ModMenus.FLUID_PORTS.get(), FluidPortScreen::new);
            MenuScreens.register(ModMenus.FACE_CONFIG.get(), MachineFaceConfigScreen::new);
            MenuScreens.register(ModMenus.RADIOREC.get(), RadioRecScreen::new);
            MenuScreens.register(ModMenus.FORCEFIELD.get(), ForceFieldScreen::new);
            MenuScreens.register(ModMenus.HEATER_ELECTRIC.get(), HeaterElectricScreen::new);
            MenuScreens.register(ModMenus.FLUID_TANK.get(), FluidTankScreen::new);
            MenuScreens.register(ModMenus.PUMP_ELECTRIC.get(), PumpElectricScreen::new);
            MenuScreens.register(ModMenus.FURNACE_IRON.get(), FurnaceIronScreen::new);
            MenuScreens.register(ModMenus.FURNACE_STEEL.get(), FurnaceSteelScreen::new);
            MenuScreens.register(ModMenus.FURNACE_BRICK.get(), FurnaceBrickScreen::new);
            MenuScreens.register(ModMenus.FURNACE_COMBINATION.get(), FurnaceCombinationScreen::new);
            MenuScreens.register(ModMenus.SOLDERING_STATION.get(), SolderingStationScreen::new);
            MenuScreens.register(ModMenus.PYROOVEN.get(), PyroOvenScreen::new);
            MenuScreens.register(ModMenus.PRECASS.get(), PrecAssScreen::new);
            MenuScreens.register(ModMenus.DIFURNACE.get(), DifurnaceScreen::new);
            MenuScreens.register(ModMenus.BLAST_FURNACE.get(), BlastFurnaceScreen::new);
            MenuScreens.register(ModMenus.ANVIL.get(),
                org.ffp.hbm1201nuclear.client.screen.AnvilScreen::new);
            MenuScreens.register(ModMenus.ASSEMBLY_FACTORY.get(), AssemblyFactoryScreen::new);
            MenuScreens.register(ModMenus.HEATER_FIREBOX.get(), HeaterFireboxScreen::new);
            MenuScreens.register(ModMenus.HEATER_OVEN.get(), HeaterOvenScreen::new);
            MenuScreens.register(ModMenus.HEATER_OILBURNER.get(), HeaterOilburnerScreen::new);
            MenuScreens.register(ModMenus.HEATER_HEATEX.get(), HeaterHeatexScreen::new);
            MenuScreens.register(ModMenus.ARC_FURNACE.get(), ArcFurnaceScreen::new);
            MenuScreens.register(ModMenus.WOOD_BURNER.get(), WoodBurnerScreen::new);
            MenuScreens.register(ModMenus.MACHINE_PRESS.get(), MachinePressScreen::new);
            MenuScreens.register(ModMenus.MICROWAVE.get(), MicrowaveScreen::new);
            MenuScreens.register(ModMenus.MINING_LASER.get(), MiningLaserScreen::new);
            MenuScreens.register(ModMenus.AUTOCRAFTER.get(), AutocrafterScreen::new);
            MenuScreens.register(ModMenus.FUNNEL.get(), FunnelScreen::new);
            MenuScreens.register(ModMenus.CRUCIBLE.get(), org.ffp.hbm1201machine.client.screen.CrucibleScreen::new);
            MenuScreens.register(ModMenus.STRAND_CASTER.get(), org.ffp.hbm1201machine.client.screen.StrandCasterScreen::new);
            MenuScreens.register(ModMenus.ZIRNOX.get(),
                org.ffp.hbm1201nuclear.client.screen.ZirnoxScreen::new);
            MenuScreens.register(ModMenus.NUKE_BOY.get(),
                org.ffp.hbm1201nuclear.client.screen.NukeBoyScreen::new);
            MenuScreens.register(ModMenus.COMPONENT_NUKE.get(),
                org.ffp.hbm1201nuclear.client.screen.ComponentNukeScreen::new);
            MenuScreens.register(ModMenus.NUKE_TSAR.get(),
                org.ffp.hbm1201nuclear.client.screen.NukeTsarScreen::new);
            MenuScreens.register(ModMenus.NUKE_N2.get(),
                org.ffp.hbm1201nuclear.client.screen.NukeN2Screen::new);
            MenuScreens.register(ModMenus.NUKE_FSTBMB.get(),
                org.ffp.hbm1201nuclear.client.screen.NukeFstbmbScreen::new);
            MenuScreens.register(ModMenus.NUKE_CUSTOM.get(),
                org.ffp.hbm1201nuclear.client.screen.NukeCustomScreen::new);
            MenuScreens.register(ModMenus.BOMB_MULTI.get(),
                org.ffp.hbm1201nuclear.client.screen.BombMultiScreen::new);
            MenuScreens.register(ModMenus.NUKE_PROTOTYPE.get(),
                org.ffp.hbm1201nuclear.client.screen.NukePrototypeScreen::new);
            MenuScreens.register(ModMenus.ARMOR_TABLE.get(),
                org.ffp.hbm1201nuclear.client.screen.ArmorTableScreen::new);
            MenuScreens.register(ModMenus.OIL_WELL.get(), OilWellScreen::new);
            MenuScreens.register(ModMenus.GAS_FLARE.get(), GasFlareScreen::new);
            MenuScreens.register(ModMenus.ASHPIT.get(), AshpitScreen::new);
            MenuScreens.register(ModMenus.SAT_LINKER.get(), SatLinkerScreen::new);
            MenuScreens.register(ModMenus.SAT_DOCK.get(), SatDockScreen::new);
            MenuScreens.register(ModMenus.MASS_STORAGE.get(), MassStorageScreen::new);
            MenuScreens.register(ModMenus.RADAR.get(), RadarScreen::new);
            MenuScreens.register(ModMenus.SOYUZ_LAUNCHER.get(), SoyuzLauncherScreen::new);
            MenuScreens.register(ModMenus.SOYUZ_CAPSULE.get(), SoyuzCapsuleScreen::new);
            MenuScreens.register(ModMenus.ARC_WELDER.get(), ArcWelderScreen::new);
            MenuScreens.register(ModMenus.SHREDDER.get(), ShredderScreen::new);
            MenuScreens.register(ModMenus.ASSEMBLY_MACHINE.get(), AssemblyMachineScreen::new);
            MenuScreens.register(ModMenus.ELECTRIC_PRESS.get(), ElectricPressScreen::new);
            MenuScreens.register(ModMenus.BATTERY.get(), BatteryScreen::new);
            MenuScreens.register(ModMenus.BATTERY_SOCKET.get(), BatterySocketScreen::new);
            MenuScreens.register(ModMenus.COMPRESSOR.get(), CompressorScreen::new);
            MenuScreens.register(ModMenus.DIESEL.get(), DieselScreen::new);
            MenuScreens.register(ModMenus.COMBUSTION_ENGINE.get(), CombustionEngineScreen::new);
            MenuScreens.register(ModMenus.LARGE_TURBINE.get(), LargeTurbineScreen::new);
            MenuScreens.register(ModMenus.TURBINEGAS.get(), GasTurbineScreen::new);
            MenuScreens.register(ModMenus.BARREL.get(), BarrelScreen::new);
            MenuScreens.register(ModMenus.TURBOFAN.get(), TurbofanScreen::new);
            MenuScreens.register(ModMenus.VACUUM_DISTILL.get(), VacuumDistillScreen::new);
            MenuScreens.register(ModMenus.REFINERY.get(), RefineryScreen::new);
            MenuScreens.register(ModMenus.CATALYTIC_REFORMER.get(), CatalyticReformerScreen::new);
            MenuScreens.register(ModMenus.COKER.get(), CokerScreen::new);
            MenuScreens.register(ModMenus.CENTRIFUGE.get(), CentrifugeScreen::new);
            MenuScreens.register(ModMenus.GASCENT.get(), GasCentrifugeScreen::new);
            MenuScreens.register(ModMenus.CRYSTALLIZER.get(), CrystallizerScreen::new);
            MenuScreens.register(ModMenus.ROTARY_FURNACE.get(), RotaryFurnaceScreen::new);
            MenuScreens.register(ModMenus.SILEX.get(), SilexScreen::new);
            MenuScreens.register(ModMenus.FEL.get(), FelScreen::new);
            MenuScreens.register(ModMenus.RADIOLYSIS.get(), RadiolysisScreen::new);
            MenuScreens.register(ModMenus.RADGEN.get(), RadgenScreen::new);
            MenuScreens.register(ModMenus.RTG.get(), RtgScreen::new);
            MenuScreens.register(ModMenus.RTG_FURNACE.get(), RtgFurnaceScreen::new);
            MenuScreens.register(ModMenus.RTG_DIFURNACE.get(), RtgDifurnaceScreen::new);
            MenuScreens.register(ModMenus.ROCK_MILL.get(), RockMillScreen::new);
            MenuScreens.register(ModMenus.ANNIHILATOR.get(), AnnihilatorScreen::new);
            MenuScreens.register(ModMenus.PUREX.get(), PurexScreen::new);
            MenuScreens.register(ModMenus.SUPERCOMPUTER.get(), SupercomputerScreen::new);
            MenuScreens.register(ModMenus.TAPE_DRIVE.get(), TapeDriveScreen::new);
            MenuScreens.register(ModMenus.RESEARCH_REACTOR.get(), ResearchReactorScreen::new);
            MenuScreens.register(ModMenus.BREEDER.get(), BreederScreen::new);
            MenuScreens.register(ModMenus.REACTOR_CONTROL.get(), ReactorControlScreen::new);
            MenuScreens.register(ModMenus.CRATE.get(), CrateScreen::new);
            MenuScreens.register(ModMenus.FILING_CABINET.get(), FilingCabinetScreen::new);
            MenuScreens.register(ModMenus.STORAGE_DRUM.get(), StorageDrumScreen::new);
            MenuScreens.register(ModMenus.WASTE_DRUM.get(), WasteDrumScreen::new);
            MenuScreens.register(ModMenus.KEY_FORGE.get(), KeyForgeScreen::new);
            MenuScreens.register(ModMenus.EXPOSURE_CHAMBER.get(), ExposureChamberScreen::new);
            MenuScreens.register(ModMenus.CYCLOTRON.get(), CyclotronScreen::new);
            MenuScreens.register(ModMenus.ELECTROLYSER.get(), ElectrolyserScreen::new);
            MenuScreens.register(ModMenus.ELECTROLYSER_METAL.get(), ElectrolyserMetalScreen::new);
            MenuScreens.register(ModMenus.HYDROTREATER.get(), HydrotreaterScreen::new);
            MenuScreens.register(ModMenus.LIQUEFACTOR.get(), LiquefactorScreen::new);
            MenuScreens.register(ModMenus.ORE_SLOPPER.get(), OreSlopperScreen::new);
            MenuScreens.register(ModMenus.EXCAVATOR.get(), ExcavatorScreen::new);
            MenuScreens.register(ModMenus.SOLIDIFIER.get(), SolidifierScreen::new);
            MenuScreens.register(ModMenus.MIXER.get(), MixerScreen::new);
            MenuScreens.register(ModMenus.CHEMICAL_PLANT.get(), ChemicalPlantScreen::new);
            MenuScreens.register(ModMenus.CHEMICAL_FACTORY.get(), ChemicalFactoryScreen::new);
            MenuScreens.register(ModMenus.MISSILE_ASSEMBLY.get(),
                MissileAssemblyScreen::new);
            MenuScreens.register(ModMenus.LAUNCH_TABLE.get(), LaunchTableScreen::new);
            MenuScreens.register(ModMenus.COMPACT_LAUNCHER.get(),
                org.ffp.hbm1201machine.client.screen.CompactLauncherScreen::new);
            MenuScreens.register(ModMenus.LAUNCH_PAD.get(),
                org.ffp.hbm1201machine.client.screen.LaunchPadScreen::new);
            MenuScreens.register(ModMenus.LAUNCH_PAD_RUSTED.get(),
                org.ffp.hbm1201machine.client.screen.LaunchPadRustedScreen::new);

            // Dev fail-fast: force MachineGuiTextures to initialize here. A bad ResourceLocation
            // path (CMD-287) otherwise breaks the class permanently and every machine screen
            // fails silently when Forge creates it inside enqueueWork.
            if (!net.minecraftforge.fml.loading.FMLEnvironment.production) {
                try {
                    org.ffp.hbm1201machine.client.screen.MachineGuiTextures.FURNACE_IRON.toString();
                    Hbm1201machine.LOGGER.info("[hbm-screen] MachineGuiTextures initialized");
                } catch (Throwable t) {
                    Hbm1201machine.LOGGER.error(
                        "[hbm-screen] MachineGuiTextures initialization failed", t);
                    throw t;
                }
            }
        });
    }
}
