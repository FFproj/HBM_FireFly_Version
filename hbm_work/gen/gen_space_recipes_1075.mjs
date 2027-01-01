// 1075 卫星 + 太空组件配方生成器（1.0.27 jar / CE JSON / 1.7 旧源口径）
// 用法：node hbm_work/gen/gen_space_recipes_1075.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const ASSETS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets';
const DATA = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data';

const item = id => ({ item: id });
const tag = name => ({ tag: name });
const inp = (ingredient, count = 1) => ({ ingredient, count });

const recipes = {};

// ---------- 依赖链（卫星/飞船配方所需，CE / 1.0.27 原配方） ----------
recipes['crafting_materials/ducttape.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['F', 'P', 'S'],
  key: { F: item('minecraft:string'), P: item('minecraft:paper'), S: item('minecraft:slime_ball') },
  result: { item: 'hbm1201resource:ducttape', count: 4 },
};
recipes['crafting_materials/canister_empty.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['S ', 'AA', 'AA'],
  key: { S: tag('forge:plates/steel'), A: tag('forge:plates/aluminium') },
  result: { item: 'hbm1201resource:canister_empty', count: 2 },
};
recipes['crafting_materials/fluid_barrel_empty.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['121', '1G1', '121'],
  key: { '1': tag('forge:plates/steel'), '2': tag('forge:plates/aluminium'), G: item('minecraft:glass_pane') },
  result: { item: 'hbm1201resource:fluid_barrel_empty', count: 2 },
};
recipes['crafting_materials/circuit_pcb.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['I', 'P'],
  key: { I: item('hbm1201resource:plate_polymer'), P: tag('forge:plates/copper') },
  result: { item: 'hbm1201resource:circuit_pcb', count: 1 },
};
recipes['crafting_materials/photo_panel.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: [' G ', 'IPI', ' C '],
  key: {
    G: item('minecraft:glass_pane'),
    I: item('hbm1201resource:plate_polymer'),
    P: item('hbm1201resource:billet_silicon'),
    C: item('hbm1201resource:circuit_pcb'),
  },
  result: { item: 'hbm1201resource:photo_panel', count: 1 },
};
recipes['crafting_materials/coil_gold.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['WWW', 'WIW', 'WWW'],
  key: { W: tag('forge:wires/gold'), I: item('minecraft:iron_ingot') },
  result: { item: 'hbm1201resource:coil_gold', count: 1 },
};
recipes['crafting_materials/crystal_xen.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['EEE', 'EIE', 'EEE'],
  key: { E: item('hbm1201resource:powder_power'), I: tag('forge:ingots/euphemium') },
  result: { item: 'hbm1201resource:crystal_xen', count: 1 },
};
recipes['crafting_materials/red_cable_classic.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: [' W ', 'RRR', ' W '],
  key: { W: item('hbm1201resource:plate_polymer'), R: item('hbm1201resource:wiring_red_copper') },
  result: { item: 'hbm1201machine:red_cable_classic', count: 16 },
};
recipes['chemical_plant/chemplant_battery_lithium.json'] = {
  type: 'hbm1201machine:chemical_plant',
  duration: 100,
  power: 1000,
  item_inputs: [
    inp(tag('forge:dusts/lithium'), 12),
    inp(tag('forge:dusts/cobalt'), 8),
    inp(item('hbm1201resource:ingot_pc'), 4),
  ],
  fluid_inputs: [{ fluid: 'hbm1201resource:oxygen', amount: 2000 }],
  item_outputs: [{ item: 'hbm1201resource:battery_lithium', count: 1 }],
  fluid_outputs: [],
};
recipes['assembly_machines/ass_thruster_nuclear.json'] = {
  type: 'hbm1201machine:assembly_machine',
  inputs: [
    inp(tag('forge:ingots/dura_steel'), 32),
    inp(tag('forge:ingots/boron'), 8),
    inp(tag('forge:plates/lead'), 16),
    inp(item('hbm1201resource:pipe_steel'), 4),
  ],
  result: { item: 'hbm1201resource:thruster_nuclear', count: 1 },
  duration: 600,
  power: 100,
};
// CE space_assembler crystalcircuit（端口无 space_assembler，用装配机等效）
recipes['assembly_crystal_circuit.json'] = {
  type: 'hbm1201machine:assembly_machine',
  inputs: [inp(item('hbm1201resource:orbital_assembly_crystal_circuit'), 1)],
  result: { item: 'hbm1201resource:circuit_crystal', count: 1 },
  duration: 3600,
  power: 1000,
};
// CE plasma_forge hde（端口无 plasma_forge，用装配机 + stellar_flux 流体等效）
recipes['ass_part_hde.json'] = {
  type: 'hbm1201machine:assembly_machine',
  inputs: [
    inp(tag('forge:plates/cast_bbronze'), 2),
    inp(item('hbm1201resource:plate_welded_cmb'), 1),
    inp(item('hbm1201resource:ingot_cft'), 1),
  ],
  fluid_input: { fluid: 'hbm1201resource:stellar_flux', amount: 4000 },
  result: { item: 'hbm1201resource:part_generic_heavy_duty_element', count: 1 },
  duration: 600,
  power: 25000000,
};

