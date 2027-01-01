# 老版 GUI 映射表（自动生成）

> 由 `hbm_work/gen/map_old_guis.mjs` 从旧版源码 + `hbm_jar_x` 资产生成；不要手改。

## 摘要

- GUI 类：**222**，其中带 Container：**171**
- 能映射到机器 id：**187**
- 纹理缺失：**22**（旧源码版本与资产版本不一致，见下）

## 已实现的三台

| 机器 id | 旧 GUI | 旧纹理 | 新 Screen |
|---|---|---|---|
| `machine_fluidtank` | GUIBarrel（`GUIMachineFluidTank` 在该版本是孤儿） | storage/gui_barrel.png | FluidTankScreen (gui_barrel.png) |
| `pump_electric` | 无（旧版没有该机器的 GUI） | — | PumpElectricScreen (gui_barrel.png; old has no GUI) |
| `heater_electric` | 无（旧版没有该机器的 GUI） | — | HeaterElectricScreen (machine/gui_heatex.png; old has no GUI) |

## 机器 GUI（有机器 id 映射）

| GUI | 纹理 | 尺寸 | 机器 id | 槽位定义（机器/玩家） | 玩家背包 y |
|---|---|---|---|---|---|
| `GUIAshpit` | textures/gui/machine/gui_ashpit.png | 176x168 | machine_ashpit | 1/2 | 86 |
| `GUIAutocrafter` | textures/gui/processing/gui_autocrafter.png | 176x240 | machine_autocrafter | 4/0 |  |
| `GUIBarrel` | textures/gui/storage/gui_barrel.png | 176x166 | barrel_antimatter,barrel_corroded,barrel_plastic,barrel_steel,barrel_tcalloy,machine_bat9000,machine_bigasstank,machine_fluidtank,machine_orbus | 6/2 | 84 |
| `GUIBatteryREDD` | textures/gui/storage/gui_battery_redd.png | 176x181 | machine_battery_redd | 2/2 | 99 |
| `GUIBatterySocket` | textures/gui/storage/gui_battery_socket.png | 176x181 | machine_battery_socket | 1/2 | 99 |
| `GUIBlastFurnace` | textures/gui/processing/gui_blast_furnace.png | 176x222 | machine_blast_furnace | 3/0 |  |
| `GUIBombMulti` | textures/gui/weapon/bombGeneric.png | 176x166 | bomb_multi | 6/2 | 84 |
| `GUICombustionEngine` | textures/gui/generators/gui_combustion.png | 176x203 | machine_combustion_engine | 4/2 | 121 |
| `GUICompressor` | textures/gui/processing/gui_compressor.png | 176x204 | machine_compressor,machine_compressor_compact | 4/2 | 122 |
| `GUICore` | textures/gui/dfc/gui_core.png | 176x166 | dfc_core | 3/2 | 84 |
| `GUICoreEmitter` | textures/gui/dfc/gui_emitter.png | 176x166 | dfc_emitter,dfc_injector,dfc_receiver,dfc_stabilizer | 0/2 | 84 |
| `GUICoreInjector` | textures/gui/dfc/gui_injector.png | 176x166 | dfc_emitter,dfc_injector,dfc_receiver,dfc_stabilizer | 2/2 | 84 |
| `GUICoreReceiver` | textures/gui/dfc/gui_receiver.png | 176x166 | dfc_emitter,dfc_injector,dfc_receiver,dfc_stabilizer | 0/2 | 84 |
| `GUICoreStabilizer` | textures/gui/dfc/gui_stabilizer.png | 176x166 | dfc_emitter,dfc_injector,dfc_receiver,dfc_stabilizer | 1/2 | 84 |
| `GUICounterTorch` | textures/gui/machine/gui_rtty_counter.png | 218x238 | radio_torch_counter | 1/0 |  |
| `GUICraneBoxer` | textures/gui/storage/gui_crane_boxer.png | 176x185 | crane_boxer | 1/2 | 103 |
| `GUICraneExtractor` | textures/gui/storage/gui_crane_ejector.png | 212x185 | crane_extractor | 3/0 |  |
| `GUICraneGrabber` | textures/gui/storage/gui_crane_grabber.png | 176x185 | crane_grabber | 3/0 |  |
| `GUICraneInserter` | textures/gui/storage/gui_crane_inserter.png | 176x185 | crane_inserter | 1/2 | 103 |
| `GUICraneRouter` | textures/gui/storage/gui_crane_router.png | 256x201 | crane_router | 1/0 |  |
| `GUICraneUnboxer` | textures/gui/storage/gui_crane_unboxer.png | 176x185 | crane_unboxer | 3/2 | 103 |
| `GUICrateTungsten` | textures/gui/storage/gui_crate_tungsten.png | 176x168 | crate_desh,crate_iron,crate_steel,crate_tungsten,safe | 1/0 |  |
| `GUICrucible` | textures/gui/processing/gui_crucible.png | 176x214 | machine_crucible | 1/2 | 132 |
| `GUICrystallizer` | textures/gui/processing/gui_crystallizer_alt.png | 176x204 | machine_crystallizer | 6/2 | 122 |
| `GUIDiFurnace` | textures/gui/GUIDiFurnace.png | 176x166 | machine_difurnace_off,machine_difurnace_on | 3/2 | 84 |
| `GUIDiode` | — |  | network_separator | 0/0 |  |
| `GUIDroneCrate` | textures/gui/storage/gui_crate_drone.png | 176x185 | drone_crate | 2/2 | 103 |
| `GUIDroneDock` | textures/gui/storage/gui_drone_dock.png | 176x185 | drone_crate_provider,drone_crate_requester,drone_dock | 1/0 |  |
| `GUIDroneProvider` | textures/gui/storage/gui_drone_provider.png | 176x186 | drone_crate_provider,drone_crate_requester,drone_dock | 1/0 |  |
| `GUIDroneRequester` | textures/gui/storage/gui_drone_requester.png | 176x186 | drone_crate_provider,drone_crate_requester,drone_dock | 2/0 |  |
| `GUIElectrolyser` | textures/gui/processing/gui_electrolyser.png | 210x247 | machine_electrolyser | 9/2 | 165 |
| `GUIElectrolyserFluid` | textures/gui/processing/gui_electrolyser_fluid.png | 210x204 | machine_electrolyser | 14/2 | 122 |
| `GUIElectrolyserMetal` | textures/gui/processing/gui_electrolyser_metal.png | 210x204 | machine_electrolyser | 4/2 | 122 |
| `GUIFEL` | textures/gui/machine/gui_fel.png | 203x169 | machine_fel | 2/2 | 83 |
| `GUIFirebox` | — | 176x168 | heater_firebox,heater_oven | 2/2 | 86 |
| `GUIForceField` | textures/gui/gui_field.png | 176x168 | machine_forcefield | 3/2 | 84 |
| `GUIFunnel` | textures/gui/processing/gui_funnel.png | 176x168 | machine_funnel | 1/2 | 86 |
| `GUIFurnaceBrick` | textures/gui/processing/gui_furnace_brick.png |  | machine_furnace_brick_off,machine_furnace_brick_on | 2/2 | 84 |
| `GUIFurnaceCombo` | textures/gui/processing/gui_furnace_combination.png | 176x186 | furnace_combination | 2/2 | 104 |
| `GUIFurnaceIron` | textures/gui/processing/gui_furnace_iron.png | 176x166 | furnace_iron | 4/2 | 84 |
| `GUIFurnaceSteel` | textures/gui/processing/gui_furnace_steel.png | 176x166 | furnace_steel | 3/2 | 84 |
| `GUIFusionBreeder` | textures/gui/reactors/gui_fusion_breeder.png | 176x200 | fusion_breeder | 2/2 | 118 |
| `GUIFusionKlystron` | textures/gui/reactors/gui_fusion_klystron.png | 194x200 | fusion_klystron | 1/2 | 118 |
| `GUIFusionTorus` | textures/gui/reactors/gui_fusion_torus.png | 230x244 | fusion_torus | 3/2 | 162 |
| `GUIHeaterHeatex` | textures/gui/machine/gui_heatex.png | 176x204 | heater_heatex | 1/2 | 122 |
| `GUIICF` | textures/gui/reactors/gui_icf.png | 248x222 | icf | 3/2 | 140 |
| `GUIICFPress` | textures/gui/processing/gui_icf_press.png | 176x179 | machine_icf_press | 8/2 | 97 |
| `GUILaunchpadLambda` | textures/gui/machine/gui_launchpad_lambda.png | 176x226 | launchpad_lambda | 7/0 |  |
| `GUILaunchPadLarge` | textures/gui/weapon/gui_launch_pad_large.png | 176x236 | launch_pad,launch_pad_large | 7/2 | 154 |
| `GUILaunchPadRusted` | textures/gui/weapon/gui_launch_pad_rusted.png | 176x236 | launch_pad_rusted | 3/2 | 154 |
| `GUILaunchpadSoyuz` | textures/gui/machine/gui_launchpad_soyuz.png | 194x244 | launchpad_soyuz | 10/2 | 162 |
| `GUILiquefactor` | textures/gui/processing/gui_liquefactor.png | 176x204 | machine_liquefactor | 4/2 | 122 |
| `GUIMachineAmmoPress` | textures/gui/processing/gui_ammo_press.png | 176x200 | machine_ammo_press | 1/2 | 118 |
| `GUIMachineAnnihilator` | textures/gui/processing/gui_annihilator.png | 176x208 | machine_annihilator | 4/0 |  |
| `GUIMachineArcFurnaceLarge` | textures/gui/processing/gui_arc_furnace.png | 176x256 | machine_arc_furnace | 5/2 | 174 |
| `GUIMachineArcWelder` | textures/gui/processing/gui_arc_welder.png | 176x204 | machine_arc_welder | 7/2 | 122 |
| `GUIMachineAssemblyFactory` | textures/gui/processing/gui_assembly_factory.png | 256x240 | machine_assembly_factory | 1/0 |  |
| `GUIMachineAssemblyMachine` | textures/gui/processing/gui_assembler.png | 176x256 | machine_assembly_machine | 2/0 |  |
| `GUIMachineBattery` | textures/gui/storage/gui_battery.png | 176x166 | machine_battery,machine_battery_potato,machine_dineutronium_battery,machine_lithium_battery,machine_schrabidium_battery | 2/2 | 84 |
| `GUIMachineCatalyticReformer` | textures/gui/processing/gui_catalytic_reformer.png | 176x238 | machine_catalytic_reformer | 11/2 | 156 |
| `GUIMachineCentrifuge` | textures/gui/processing/gui_centrifuge.png | 182x189 | machine_centrifuge | 4/2 | 107 |
| `GUIMachineChemicalFactory` | textures/gui/processing/gui_chemical_factory.png | 248x216 | machine_chemical_factory | 1/0 |  |
| `GUIMachineChemicalPlant` | textures/gui/processing/gui_chemplant.png | 176x256 | machine_chemical_plant | 2/0 |  |
| `GUIMachineCoker` | textures/gui/processing/gui_coker.png | 176x204 | machine_coker | 1/2 | 122 |
| `GUIMachineCompactLauncher` | textures/gui/weapon/gui_launch_table_small.png | 176x222 | compact_launcher | 8/2 | 84 |
| `GUIMachineCustom` | textures/gui/processing/gui_custom.png | 176x256 | custom_machine | 14/2 | 174 |
| `GUIMachineCyclotron` | textures/gui/machine/gui_cyclotron.png | 190x215 | machine_cyclotron | 9/2 | 133 |
| `GUIMachineDiesel` | textures/gui/generators/gui_diesel.png | 176x203 | machine_diesel | 4/2 | 121 |
| `GUIMachineDiFurnaceRTG` | textures/gui/processing/gui_rtg_difurnace.png | 176x166 | machine_difurnace_rtg_off,machine_difurnace_rtg_on | 8/2 | 84 |
| `GUIMachineElectricFurnace` | textures/gui/processing/gui_electric_furnace.png | 176x186 | machine_electric_furnace_off,machine_electric_furnace_on | 3/2 | 104 |
| `GUIMachineEPress` | textures/gui/processing/gui_electric_press.png | 176x186 | machine_epress | 4/2 | 104 |
| `GUIMachineExcavator` | textures/gui/machine/gui_mining_drill.png | 242x204 | machine_excavator | 4/2 | 122 |
| `GUIMachineExposureChamber` | textures/gui/processing/gui_exposure_chamber.png | 176x186 | machine_exposure_chamber | 6/2 | 104 |
| `GUIMachineFluidTank` | textures/gui/storage/gui_tank.png | 176x166 | machine_fluidtank | 6/2 | 84 |
| `GUIMachineGasCent` | textures/gui/processing/gui_centrifuge_gas.png | 206x204 | machine_gascent | 3/2 | 122 |
| `GUIMachineGasFlare` | textures/gui/generators/gui_flare_stack.png | 176x203 | machine_flare | 6/2 | 84 |
| `GUIMachineHydrotreater` | textures/gui/processing/gui_hydrotreater.png | 176x238 | machine_hydrotreater | 11/2 | 156 |
| `GUIMachineKeyForge` | textures/gui/machine/gui_keyforge.png | 176x186 | machine_keyforge | 3/2 | 104 |
| `GUIMachineLargeTurbine` | textures/gui/generators/gui_turbine_large.png | 176x168 | machine_large_turbine | 7/2 | 84 |
| `GUIMachineLaunchTable` | textures/gui/weapon/gui_launch_table.png | 176x222 | launch_table | 8/2 | 84 |
| `GUIMachineMissileAssembly` | textures/gui/gui_missile_assembly.png | 176x222 | machine_missile_assembly | 6/2 | 84 |
| `GUIMachineOilWell` | textures/gui/machine/gui_well.png | 184x190 | machine_fracking_tower,machine_pumpjack,machine_well | 7/2 | 108 |
| `GUIMachinePlasmaForge` | textures/gui/reactors/gui_fusion_plasmaforge.png | 176x244 | fusion_plasma_forge | 3/0 |  |
| `GUIMachinePrecAss` | textures/gui/processing/gui_precass.png | 176x256 | machine_precass | 2/0 |  |
| `GUIMachinePress` | textures/gui/processing/gui_press.png | 176x214 | machine_press | 4/2 | 132 |
| `GUIMachinePUREX` | textures/gui/processing/gui_purex.png | 176x256 | machine_purex | 2/0 |  |
| `GUIMachineRadarNT` | textures/gui/machine/gui_radar_nt.png | 216x234 | machine_radar,machine_radar_large | 0/0 |  |
| `GUIMachineRadarNTSlots` | textures/gui/machine/gui_radar_link.png | 176x184 | machine_radar,machine_radar_large | 3/2 | 103 |
| `GUIMachineRadGen` | textures/gui/reactors/gui_radgen.png | 176x184 | machine_radgen | 1/2 | 102 |
| `GUIMachineReactorBreeding` | textures/gui/processing/gui_breeder.png | 176x166 | machine_reactor,machine_reactor_breeding | 1/2 | 84 |
| `GUIMachineRefinery` | textures/gui/processing/gui_refinery.png | 182x240 | machine_refinery | 13/2 | 158 |
| `GUIMachineRockMill` | textures/gui/processing/gui_rockmill.png | 176x220 | machine_rockmill | 2/0 |  |
| `GUIMachineRotaryFurnace` | textures/gui/processing/gui_rotary_furnace.png | 176x186 | machine_rotary_furnace | 5/2 | 104 |
| `GUIMachineRTG` | textures/gui/gui_rtg.png | 176x188 | machine_rtg | 15/2 | 106 |
| `GUIMachineSatLinker` | textures/gui/machine/gui_sat_linker.png | 176x186 | machine_satlinker | 3/2 | 104 |
| `GUIMachineShredder` | textures/gui/processing/gui_shredder.png | 176x233 | machine_shredder | 12/2 | 84 |
| `GUIMachineSiren` | textures/gui/gui_siren.png | 176x166 | machine_siren | 1/2 | 84 |
| `GUIMachineSolderingStation` | textures/gui/processing/gui_soldering_station.png | 176x204 | machine_soldering_station | 5/2 | 122 |
| `GUIMachineStrandCaster` | textures/gui/processing/gui_strand_caster.png | 176x214 | machine_strand_caster | 0/2 | 132 |
| `GUIMachineSuperComputer` | textures/gui/processing/gui_supercomputer.png | 176x211 | machine_supercomputer | 2/0 |  |
| `GUIMachineTurbineGas` | textures/gui/generators/gui_turbinegas.png | 176x223 | machine_turbinegas | 2/2 | 141 |
| `GUIMachineTurbofan` | textures/gui/generators/gui_turbofan.png | 176x203 | machine_turbofan | 5/2 | 121 |
| `GUIMachineVacuumDistill` | textures/gui/processing/gui_vacuum_distill.png | 176x238 | machine_vacuum_distill | 12/2 | 156 |
| `GUIMachineWoodBurner` | textures/gui/generators/gui_wood_burner_alt.png | 176x186 | machine_wood_burner | 6/2 | 104 |
| `GUIMassStorage` | textures/gui/storage/gui_mass_storage.png | 176x221 | mass_storage | 3/0 |  |
| `GUIMicrowave` | textures/gui/processing/gui_microwave.png | 176x168 | machine_microwave | 2/2 | 84 |
| `GUIMiningLaser` | textures/gui/machine/gui_laser_miner.png | 176x222 | machine_mining_laser | 3/2 | 84 |
| `GUIMixer` | textures/gui/processing/gui_mixer.png | 176x204 | machine_mixer | 5/2 | 122 |
| `GUINukeBoy` | textures/gui/weapon/lilBoySchematic.png | 176x222 | nuke_boy | 5/2 | 84 |
| `GUINukeCustom` | textures/gui/weapon/gunBombSchematic.png | 176x222 | nuke_custom | 27/2 | 84 |
| `GUINukeFleija` | textures/gui/weapon/fleijaSchematic.png | 176x222 | nuke_fleija | 11/2 | 84 |
| `GUINukeFstbmb` | textures/gui/weapon/fstbmbSchematic.png | 176x222 | nuke_fstbmb | 2/2 | 84 |
| `GUINukeGadget` | textures/gui/weapon/gadgetSchematic.png | 176x166 | nuke_gadget | 6/2 | 84 |
| `GUINukeMan` | textures/gui/weapon/fatManSchematic.png | 176x166 | nuke_man | 6/2 | 84 |
| `GUINukeMike` | textures/gui/weapon/ivyMikeSchematic.png | 176x217 | nuke_mike | 8/2 | 135 |
| `GUINukeN2` | textures/gui/weapon/n2Schematic.png | 176x222 | nuke_n2 | 12/2 | 84 |
| `GUINukePrototype` | textures/gui/weapon/gui_prototype.png | 176x166 | nuke_prototype | 14/2 | 84 |
| `GUINukeSolinium` | textures/gui/weapon/soliniumSchematic.png | 176x222 | nuke_solinium | 9/2 | 84 |
| `GUINukeTsar` | textures/gui/weapon/tsarBombaSchematic.png | 256x233 | nuke_tsar | 6/2 | 151 |
| `GUIOilburner` | textures/gui/machine/gui_oilburner.png | 176x203 | heater_oilburner | 3/2 | 84 |
| `GUIOreSlopper` | textures/gui/processing/gui_ore_slopper.png | 176x204 | machine_ore_slopper | 5/2 | 122 |
| `GUIPADetector` | textures/gui/particleaccelerator/gui_detector.png | 176x204 | pa_detector | 3/2 | 122 |
| `GUIPADipole` | textures/gui/particleaccelerator/gui_dipole.png | 176x204 | pa_dipole | 2/2 | 122 |
| `GUIPAQuadrupole` | textures/gui/particleaccelerator/gui_quadrupole.png | 176x204 | pa_quadrupole | 2/2 | 122 |
| `GUIPARFC` | textures/gui/particleaccelerator/gui_rfc.png | 176x204 | pa_rfc | 1/2 | 122 |
| `GUIPASource` | textures/gui/particleaccelerator/gui_source.png | 176x204 | pa_source | 5/2 | 122 |
| `GUIPneumoStorageAccess` | textures/gui/storage/gui_pneumatic_access.png | 176x251 | pneumatic_storage_access | 1/2 | 169 |
| `GUIPneumoStorageClutter` | textures/gui/storage/gui_pneumatic_clutter.png | 200x235 | pneumatic_storage_clutter | 0/0 |  |
| `GUIPneumoStorageExporter` | textures/gui/storage/gui_pneumatic_exporter.png | 176x185 | pneumatic_storage_exporter | 1/0 |  |
| `GUIPneumoStorageImporter` | textures/gui/storage/gui_pneumatic_importer.png | 176x185 | pneumatic_storage_importer | 0/0 |  |
| `GUIPneumoStorageMono` | textures/gui/storage/gui_pneumatic_mono.png | 200x181 | pneumatic_storage_mono | 1/0 |  |
| `GUIPneumoTube` | textures/gui/storage/gui_pneumatic_pipe.png | 176x185 | pneumatic_tube | 1/0 |  |
| `GUIPump` | — |  | flow_control_pump | 0/0 |  |
| `GUIPWR` | textures/gui/reactors/gui_pwr.png | 176x188 | pwr_controller | 2/2 | 106 |
| `GUIPyroOven` | textures/gui/processing/gui_pyrooven.png | 176x204 | machine_pyrooven | 5/2 | 122 |
| `GUIRadiolysis` | textures/gui/gui_radiolysis.png | 230x166 | machine_radiolysis | 6/2 | 84 |
| `GUIRadioRec` | textures/gui/machine/gui_radio.png | 256x204 | radiorec | 0/0 |  |
| `GUIRBMKAutoloader` | textures/gui/machine/gui_autoloader.png | 176x182 | rbmk_autoloader | 0/0 |  |
| `GUIRBMKBoiler` | textures/gui/reactors/gui_rbmk_boiler.png | 176x186 | rbmk_boiler | 0/2 | 84 |
| `GUIRBMKConsole` | textures/gui/reactors/gui_rbmk_console.png | 244x172 | rbmk_console | 0/0 |  |
| `GUIRBMKControl` | textures/gui/reactors/gui_rbmk_control.png | 176x186 | rbmk_control,rbmk_control_mod,rbmk_control_reasim | 0/2 | 84 |
| `GUIRBMKControlAuto` | textures/gui/reactors/gui_rbmk_control_auto.png | 176x186 | rbmk_control_auto,rbmk_control_reasim_auto | 0/2 | 84 |
| `GUIRBMKHeater` | textures/gui/reactors/gui_rbmk_heater.png | 176x186 | rbmk_heater | 1/2 | 84 |
| `GUIRBMKOutgasser` | textures/gui/reactors/gui_rbmk_outgasser.png | 176x186 | rbmk_outgasser | 1/2 | 84 |
| `GUIRBMKRod` | textures/gui/reactors/gui_rbmk_element.png | 176x186 | rbmk_rod,rbmk_rod_mod,rbmk_rod_reasim,rbmk_rod_reasim_mod | 1/2 | 84 |
| `GUIRBMKStorage` | textures/gui/reactors/gui_rbmk_storage.png | 176x186 | rbmk_storage | 1/2 | 84 |
| `GUIReactorControl` | textures/gui/gui_reactor_control.png | 176x166 | machine_controller | 1/2 | 84 |
| `GUIReactorResearch` | textures/gui/reactors/gui_research_reactor.png | 176x222 | machine_reactor_small,reactor_research | 12/2 | 84 |
| `GUIReactorZirnox` | textures/gui/reactors/gui_zirnox.png | 203x256 | machine_zirnox,reactor_zirnox | 28/2 | 84 |
| `GUIRtgFurnace` | textures/gui/RTGfurnace.png | 176x166 | machine_rtg_furnace_off,machine_rtg_furnace_on | 4/2 | 84 |
| `GUISatDock` | textures/gui/storage/gui_sat_dock.png | 176x186 | sat_dock | 16/2 | 104 |
| `GUIScreenBobble` | — |  | bobblehead | 0/0 |  |
| `GUIScreenRadioAUTOCAL` | textures/gui/machine/gui_rtty_autocal.png | 170x138 | radio_autocal | 0/0 |  |
| `GUIScreenRadioTelex` | textures/gui/machine/gui_telex.png | 256x244 | radio_telex | 0/0 |  |
| `GUIScreenRadioTorch` | textures/gui/machine/gui_rtty_sender.png | 256x204 | radio_torch_receiver,radio_torch_sender | 0/0 |  |
| `GUIScreenRadioTorchController` | textures/gui/machine/gui_rtty_controller.png | 256x204 | radio_torch_controller | 0/0 |  |
| `GUIScreenRadioTorchLogic` | textures/gui/machine/gui_rtty_logic_receiver.png | 256x204 | radio_torch_logic | 0/0 |  |
| `GUIScreenRadioTorchReader` | textures/gui/machine/gui_rtty_reader.png | 256x204 | radio_torch_reader | 0/0 |  |
| `GUIScreenRBMKDisplay` | textures/gui/machine/gui_rbmk_numitron.png | 256x150 | rbmk_numitron | 0/0 |  |
| `GUIScreenRBMKGauge` | textures/gui/machine/gui_rbmk_gauge.png | 256x204 | rbmk_gauge | 0/0 |  |
| `GUIScreenRBMKGraph` | textures/gui/machine/gui_rbmk_graph.png | 256x150 | rbmk_graph | 0/0 |  |
| `GUIScreenRBMKIndicator` | textures/gui/machine/gui_rbmk_indicator.png | 256x258 | rbmk_indicator | 0/0 |  |
| `GUIScreenRBMKKeyPad` | textures/gui/machine/gui_rbmk_keypad.png | 256x204 | rbmk_key_pad | 0/0 |  |
| `GUIScreenRBMKLever` | textures/gui/machine/gui_rbmk_lever.png | 256x150 | rbmk_lever | 0/0 |  |
| `GUIScreenRBMKTerminal` | — |  | rbmk_terminal | 0/0 |  |
| `GUIScreenSlicePrinter` | — |  | pwr_block | 0/0 |  |
| `GUIScreenSnowglobe` | — |  | snowglobe | 0/0 |  |
| `GUISILEX` | textures/gui/processing/gui_silex.png | 176x222 | machine_silex | 4/2 | 84 |
| `GUISolidifier` | textures/gui/processing/gui_solidifier.png | 176x204 | machine_solidifier | 5/2 | 122 |
| `GUISoyuzCapsule` | textures/gui/storage/gui_soyuz_capsule.png | 176x186 | soyuz_capsule | 2/2 | 104 |
| `GUISoyuzLauncher` | textures/gui/machine/gui_soyuz.png | 194x244 | soyuz_launcher | 10/2 | 162 |
| `GUIStorageDrum` | textures/gui/processing/gui_drum.png | 176x234 | machine_storage_drum | 1/2 | 152 |
| `GUITapeDrive` | textures/gui/machine/gui_tape_drive.png | 176x186 | machine_tape_drive | 0/0 |  |
| `GUITurretArty` | textures/gui/weapon/gui_turret_arty.png |  | turret_arty | 0/0 |  |
| `GUITurretBase` | textures/gui/weapon/gui_turret_base.png | 176x222 | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 3/2 | 84 |
| `GUITurretChekhov` | — |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUITurretFriendly` | textures/gui/weapon/gui_turret_friendly.png |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUITurretFritz` | textures/gui/weapon/gui_turret_fritz.png |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUITurretHIMARS` | textures/gui/weapon/gui_turret_himars.png |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUITurretHoward` | textures/gui/weapon/gui_turret_howard.png |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUITurretJeremy` | textures/gui/weapon/gui_turret_cannon.png |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUITurretMaxwell` | textures/gui/weapon/gui_turret_maxwell.png |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUITurretRichard` | textures/gui/weapon/gui_turret_richard.png |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUITurretSentry` | textures/gui/weapon/gui_turret_sentry.png |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUITurretTauon` | textures/gui/weapon/gui_turret_tau.png |  | turret_arty,turret_chekhov,turret_friendly,turret_fritz,turret_himars,turret_howard,turret_howard_damaged,turret_jeremy,turret_maxwell,turret_richard,turret_sentry,turret_sentry_damaged,turret_tauon | 0/0 |  |
| `GUIWasteDrum` | textures/gui/gui_waste_drum.png | 176x189 | machine_waste_drum | 12/2 | 84 |
| `GUIWatz` | textures/gui/reactors/gui_watz.png | 176x229 | watz | 1/2 | 147 |

> 槽位定义统计的是 `new Slot(...)` 语句条数；旧容器常用 for 循环一次定义整排，故数字不是实际槽位数。

## 纹理缺失（旧源码引用但资产包没有）

| GUI | 纹理 |
|---|---|
| `GUIBlastFurnace` | textures/gui/processing/gui_blast_furnace.png |
| `GUIElectrolyser` | textures/gui/processing/gui_electrolyser.png |
| `GUILaunchpadLambda` | textures/gui/machine/gui_launchpad_lambda.png |
| `GUILaunchpadSoyuz` | textures/gui/machine/gui_launchpad_soyuz.png |
| `GUIMachineDiesel` | textures/gui/generators/gui_diesel.png |
| `GUIMachineElectricFurnace` | textures/gui/processing/gui_electric_furnace.png |
| `GUIMachineEPress` | textures/gui/processing/gui_electric_press.png |
| `GUIMachineKeyForge` | textures/gui/machine/gui_keyforge.png |
| `GUIMachinePress` | textures/gui/processing/gui_press.png |
| `GUIMachineRockMill` | textures/gui/processing/gui_rockmill.png |
| `GUIMachineSatLinker` | textures/gui/machine/gui_sat_linker.png |
| `GUIMachineShredder` | textures/gui/processing/gui_shredder.png |
| `GUIMachineSuperComputer` | textures/gui/processing/gui_supercomputer.png |
| `GUIPneumoStorageExporter` | textures/gui/storage/gui_pneumatic_exporter.png |
| `GUIPneumoStorageImporter` | textures/gui/storage/gui_pneumatic_importer.png |
| `GUIPneumoStorageMono` | textures/gui/storage/gui_pneumatic_mono.png |
| `GUIRTTYDesignator` | textures/gui/machine/gui_rtty_designator.png |
| `GUISatDock` | textures/gui/storage/gui_sat_dock.png |
| `GUIScreenRadioAUTOCAL` | textures/gui/machine/gui_rtty_autocal.png |
| `GUISoyuzCapsule` | textures/gui/storage/gui_soyuz_capsule.png |
| `GUISoyuzLauncher` | textures/gui/machine/gui_soyuz.png |
| `GUITapeDrive` | textures/gui/machine/gui_tape_drive.png |
