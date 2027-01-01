package org.ffp.hbm1201machine.common.init;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.blockentity.BoxDuctBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.CableBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.CableBoxBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.CableClassicBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.CrusherBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.ElectricFurnaceBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.FlowControlPumpBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.GaugeCableBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.GaugeDuctBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.GeneratorBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.PaintableCableBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.PaintableDuctBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.ItemEndpointBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.ItemPipeBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.PipeAnchorBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.SlagBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretArtyBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretChekhovBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretFritzBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretFriendlyBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretHowardBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretJeremyBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretMaxwellBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretRichardBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretSentryBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretTauonBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.TurretHimarsBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkLoaderBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkSteamPortBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkStructurePartBlockEntity;
import org.ffp.hbm1201machine.common.ror.RadioTelexBlockEntity;
import org.ffp.hbm1201machine.common.ror.RadioTorchControllerBlockEntity;
import org.ffp.hbm1201machine.common.ror.RadioTorchCounterBlockEntity;
import org.ffp.hbm1201machine.common.ror.RadioTorchLogicBlockEntity;
import org.ffp.hbm1201machine.common.ror.RadioTorchReaderBlockEntity;
import org.ffp.hbm1201machine.common.ror.RadioTorchReceiverBlockEntity;
import org.ffp.hbm1201machine.common.ror.RadioTorchSenderBlockEntity;