// ---------- 卫星 ----------
const assembly = (inputs, result, duration, power, fluid_input) => {
  const r = { type: 'hbm1201machine:assembly_machine', inputs, result: { item: result, count: 1 }, duration, power };
  if (fluid_input) r.fluid_input = fluid_input;
  return r;
};
const arc = (inputs, result, duration, consumption) => ({
  type: 'hbm1201machine:arc_welder',
  inputs,
  result: { item: result, count: 1 },
  duration,
  consumption,
});

// 1.0.27 ass.satellitebase
recipes['assembly_machines/ass_satellite_base.json'] = assembly([
  inp(tag('forge:ingots/rubber'), 12),
  inp(item('hbm1201resource:shell_titanium'), 3),
  inp(item('hbm1201machine:thruster_large'), 1),
  inp(item('hbm1201resource:part_generic_low_density_element'), 8),
  inp(item('hbm1201resource:plate_desh'), 4),
  inp(item('hbm1201resource:photo_panel'), 24),
  inp(item('hbm1201resource:circuit_basic'), 12),
  inp(item('hbm1201resource:battery_lithium'), 1),
], 'hbm1201machine:sat_base', 600, 100, { fluid: 'hbm1201resource:kerosene', amount: 1000 });

// 1.0.27 5 heads
recipes['assembly_machines/ass_satellite_head_mapper.json'] = assembly([
  inp(item('hbm1201resource:shell_steel'), 3),
  inp(item('hbm1201resource:plate_desh'), 4),
  inp(item('hbm1201resource:circuit_advanced'), 4),
  inp(item('hbm1201machine:glass_quartz'), 8),
], 'hbm1201machine:sat_head_mapper', 600, 100);

recipes['assembly_machines/ass_satellite_head_scanner.json'] = assembly([
  inp(item('hbm1201resource:shell_steel'), 3),
  inp(item('hbm1201resource:plate_cast_titanium'), 8),
  inp(item('hbm1201resource:plate_desh'), 4),
  inp(item('hbm1201resource:magnetron'), 8),
  inp(item('hbm1201resource:circuit_advanced'), 8),
], 'hbm1201machine:sat_head_scanner', 600, 100);

recipes['assembly_machines/ass_satellite_head_radar.json'] = assembly([
  inp(item('hbm1201resource:shell_steel'), 3),
  inp(item('hbm1201resource:plate_cast_titanium'), 12),
  inp(item('hbm1201resource:magnetron'), 12),
  inp(item('hbm1201resource:coil_gold'), 16),
  inp(item('hbm1201resource:circuit_advanced'), 4),
], 'hbm1201machine:sat_head_radar', 600, 100);

recipes['assembly_machines/ass_satellite_head_laser.json'] = assembly([
  inp(item('hbm1201resource:shell_steel'), 6),
  inp(tag('forge:plates/cast_copper'), 24),
  inp(item('hbm1201resource:ingot_polymer'), 16),
  inp(item('hbm1201resource:circuit_controller_advanced'), 4),
  inp(item('hbm1201resource:circuit_capacitor_board'), 16),
  inp(item('hbm1201resource:crystal_diamond'), 8),
  inp(item('hbm1201machine:glass_quartz'), 8),
], 'hbm1201machine:sat_head_laser', 600, 100);

recipes['assembly_machines/ass_satellite_head_resonator.json'] = assembly([
  inp(item('hbm1201resource:shell_steel'), 6),
  inp(tag('forge:ingots/starmetal'), 12),
  inp(item('hbm1201resource:ingot_pc'), 48),
  inp(item('hbm1201resource:crystal_xen'), 1),
  inp(item('hbm1201resource:circuit_advanced'), 16),
], 'hbm1201machine:sat_head_resonator', 600, 100);

// 1.0.27 ArcWelderRecipes: sat_base + sat_head_* -> sat_*
recipes['arc_welder_sat_mapper.json'] = arc([
  inp(item('hbm1201machine:sat_base'), 1), inp(item('hbm1201machine:sat_head_mapper'), 1),
], 'hbm1201machine:sat_mapper', 600, 10000);
recipes['arc_welder_sat_scanner.json'] = arc([
  inp(item('hbm1201machine:sat_base'), 1), inp(item('hbm1201machine:sat_head_scanner'), 1),
], 'hbm1201machine:sat_scanner', 600, 10000);
recipes['arc_welder_sat_radar.json'] = arc([
  inp(item('hbm1201machine:sat_base'), 1), inp(item('hbm1201machine:sat_head_radar'), 1),
], 'hbm1201machine:sat_radar', 600, 10000);
recipes['arc_welder_sat_laser.json'] = arc([
  inp(item('hbm1201machine:sat_base'), 1), inp(item('hbm1201machine:sat_head_laser'), 1),
], 'hbm1201machine:sat_laser', 600, 50000);
recipes['arc_welder_sat_resonator.json'] = arc([
  inp(item('hbm1201machine:sat_base'), 1), inp(item('hbm1201machine:sat_head_resonator'), 1),
], 'hbm1201machine:sat_resonator', 600, 50000);

// 1.0.27 ass.satelliterelay -> sat_foeq
recipes['assembly_machines/ass_satellite_relay.json'] = assembly([
  inp(item('hbm1201resource:shell_titanium'), 3),
  inp(item('hbm1201resource:plate_desh'), 8),
  inp(item('hbm1201resource:photo_panel'), 16),
  inp(item('hbm1201resource:thruster_nuclear'), 1),
  inp(item('hbm1201resource:ingot_uranium_fuel'), 6),
  inp(item('hbm1201resource:circuit_basic'), 24),
  inp(item('hbm1201resource:magnetron'), 3),
  inp(item('hbm1201resource:battery_lithium'), 1),
], 'hbm1201machine:sat_foeq', 600, 100, { fluid: 'hbm1201resource:hydrogen', amount: 1000 });

// 1.0.27 ass.satelliteasteroidminer -> sat_miner
recipes['assembly_machines/ass_satellite_miner.json'] = assembly([
  inp(tag('forge:ingots/saturnite'), 24),
  inp(item('hbm1201resource:motor_desh'), 2),
  inp(item('hbm1201resource:drill_titanium'), 2),
  inp(item('hbm1201resource:circuit_advanced'), 12),
  inp(item('hbm1201machine:thruster_small'), 1),
  inp(item('hbm1201resource:photo_panel'), 12),
  inp(item('hbm1201resource:centrifuge_element'), 4),
  inp(item('hbm1201resource:battery_lithium'), 1),
], 'hbm1201machine:sat_miner', 600, 100, { fluid: 'hbm1201resource:kerosene', amount: 1000 });

// 1.0.27 ass.satellitelunarminer -> sat_lunar_miner
recipes['assembly_machines/ass_satellite_lunar_miner.json'] = assembly([
  inp(item('hbm1201resource:ingot_meteorite'), 4),
  inp(item('hbm1201resource:plate_desh'), 4),
  inp(item('hbm1201resource:motor'), 2),
  inp(item('hbm1201resource:drill_titanium'), 2),
  inp(item('hbm1201resource:circuit_advanced'), 8),
  inp(item('hbm1201machine:thruster_small'), 1),
  inp(item('hbm1201resource:photo_panel'), 12),
  inp(item('hbm1201resource:battery_lithium'), 1),
], 'hbm1201machine:sat_lunar_miner', 600, 100, { fluid: 'hbm1201resource:kerosene', amount: 1000 });