/** Block entity registry for the machine module. */
public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Hbm1201machine.MODID);

    public static final RegistryObject<BlockEntityType<GeneratorBlockEntity>> GENERATOR =
        BLOCK_ENTITY_TYPES.register("generator",
            () -> BlockEntityType.Builder.of(GeneratorBlockEntity::new, ModBlocks.GENERATOR.get()).build(null));

    public static final RegistryObject<BlockEntityType<ElectricFurnaceBlockEntity>> ELECTRIC_FURNACE =
        BLOCK_ENTITY_TYPES.register("electric_furnace",
            () -> BlockEntityType.Builder.of(ElectricFurnaceBlockEntity::new, ModBlocks.ELECTRIC_FURNACE.get()).build(null));

    public static final RegistryObject<BlockEntityType<CableBlockEntity>> CABLE =
        BLOCK_ENTITY_TYPES.register("cable",
            () -> BlockEntityType.Builder.of(CableBlockEntity::new,
                ModBlocks.CABLE.get(), ModBlocks.CABLE_MV.get(),
                ModBlocks.CABLE_HV.get(), ModBlocks.CABLE_EV.get()).build(null));

    public static final RegistryObject<BlockEntityType<CrusherBlockEntity>> CRUSHER =
        BLOCK_ENTITY_TYPES.register("crusher",
            () -> BlockEntityType.Builder.of(CrusherBlockEntity::new, ModBlocks.CRUSHER.get()).build(null));

    public static final RegistryObject<BlockEntityType<FluidPipeBlockEntity>> FLUID_PIPE =
        BLOCK_ENTITY_TYPES.register("fluid_pipe",
            () -> BlockEntityType.Builder.of(FluidPipeBlockEntity::new, ModBlocks.FLUID_PIPE.get()).build(null));

    /** All 15 box-duct blocks share one BE implementation/type. */
    public static final RegistryObject<BlockEntityType<BoxDuctBlockEntity>> BOX_DUCT =
        BLOCK_ENTITY_TYPES.register("box_duct",
            () -> BlockEntityType.Builder.of(BoxDuctBlockEntity::new, boxDuctBlocks()).build(null));

    private static Block[] boxDuctBlocks() {
        Block[] blocks = new Block[20];
        int i = 0;
        for (int material = 0; material < 3; material++) {
            for (int size = 0; size < 5; size++) {
                blocks[i++] = ModBlocks.BOX_DUCTS[material][size].get();
            }
        }
        for (int size = 0; size < 5; size++) {
            blocks[i++] = ModBlocks.EXHAUST_DUCTS[size].get();
        }
        return blocks;
    }

    public static final RegistryObject<BlockEntityType<CableClassicBlockEntity>> CABLE_CLASSIC =
        BLOCK_ENTITY_TYPES.register("cable_classic",
            () -> BlockEntityType.Builder.of(CableClassicBlockEntity::new,
                ModBlocks.CABLE_CLASSIC.get()).build(null));

    public static final RegistryObject<BlockEntityType<CableBoxBlockEntity>> CABLE_BOX =
        BLOCK_ENTITY_TYPES.register("cable_box",
            () -> BlockEntityType.Builder.of(CableBoxBlockEntity::new,
                ModBlocks.CABLE_BOXES[0].get(), ModBlocks.CABLE_BOXES[1].get(),
                ModBlocks.CABLE_BOXES[2].get(), ModBlocks.CABLE_BOXES[3].get(),
                ModBlocks.CABLE_BOXES[4].get()).build(null));

    public static final RegistryObject<BlockEntityType<GaugeDuctBlockEntity>> GAUGE_DUCT =
        BLOCK_ENTITY_TYPES.register("gauge_duct",
            () -> BlockEntityType.Builder.of(GaugeDuctBlockEntity::new,
                ModBlocks.GAUGE_DUCT.get()).build(null));
    public static final RegistryObject<BlockEntityType<PaintableDuctBlockEntity>> PAINTABLE_DUCT =
        BLOCK_ENTITY_TYPES.register("paintable_duct",
            () -> BlockEntityType.Builder.of(PaintableDuctBlockEntity::new,
                ModBlocks.PAINTABLE_DUCT.get()).build(null));
    public static final RegistryObject<BlockEntityType<GaugeCableBlockEntity>> GAUGE_CABLE =
        BLOCK_ENTITY_TYPES.register("gauge_cable",
            () -> BlockEntityType.Builder.of(GaugeCableBlockEntity::new,
                ModBlocks.GAUGE_CABLE.get()).build(null));
    public static final RegistryObject<BlockEntityType<PaintableCableBlockEntity>> PAINTABLE_CABLE =
        BLOCK_ENTITY_TYPES.register("paintable_cable",
            () -> BlockEntityType.Builder.of(PaintableCableBlockEntity::new,
                ModBlocks.PAINTABLE_CABLE.get()).build(null));

    public static final RegistryObject<BlockEntityType<PipeAnchorBlockEntity>> PIPE_ANCHOR =
        BLOCK_ENTITY_TYPES.register("pipe_anchor",
            () -> BlockEntityType.Builder.of(PipeAnchorBlockEntity::new,
                ModBlocks.PIPE_ANCHOR.get(), ModBlocks.EXHAUST_PIPE_ANCHOR.get()).build(null));

    public static final RegistryObject<BlockEntityType<FlowControlPumpBlockEntity>> FLOW_CONTROL_PUMP =
        BLOCK_ENTITY_TYPES.register("flow_control_pump",
            () -> BlockEntityType.Builder.of(FlowControlPumpBlockEntity::new,
                ModBlocks.FLOW_CONTROL_PUMP.get()).build(null));

    public static final RegistryObject<BlockEntityType<ItemPipeBlockEntity>> ITEM_PIPE =
        BLOCK_ENTITY_TYPES.register("item_pipe",
            () -> BlockEntityType.Builder.of(ItemPipeBlockEntity::new, ModBlocks.ITEM_PIPE.get()).build(null));

    public static final RegistryObject<BlockEntityType<ItemEndpointBlockEntity>> ITEM_ENDPOINT =
        BLOCK_ENTITY_TYPES.register("item_endpoint",
            () -> BlockEntityType.Builder.of(ItemEndpointBlockEntity::new, ModBlocks.ITEM_ENDPOINT.get()).build(null));

    public static final RegistryObject<BlockEntityType<SlagBlockEntity>> SLAG =
        BLOCK_ENTITY_TYPES.register("slag",
            () -> BlockEntityType.Builder.of(SlagBlockEntity::new, ModBlocks.SLAG.get()).build(null));

    /** One type covering every RBMK column block (fuel/control/console construct their own BEs). */
    public static final RegistryObject<BlockEntityType<RbmkColumnBlockEntity>> RBMK_COLUMN =
        BLOCK_ENTITY_TYPES.register("rbmk_column",
            () -> BlockEntityType.Builder.of(RbmkColumnBlockEntity::create,
                ModBlocks.RBMK_BLANK.get(), ModBlocks.RBMK_MODERATOR.get(),
                ModBlocks.RBMK_REFLECTOR.get(), ModBlocks.RBMK_ABSORBER.get(),
                ModBlocks.RBMK_ROD.get(), ModBlocks.RBMK_ROD_MOD.get(),
                ModBlocks.RBMK_ROD_REASIM.get(), ModBlocks.RBMK_ROD_REASIM_MOD.get(),
                ModBlocks.RBMK_CONTROL.get(), ModBlocks.RBMK_CONTROL_MOD.get(),
                ModBlocks.RBMK_CONTROL_REASIM.get(),
                ModBlocks.RBMK_CONTROL_REASIM_AUTO.get(),
                ModBlocks.RBMK_CONSOLE.get(), ModBlocks.RBMK_BOILER.get(),
                ModBlocks.RBMK_COOLER.get(), ModBlocks.RBMK_HEATER.get(),
                ModBlocks.RBMK_CONTROL_AUTO.get(), ModBlocks.RBMK_STORAGE.get(),
                ModBlocks.RBMK_OUTGASSER.get(), ModBlocks.RBMK_GAUGE.get(),
                ModBlocks.RBMK_INDICATOR.get(), ModBlocks.RBMK_NUMITRON.get(),
                ModBlocks.RBMK_GRAPH.get(), ModBlocks.RBMK_KEYPAD.get(),
                ModBlocks.RBMK_LEVER.get(), ModBlocks.RBMK_DISPLAY.get(),
                ModBlocks.RBMK_TERMINAL.get(), ModBlocks.RBMK_AUTOLOADER.get())
                .build(null));

    /** Side blocks that feed/drain the ReaSim column water/steam buffers. */
    public static final RegistryObject<BlockEntityType<RbmkSteamPortBlockEntity>> RBMK_STEAM_PORT =
        BLOCK_ENTITY_TYPES.register("rbmk_steam_port",
            () -> BlockEntityType.Builder.of(RbmkSteamPortBlockEntity::new,
                ModBlocks.RBMK_STEAM_INLET.get(), ModBlocks.RBMK_STEAM_OUTLET.get())
                .build(null));

    public static final RegistryObject<BlockEntityType<RbmkCraneConsoleBlockEntity>>
        RBMK_CRANE_CONSOLE = BLOCK_ENTITY_TYPES.register("rbmk_crane_console",
            () -> BlockEntityType.Builder.of(RbmkCraneConsoleBlockEntity::new,
                ModBlocks.RBMK_CRANE_CONSOLE.get()).build(null));

    public static final RegistryObject<BlockEntityType<RbmkStructurePartBlockEntity>>
        RBMK_STRUCTURE_PART = BLOCK_ENTITY_TYPES.register("rbmk_structure_part",
            () -> BlockEntityType.Builder.of(RbmkStructurePartBlockEntity::new,
                ModBlocks.RBMK_STRUCTURE_PART.get()).build(null));

    public static final RegistryObject<BlockEntityType<RbmkLoaderBlockEntity>> RBMK_LOADER =
        BLOCK_ENTITY_TYPES.register("rbmk_loader",
            () -> BlockEntityType.Builder.of(RbmkLoaderBlockEntity::new,
                ModBlocks.RBMK_LOADER.get()).build(null));

    public static final RegistryObject<BlockEntityType<RadioTorchReaderBlockEntity>>
        RADIO_TORCH_READER = BLOCK_ENTITY_TYPES.register("radio_torch_reader",
            () -> BlockEntityType.Builder.of(RadioTorchReaderBlockEntity::new,
                ModBlocks.RADIO_TORCH_READER.get()).build(null));

    public static final RegistryObject<BlockEntityType<RadioTorchControllerBlockEntity>>
        RADIO_TORCH_CONTROLLER = BLOCK_ENTITY_TYPES.register("radio_torch_controller",
            () -> BlockEntityType.Builder.of(RadioTorchControllerBlockEntity::new,
                ModBlocks.RADIO_TORCH_CONTROLLER.get()).build(null));

    public static final RegistryObject<BlockEntityType<RadioTorchSenderBlockEntity>>
        RADIO_TORCH_SENDER = BLOCK_ENTITY_TYPES.register("radio_torch_sender",
            () -> BlockEntityType.Builder.of(RadioTorchSenderBlockEntity::new,
                ModBlocks.RADIO_TORCH_SENDER.get()).build(null));

    public static final RegistryObject<BlockEntityType<RadioTorchReceiverBlockEntity>>
        RADIO_TORCH_RECEIVER = BLOCK_ENTITY_TYPES.register("radio_torch_receiver",
            () -> BlockEntityType.Builder.of(RadioTorchReceiverBlockEntity::new,
                ModBlocks.RADIO_TORCH_RECEIVER.get()).build(null));

    public static final RegistryObject<BlockEntityType<RadioTorchCounterBlockEntity>>
        RADIO_TORCH_COUNTER = BLOCK_ENTITY_TYPES.register("radio_torch_counter",
            () -> BlockEntityType.Builder.of(RadioTorchCounterBlockEntity::new,
                ModBlocks.RADIO_TORCH_COUNTER.get()).build(null));

    public static final RegistryObject<BlockEntityType<RadioTorchLogicBlockEntity>>
        RADIO_TORCH_LOGIC = BLOCK_ENTITY_TYPES.register("radio_torch_logic",
            () -> BlockEntityType.Builder.of(RadioTorchLogicBlockEntity::new,
                ModBlocks.RADIO_TORCH_LOGIC.get()).build(null));

    public static final RegistryObject<BlockEntityType<RadioTelexBlockEntity>> RADIO_TELEX =
        BLOCK_ENTITY_TYPES.register("radio_telex",
            () -> BlockEntityType.Builder.of(RadioTelexBlockEntity::new,
                ModBlocks.RADIO_TELEX.get()).build(null));

    /** PWR controller (heat/flux/fuel state) and the assembled-cell proxy. */
    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.pwr.PwrControllerBlockEntity>> PWR_CONTROLLER =
        BLOCK_ENTITY_TYPES.register("pwr_controller",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.pwr.PwrControllerBlockEntity::new,
                ModBlocks.PWR_CONTROLLER.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.pwr.PwrPartBlockEntity>> PWR_PART =
        BLOCK_ENTITY_TYPES.register("pwr_part",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.pwr.PwrPartBlockEntity::new,
                ModBlocks.PWR_BLOCK.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity>> LAUNCH_TABLE =
        BLOCK_ENTITY_TYPES.register("launch_table",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity::new,
                ModBlocks.LAUNCH_TABLE.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.LaunchTablePartBlockEntity>>
        LAUNCH_TABLE_PART =
        BLOCK_ENTITY_TYPES.register("launch_table_part",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.LaunchTablePartBlockEntity::new,
                ModBlocks.LAUNCH_TABLE_PART.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.CompactLauncherBlockEntity>>
        COMPACT_LAUNCHER =
        BLOCK_ENTITY_TYPES.register("compact_launcher",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.CompactLauncherBlockEntity::new,
                ModBlocks.COMPACT_LAUNCHER.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.CompactLauncherPartBlockEntity>>
        COMPACT_LAUNCHER_PART =
        BLOCK_ENTITY_TYPES.register("compact_launcher_part",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.CompactLauncherPartBlockEntity::new,
                ModBlocks.COMPACT_LAUNCHER_PORT.get(), ModBlocks.COMPACT_LAUNCHER_PLATE.get())
                .build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.LaunchPadBlockEntity>> LAUNCH_PAD =
        BLOCK_ENTITY_TYPES.register("launch_pad",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.LaunchPadBlockEntity::new,
                ModBlocks.LAUNCH_PAD.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.LaunchPadPartBlockEntity>>
        LAUNCH_PAD_PART =
        BLOCK_ENTITY_TYPES.register("launch_pad_part",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.LaunchPadPartBlockEntity::new,
                ModBlocks.LAUNCH_PAD_PORT.get(), ModBlocks.LAUNCH_PAD_PLATE.get(),
                ModBlocks.LAUNCH_PAD_LARGE_PORT.get(), ModBlocks.LAUNCH_PAD_LARGE_PART.get())
                .build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.LaunchPadLargeBlockEntity>>
        LAUNCH_PAD_LARGE =
        BLOCK_ENTITY_TYPES.register("launch_pad_large",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.LaunchPadLargeBlockEntity::new,
                ModBlocks.LAUNCH_PAD_LARGE.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity>>
        LAUNCH_PAD_RUSTED =
        BLOCK_ENTITY_TYPES.register("launch_pad_rusted",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity::new,
                ModBlocks.LAUNCH_PAD_RUSTED.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedPartBlockEntity>>
        LAUNCH_PAD_RUSTED_PART =
        BLOCK_ENTITY_TYPES.register("launch_pad_rusted_part",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedPartBlockEntity::new,
                ModBlocks.LAUNCH_PAD_RUSTED_CORNER.get(),
                ModBlocks.LAUNCH_PAD_RUSTED_PLATE.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.MissileAssemblyBlockEntity>> MISSILE_ASSEMBLY =
        BLOCK_ENTITY_TYPES.register("machine_missile_assembly",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.MissileAssemblyBlockEntity::new,
                ModBlocks.MISSILE_ASSEMBLY.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusBlockEntity>> FUSION_TORUS =
        BLOCK_ENTITY_TYPES.register("fusion_torus",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusBlockEntity::new,
                ModBlocks.FUSION_TORUS.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.fusion.FusionShellBlockEntity>> FUSION_SHELL =
        BLOCK_ENTITY_TYPES.register("fusion_shell",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.fusion.FusionShellBlockEntity::new,
                ModBlocks.FUSION_TORUS.get()).build(null));

    // --- Albion particle accelerator -----------------------------------------------------------
    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.albion.PaSourceBlockEntity>> PA_SOURCE =
        BLOCK_ENTITY_TYPES.register("pa_source",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.albion.PaSourceBlockEntity::new,
                ModBlocks.PA_SOURCE.get()).build(null));
    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.albion.PaBeamlineBlockEntity>> PA_BEAMLINE =
        BLOCK_ENTITY_TYPES.register("pa_beamline",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.albion.PaBeamlineBlockEntity::new,
                ModBlocks.PA_BEAMLINE.get()).build(null));
    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.albion.PaRfcBlockEntity>> PA_RFC =
        BLOCK_ENTITY_TYPES.register("pa_rfc",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.albion.PaRfcBlockEntity::new,
                ModBlocks.PA_RFC.get()).build(null));
    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.albion.PaQuadrupoleBlockEntity>> PA_QUADRUPOLE =
        BLOCK_ENTITY_TYPES.register("pa_quadrupole",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.albion.PaQuadrupoleBlockEntity::new,
                ModBlocks.PA_QUADRUPOLE.get()).build(null));
    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.albion.PaDipoleBlockEntity>> PA_DIPOLE =
        BLOCK_ENTITY_TYPES.register("pa_dipole",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.albion.PaDipoleBlockEntity::new,
                ModBlocks.PA_DIPOLE.get()).build(null));
    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.albion.PaDetectorBlockEntity>> PA_DETECTOR =
        BLOCK_ENTITY_TYPES.register("pa_detector",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.albion.PaDetectorBlockEntity::new,
                ModBlocks.PA_DETECTOR.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.fusion.FusionStructBlockEntity>> FUSION_STRUCT =
        BLOCK_ENTITY_TYPES.register("fusion_struct",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.fusion.FusionStructBlockEntity::new,
                ModBlocks.FUSION_STRUCT.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.fusion.FusionKlystronBlockEntity>>
        FUSION_KLYSTRON = BLOCK_ENTITY_TYPES.register("fusion_klystron",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.fusion.FusionKlystronBlockEntity::new,
                ModBlocks.FUSION_KLYSTRON.get(),
                ModBlocks.FUSION_KLYSTRON_CREATIVE.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.fusion.FusionReceiverBlockEntity>>
        FUSION_RECEIVER = BLOCK_ENTITY_TYPES.register("fusion_receiver",
            () -> BlockEntityType.Builder.of(
                ModBlockEntities::receiverEntity,
                ModBlocks.FUSION_COLLECTOR.get(), ModBlocks.FUSION_COUPLER.get()).build(null));

    /** One generic type covering every skeleton machine block (see {@link MachineRegistry}). */
    public static final RegistryObject<BlockEntityType<MachineBlockEntity>> MACHINE =
        BLOCK_ENTITY_TYPES.register("machine",
            () -> BlockEntityType.Builder.of(MachineBlockEntity::new,
                ModBlocks.MACHINES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.door.LegacyDoorBlockEntity>> LEGACY_DOOR =
        BLOCK_ENTITY_TYPES.register("legacy_door",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.door.LegacyDoorBlockEntity::new,
                ModBlocks.legacyDoorBlocks()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.door.LegacyDoorPartBlockEntity>> LEGACY_DOOR_PART =
        BLOCK_ENTITY_TYPES.register("legacy_door_part",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.door.LegacyDoorPartBlockEntity::new,
                ModBlocks.LEGACY_DOOR_PART.get()).build(null));

    /** One type covering every sliced large-machine part block (see {@link ModBlocks#SLICED_PARTS}). */
    public static final RegistryObject<BlockEntityType<SlicedMachinePartBlockEntity>> SLICED_MACHINE_PART =
        BLOCK_ENTITY_TYPES.register("sliced_machine_part",
            () -> BlockEntityType.Builder.of(SlicedMachinePartBlockEntity::new,
                ModBlocks.SLICED_PARTS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.watz.WatzBlockEntity>> WATZ =
        BLOCK_ENTITY_TYPES.register("watz",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.watz.WatzBlockEntity::new,
                ModBlocks.WATZ.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.watz.WatzShellBlockEntity>> WATZ_SHELL =
        BLOCK_ENTITY_TYPES.register("watz_shell",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.watz.WatzShellBlockEntity::new,
                ModBlocks.WATZ.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.watz.WatzStructBlockEntity>> WATZ_STRUCT =
        BLOCK_ENTITY_TYPES.register("watz_struct",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.watz.WatzStructBlockEntity::new,
                ModBlocks.WATZ_STRUCT.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.fusion.FusionBreederBlockEntity>>
        FUSION_BREEDER = BLOCK_ENTITY_TYPES.register("fusion_breeder",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.fusion.FusionBreederBlockEntity::new,
                ModBlocks.FUSION_BREEDER.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.fusion.FusionBoilerBlockEntity>>
        FUSION_BOILER = BLOCK_ENTITY_TYPES.register("fusion_boiler",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.fusion.FusionBoilerBlockEntity::new,
                ModBlocks.FUSION_BOILER.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.fusion.FusionMhdtBlockEntity>>
        FUSION_MHDT = BLOCK_ENTITY_TYPES.register("fusion_mhdt",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.fusion.FusionMhdtBlockEntity::new,
                ModBlocks.FUSION_MHDT.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.icf.IcfBlockEntity>> ICF =
        BLOCK_ENTITY_TYPES.register("icf",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.icf.IcfBlockEntity::new,
                ModBlocks.ICF.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.icf.IcfControllerBlockEntity>> ICF_CONTROLLER =
        BLOCK_ENTITY_TYPES.register("icf_controller",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.icf.IcfControllerBlockEntity::new,
                ModBlocks.ICF_CONTROLLER.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.icf.IcfPressBlockEntity>> ICF_PRESS =
        BLOCK_ENTITY_TYPES.register("icf_press",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.icf.IcfPressBlockEntity::new,
                ModBlocks.ICF_PRESS.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.icf.IcfStructBlockEntity>> ICF_STRUCT =
        BLOCK_ENTITY_TYPES.register("icf_struct",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.icf.IcfStructBlockEntity::new,
                ModBlocks.ICF_STRUCT.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.icf.IcfLaserPortBlockEntity>> ICF_LASER_PORT =
        BLOCK_ENTITY_TYPES.register("icf_laser_port",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.icf.IcfLaserPortBlockEntity::new,
                ModBlocks.ICF_LASER_PORT.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.icf.IcfProxyBlockEntity>> ICF_PROXY =
        BLOCK_ENTITY_TYPES.register("icf_proxy",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.icf.IcfProxyBlockEntity::new,
                ModBlocks.ICF_BLOCK.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlockEntity>> DFC_CORE =
        BLOCK_ENTITY_TYPES.register("dfc_core",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlockEntity::new,
                ModBlocks.DFC_CORE.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.dfc.DfcEmitterBlockEntity>> DFC_EMITTER =
        BLOCK_ENTITY_TYPES.register("dfc_emitter",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.reactor.dfc.DfcEmitterBlockEntity::new,
                ModBlocks.DFC_EMITTER.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlockEntity>> DFC_PART =
        BLOCK_ENTITY_TYPES.register("dfc_part",
            () -> BlockEntityType.Builder.of(ModBlockEntities::dfcPart,
                ModBlocks.DFC_INJECTOR.get(), ModBlocks.DFC_STABILIZER.get(),
                ModBlocks.DFC_RECEIVER.get()).build(null));

    private static org.ffp.hbm1201machine.common.reactor.fusion.FusionReceiverBlockEntity
            receiverEntity(net.minecraft.core.BlockPos pos,
                           net.minecraft.world.level.block.state.BlockState state) {
        org.ffp.hbm1201machine.common.reactor.fusion.FusionReceiverBlock.Kind kind =
            org.ffp.hbm1201machine.common.reactor.fusion.FusionReceiverBlock.Kind.COLLECTOR;
        if (state.getBlock() instanceof org.ffp.hbm1201machine.common.reactor.fusion
            .FusionReceiverBlock block) {
            kind = block.kind();
        }
        return new org.ffp.hbm1201machine.common.reactor.fusion.FusionReceiverBlockEntity(
            pos, state, kind);
    }

    private static org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlockEntity
            dfcPart(net.minecraft.core.BlockPos pos,
                    net.minecraft.world.level.block.state.BlockState state) {
        org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock.Kind kind =
            org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock.Kind.INJECTOR;
        if (state.getBlock() instanceof org.ffp.hbm1201machine.common.reactor.dfc
            .DfcPartBlock block) {
            kind = block.kind();
        }
        return new org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlockEntity(
            pos, state, kind);
    }

    public static final RegistryObject<BlockEntityType<TurretArtyBlockEntity>> TURRET_ARTY =
        BLOCK_ENTITY_TYPES.register("turret_arty",
            () -> BlockEntityType.Builder.of(TurretArtyBlockEntity::new,
                ModBlocks.TURRET_ARTY.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretTauonBlockEntity>> TURRET_TAUON =
        BLOCK_ENTITY_TYPES.register("turret_tauon",
            () -> BlockEntityType.Builder.of(TurretTauonBlockEntity::new,
                ModBlocks.TURRET_TAUON.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretHimarsBlockEntity>> TURRET_HIMARS =
        BLOCK_ENTITY_TYPES.register("turret_himars",
            () -> BlockEntityType.Builder.of(TurretHimarsBlockEntity::new,
                ModBlocks.TURRET_HIMARS.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretChekhovBlockEntity>>
        TURRET_CHEKHOV =
        BLOCK_ENTITY_TYPES.register("turret_chekhov",
            () -> BlockEntityType.Builder.of(TurretChekhovBlockEntity::new,
                ModBlocks.TURRET_CHEKHOV.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretSentryBlockEntity>>
        TURRET_SENTRY =
        BLOCK_ENTITY_TYPES.register("turret_sentry",
            () -> BlockEntityType.Builder.of(TurretSentryBlockEntity::new,
                ModBlocks.TURRET_SENTRY.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretFritzBlockEntity>>
        TURRET_FRITZ =
        BLOCK_ENTITY_TYPES.register("turret_fritz",
            () -> BlockEntityType.Builder.of(TurretFritzBlockEntity::new,
                ModBlocks.TURRET_FRITZ.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretRichardBlockEntity>>
        TURRET_RICHARD =
        BLOCK_ENTITY_TYPES.register("turret_richard",
            () -> BlockEntityType.Builder.of(TurretRichardBlockEntity::new,
                ModBlocks.TURRET_RICHARD.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretJeremyBlockEntity>>
        TURRET_JEREMY =
        BLOCK_ENTITY_TYPES.register("turret_jeremy",
            () -> BlockEntityType.Builder.of(TurretJeremyBlockEntity::new,
                ModBlocks.TURRET_JEREMY.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretFriendlyBlockEntity>>
        TURRET_FRIENDLY =
        BLOCK_ENTITY_TYPES.register("turret_friendly",
            () -> BlockEntityType.Builder.of(TurretFriendlyBlockEntity::new,
                ModBlocks.TURRET_FRIENDLY.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretHowardBlockEntity>>
        TURRET_HOWARD =
        BLOCK_ENTITY_TYPES.register("turret_howard",
            () -> BlockEntityType.Builder.of(TurretHowardBlockEntity::new,
                ModBlocks.TURRET_HOWARD.get()).build(null));

    public static final RegistryObject<BlockEntityType<TurretMaxwellBlockEntity>>
        TURRET_MAXWELL =
        BLOCK_ENTITY_TYPES.register("turret_maxwell",
            () -> BlockEntityType.Builder.of(TurretMaxwellBlockEntity::new,
                ModBlocks.TURRET_MAXWELL.get()).build(null));

    public static final RegistryObject<BlockEntityType<
        org.ffp.hbm1201machine.common.blockentity.LanternBlockEntity>> LANTERN =
        BLOCK_ENTITY_TYPES.register("lantern",
            () -> BlockEntityType.Builder.of(
                org.ffp.hbm1201machine.common.blockentity.LanternBlockEntity::new,
                ModBlocks.LANTERN.get()).build(null));

    private ModBlockEntities() {}

    public static void register(IEventBus bus) {
        BLOCK_ENTITY_TYPES.register(bus);
    }
}