// CE detectorsat -> port sat_detector
recipes['assembly_machines/ass_satellite_detector.json'] = assembly([
  inp(tag('forge:plates/cast_gold'), 16),
  inp(item('hbm1201resource:photo_panel'), 64),
  inp(tag('forge:wires/dense_bscco'), 16),
  inp(item('hbm1201resource:circuit_bismoid'), 24),
  inp(item('hbm1201resource:part_generic_low_density_element'), 16),
  inp(item('hbm1201resource:circuit_controller_advanced'), 1),
], 'hbm1201machine:sat_detector', 1200, 25000);

// CE spacelab -> port sat_science
recipes['assembly_machines/ass_satellite_science.json'] = assembly([
  inp(item('hbm1201resource:shell_aluminium'), 16),
  inp(item('hbm1201resource:photo_panel'), 32),
  inp(item('hbm1201resource:circuit_basic'), 16),
  inp(item('hbm1201resource:circuit_atomic_clock'), 4),
  inp(item('hbm1201resource:part_generic_low_density_element'), 16),
  inp(item('hbm1201resource:circuit_controller'), 1),
], 'hbm1201machine:sat_science', 1200, 25000);

// CE plasma_forge gerald -> 端口无 plasma_forge，改用铁砧建造 tier 5（7 项输入）
recipes['anvil_construction/sat_gerald.json'] = {
  type: 'hbm1201machine:anvil_construction',
  tier: 5,
  inputs: [
    inp(tag('forge:plates/cast_schrabidate'), 128),
    inp(tag('forge:wires/dense_bscco'), 128),
    inp(item('hbm1201nuclear:det_nuke'), 64),
    inp(item('hbm1201resource:part_generic_heavy_duty_element'), 256),
    inp(item('hbm1201resource:circuit_controller_quantum'), 64),
    inp(item('hbm1201resource:circuit_crystal'), 12),
    inp(item('hbm1201machine:drive_disk_orbitdata_processed'), 16),
  ],
  outputs: [{ item: 'hbm1201machine:sat_gerald', count: 1, chance: 1 }],
};

// CE/1.0.27 ToolRecipes: sat_relay = sat_chip + ducttape + radar_linker
recipes['sat_relay.json'] = {
  type: 'minecraft:crafting_shapeless',
  ingredients: [item('hbm1201machine:sat_chip'), item('hbm1201resource:ducttape'), item('hbm1201machine:radar_linker')],
  result: { item: 'hbm1201machine:sat_relay', count: 1 },
};

// ---------- 火箭 / 飞船 / 结构 ----------
recipes['assembly_machines/ass_missile_assembly.json'] = assembly([
  inp(item('hbm1201resource:shell_aluminium'), 2),
  inp(item('hbm1201resource:shell_titanium'), 4),
  inp(item('hbm1201resource:ingot_pc'), 8),
  inp(item('hbm1201machine:rocket_fuel'), 8),
  inp(item('hbm1201resource:circuit_basic'), 1),
], 'hbm1201machine:missile_assembly', 200, 100);

recipes['assembly_machines/ass_soyuz.json'] = assembly([
  inp(item('hbm1201resource:shell_titanium'), 32),
  inp(tag('forge:ingots/rubber'), 64),
  inp(item('hbm1201machine:rocket_fuel'), 64),
  inp(item('hbm1201machine:thruster_small'), 12),
  inp(item('hbm1201machine:thruster_medium'), 12),
  inp(item('hbm1201resource:circuit_controller'), 4),
  inp(item('hbm1201resource:part_generic_low_density_element'), 32),
  inp(item('hbm1201machine:drive_flash_flightsim'), 4),
], 'hbm1201machine:missile_soyuz', 6000, 25000);

recipes['assembly_machines/ass_soyuz_lander.json'] = assembly([
  inp(item('hbm1201resource:shell_aluminium'), 4),
  inp(tag('forge:ingots/rubber'), 16),
  inp(item('hbm1201machine:rocket_fuel'), 16),
  inp(item('hbm1201machine:thruster_small'), 3),
  inp(item('hbm1201resource:circuit_controller_advanced'), 3),
  inp(item('hbm1201resource:part_generic_low_density_element'), 12),
  inp(item('hbm1201machine:drive_flash_flightsim'), 8),
], 'hbm1201machine:missile_soyuz_lander', 2400, 25000);

recipes['assembly_machines/ass_shuttle_missile.json'] = assembly([
  inp(item('hbm1201machine:missile_generic'), 1),
  inp(item('hbm1201machine:missile_strong'), 1),
  inp(item('minecraft:orange_dye'), 5),
  inp(item('hbm1201resource:canister_full'), 24),
  inp(tag('forge:ingots/fiberglass'), 12),
  inp(item('hbm1201resource:circuit_basic'), 3),
  inp(item('hbm1201resource:ingot_semtex'), 8),
  inp(item('minecraft:glass_pane'), 6),
  inp(tag('forge:plates/steel'), 4),
], 'hbm1201machine:missile_shuttle', 200, 100);

recipes['assembly_machines/ass_stealth_missile.json'] = assembly([
  inp(tag('forge:plates/titanium'), 20),
  inp(tag('forge:plates/aluminium'), 20),
  inp(item('minecraft:black_dye'), 16),
  inp(item('hbm1201resource:ingot_polymer'), 16),
  inp(tag('forge:ingots/c4'), 4),
  inp(item('hbm1201resource:circuit_advanced'), 4),
  inp(item('hbm1201resource:bolt_steel'), 32),
], 'hbm1201machine:missile_stealth', 1200, 100);

recipes['assembly_machines/ass_lambda_rocket.json'] = assembly([
  inp(item('hbm1201resource:part_generic_plate_alclad_generic'), 32),
  inp(item('hbm1201resource:ingot_tungsten_carbide'), 12),
  inp(item('hbm1201machine:rocket_fuel'), 64),
  inp(item('hbm1201resource:circuit_basic'), 24),
  inp(item('hbm1201machine:drive_disk_flightdata_processed'), 1),
], 'hbm1201machine:missile_lambda', 1200, 50000);

recipes['anvil_construction/missile_doomsday.json'] = {
  type: 'hbm1201machine:anvil_construction',
  tier: 5,
  inputs: [
    inp(item('hbm1201machine:missile_doomsday_rusted'), 1),
    inp(item('hbm1201resource:ingot_polymer'), 8),
    inp(item('hbm1201resource:plate_welded_aluminium'), 2),
    inp(item('hbm1201resource:billet_pu239'), 3),
  ],
  outputs: [{ item: 'hbm1201machine:missile_doomsday', count: 1, chance: 1 }],
};

recipes['mp_thruster_15_balefire_large_rad.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['CCC', 'CTC', 'CCC'],
  key: { C: tag('forge:plates/cast_copper'), T: item('hbm1201machine:mp_thruster_15_balefire_large') },
  result: { item: 'hbm1201machine:mp_thruster_15_balefire_large_rad', count: 1 },
};

// CE component_shaped 需要 16000 mB TRITIUM；端口装配机储罐上限 4000 mB，
// 改用 1 个 16,000 mB universal fluid_barrel_full 作为氚载体（与 CE 的 barrel 等容量）。
recipes['assembly_machines/ass_mp_warhead_15_boxcar.json'] = assembly([
  inp(tag('forge:ingots/starmetal'), 4),
  inp(item('hbm1201nuclear:det_nuke'), 1),
  inp(item('hbm1201resource:circuit_advanced'), 2),
  inp(item('hbm1201resource:boxcar'), 1),
  inp(item('hbm1201resource:fluid_barrel_full'), 1),
], 'hbm1201machine:mp_warhead_15_boxcar', 400, 100);

// 1.0.27 ass.soyuzcore
recipes['assembly_machines/ass_struct_soyuz_core.json'] = assembly([
  inp(item('hbm1201resource:plate_welded_steel'), 16),
  inp(item('hbm1201resource:upgrade_speed_3'), 2),
  inp(item('hbm1201resource:upgrade_power_3'), 3),
  inp(item('hbm1201resource:circuit_controller'), 4),
  inp(item('hbm1201resource:battery_lithium'), 1),
], 'hbm1201machine:struct_soyuz_core', 1200, 100);

// CE struct_launcher（hbm:steel_scaffolds -> steel_scaffold_steel；forge:pipes/steel -> pipe_steel；forge:concretes -> concrete）
recipes['struct_launcher.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['PPP', 'SDS', 'CCC'],
  key: {
    P: tag('forge:plates/steel'),
    S: item('hbm1201machine:steel_scaffold_steel'),
    D: item('hbm1201resource:pipe_steel'),
    C: item('hbm1201resource:concrete'),
  },
  result: { item: 'hbm1201resource:struct_launcher', count: 8 },
};

// CE struct_scaffold（hbm:red_cable -> red_cable_classic；fluid_duct_neo -> pipe_steel）
recipes['struct_scaffold.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['SSS', 'DCD', 'SSS'],
  key: {
    S: item('hbm1201machine:steel_scaffold_steel'),
    D: item('hbm1201resource:pipe_steel'),
    C: item('hbm1201machine:red_cable_classic'),
  },
  result: { item: 'hbm1201resource:struct_scaffold', count: 8 },
};

// ---------- 校验 + 写入 ----------
function itemExists(id) {
  const [ns, name] = id.split(':');
  if (ns === 'minecraft') return true;
  return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json'));
}
function tagExists(name) {
  return fs.existsSync(path.join(DATA, 'forge/tags/items', name.replace(/^forge:/, '') + '.json'))
      || fs.existsSync(path.join(DATA, 'c/tags/items', name.replace(/^c:/, '') + '.json'))
      || fs.existsSync(path.join(DATA, 'hbm1201machine/tags/items', name.replace(/^hbm1201machine:/, '') + '.json'));
}
function checkIngredient(where, ing) {
  if (ing.item && !itemExists(ing.item)) throw new Error(`${where}: missing item ${ing.item}`);
  if (ing.tag && !tagExists(ing.tag)) throw new Error(`${where}: missing tag ${ing.tag}`);
}
function checkFluid(where, id) {
  const name = id.split(':')[1];
  const fluidData = fs.readFileSync(ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/fluid/FluidData.java', 'utf8');
  if (!fluidData.includes(`new FluidInfo("${name}"`)) throw new Error(`${where}: missing fluid ${id}`);
}
for (const [rel, r] of Object.entries(recipes)) {
  if (r.type === 'minecraft:crafting_shaped') {
    for (const [k, ing] of Object.entries(r.key)) checkIngredient(rel + ' key ' + k, ing);
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'minecraft:crafting_shapeless') {
    r.ingredients.forEach((ing, i) => checkIngredient(rel + ' ing ' + i, ing));
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'hbm1201machine:assembly_machine') {
    r.inputs.forEach((s, i) => checkIngredient(rel + ' input ' + i, s.ingredient));
    if (r.fluid_input) checkFluid(rel + ' fluid_input', r.fluid_input.fluid);
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'hbm1201machine:arc_welder') {
    r.inputs.forEach((s, i) => checkIngredient(rel + ' input ' + i, s.ingredient));
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'hbm1201machine:chemical_plant') {
    r.item_inputs.forEach((s, i) => checkIngredient(rel + ' input ' + i, s.ingredient));
    r.fluid_inputs.forEach((f, i) => checkFluid(rel + ' fluid_input ' + i, f.fluid));
    r.item_outputs.forEach((s, i) => { if (!itemExists(s.item)) throw new Error(`${rel}: missing output ${s.item}`); });
  } else if (r.type === 'hbm1201machine:anvil_construction') {
    r.inputs.forEach((s, i) => checkIngredient(rel + ' input ' + i, s.ingredient));
    r.outputs.forEach((s, i) => { if (!itemExists(s.item)) throw new Error(`${rel}: missing output ${s.item}`); });
  } else throw new Error(`${rel}: unknown type ${r.type}`);
}

let written = 0;
for (const [rel, r] of Object.entries(recipes)) {
  const p = path.join(OUT, rel);
  if (fs.existsSync(p)) {
    const old = fs.readFileSync(p, 'utf8');
    const next = JSON.stringify(r, null, 2) + '\n';
    if (old === next) continue;
    throw new Error('refusing to overwrite existing recipe: ' + rel);
  }
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, JSON.stringify(r, null, 2) + '\n');
  written++;
}
console.log(`1075 recipes validated and written: ${written} new files (${Object.keys(recipes).length} total definitions)`);
for (const rel of Object.keys(recipes)) console.log('  ' + rel);
