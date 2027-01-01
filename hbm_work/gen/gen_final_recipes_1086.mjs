// 1086 收尾：3 个占位 legacy 方块 + 剩余 38 条非武器 CE 配方
// 用法：node hbm_work/gen/gen_final_recipes_1086.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const ASSETS = RES + '/assets';
const RA = ASSETS + '/hbm1201resource';
const RECIPES = RES + '/data/hbm1201machine/recipes';
const DATA = RES + '/data';
const CE_TEX = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/assets/hbm/textures/blocks';

// ---------- 1) 3 blocks assets ----------
const BLOCKS = [
  { id: 'rad_absorber', tex: 'absorber.png', en: 'Radiation Absorber', zh: '辐射吸收器' },
  { id: 'tesla', tex: 'tesla.png', en: 'Tesla Coil', zh: '特斯拉线圈' },
  { id: 'drone_waypoint', tex: 'drone_waypoint.png', en: 'Transport Drone Waypoint', zh: '运输无人机航路点' },
];
let assetsWritten = 0;
function writeIfAbsent(p, obj) {
  if (fs.existsSync(p)) return;
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, typeof obj === 'string' ? obj : JSON.stringify(obj, null, 2) + '\n');
  assetsWritten++;
}
for (const b of BLOCKS) {
  const td = RA + '/textures/block/' + b.id + '.png';
  if (!fs.existsSync(td)) { fs.copyFileSync(CE_TEX + '/' + b.tex, td); assetsWritten++; }
  writeIfAbsent(RA + '/blockstates/' + b.id + '.json', { variants: { '': { model: 'hbm1201resource:block/' + b.id } } });
  writeIfAbsent(RA + '/models/block/' + b.id + '.json', { parent: 'minecraft:block/cube_all', textures: { all: 'hbm1201resource:block/' + b.id } });
  writeIfAbsent(RA + '/models/item/' + b.id + '.json', { parent: 'hbm1201resource:block/' + b.id });
  writeIfAbsent(DATA + '/hbm1201resource/loot_tables/blocks/' + b.id + '.json', {
    type: 'minecraft:block', pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: 'hbm1201resource:' + b.id }], conditions: [{ condition: 'minecraft:survives_explosion' }] }],
  });
  for (const [lang, key] of [['en_us', 'en'], ['zh_cn', 'zh']]) {
    const p = RA + '/lang/' + lang + '.json';
    const j = JSON.parse(fs.readFileSync(p, 'utf8'));
    j['block.hbm1201resource.' + b.id] = b[key];
    fs.writeFileSync(p, JSON.stringify(j, null, 2) + '\n');
  }
}

// ---------- helpers ----------
const item = id => ({ item: id });
const tag = n => ({ tag: n });
const inp = (ingredient, count = 1) => ({ ingredient, count });
const S = 'hbm1201resource:';
const M = 'hbm1201machine:';
const N = 'hbm1201nuclear:';
function modelExists(ns, name) { return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json')); }
function portItem(ceId) {
  if (ceId.startsWith('minecraft:')) return ceId;
  const raw = ceId.replace(/^hbm:/, '');
  const found = ['hbm1201machine', 'hbm1201resource', 'hbm1201nuclear'].filter(ns => modelExists(ns, raw)).map(ns => ns + ':' + raw);
  if (found.length !== 1) throw new Error('portItem ' + ceId + ' => ' + found.join(','));
  return found[0];
}
function tagExists(n) {
  if (n.startsWith('forge:')) return fs.existsSync(path.join(DATA, 'forge/tags/items', n.slice(6) + '.json'));
  if (n.startsWith('c:')) return fs.existsSync(path.join(DATA, 'c/tags/items', n.slice(2) + '.json'));
  return false;
}

const recipes = {};
const shaped = (pattern, key, result, count = 1) => ({
  type: 'minecraft:crafting_shaped', pattern,
  key: Object.fromEntries(Object.entries(key).map(([k, v]) => [k, v])),
  result: { item: result, count },
});
const shapeless = (ingredients, result, count = 1) => ({ type: 'minecraft:crafting_shapeless', ingredients, result: { item: result, count } });
const assembly = (inputs, result, count = 1, duration = 100, power = 100, fluid_input = undefined) => {
  const r = { type: 'hbm1201machine:assembly_machine', inputs, result: { item: result, count }, duration, power };
  if (fluid_input) r.fluid_input = fluid_input;
  return r;
};
const anvilC = (tier, inputs, result, count = 1) => ({
  type: 'hbm1201machine:anvil_construction', tier,
  inputs, outputs: [{ item: result, count, chance: 1 }],
});

// ---------- 2) recipes ----------
recipes['crafting_materials/tape_recorder.json'] = shaped(['TST', 'SSS'], {
  T: tag('forge:ingots/tungsten'), S: tag('forge:ingots/steel'),
}, M + 'tape_recorder', 4);

recipes['crafting_materials/australium_iii.json'] = shaped(['WSW', 'PAP', 'SPS'], {
  W: tag('forge:wires/dense_gold'), S: tag('forge:plates/welded_steel'), P: item(S + 'ingot_pc'), A: tag('forge:ingots/australium'),
}, N + 'australium_iii', 1);

recipes['crafting_materials/black_diamond.json'] = shaped(['NIN', 'IGI', 'NIN'], {
  N: tag('forge:nuggets/au198'), I: item(portItem('hbm:ink')), G: tag('forge:gems/volcanic'),
}, N + 'black_diamond', 1);

recipes['anvil_construction/demon_core_open.json'] = anvilC(3, [
  inp(item(N + 'man_core'), 1), inp(tag('forge:ingots/beryllium'), 4), inp(item(S + 'screwdriver'), 1),
], N + 'demon_core_open', 1);

recipes['crafting_materials/gas_mask_filter_piss.json'] = shaped(['I', 'F'], {
  I: item('minecraft:iron_ingot'), F: item(S + 'rag_piss'),
}, N + 'gas_mask_filter_piss', 1);
recipes['crafting_materials/gas_mask_filter_rag.json'] = shaped(['I', 'F'], {
  I: item('minecraft:iron_ingot'), F: item(S + 'rag_damp'),
}, N + 'gas_mask_filter_rag', 1);

recipes['crafting_materials/jackt.json'] = shaped(['S S', 'LIL', 'LIL'], {
  S: tag('forge:plates/steel'), L: item('minecraft:leather'), I: tag('forge:ingots/rubber'),
}, N + 'jackt', 1);
recipes['crafting_materials/jackt2.json'] = shaped(['S S', 'LIL', 'III'], {
  S: tag('forge:plates/steel'), L: item('minecraft:leather'), I: tag('forge:ingots/rubber'),
}, N + 'jackt2', 1);

recipes['anvil_construction/wings_limp.json'] = anvilC(2, [
  inp(item('minecraft:bone'), 16), inp(item('minecraft:leather'), 4), inp(item('minecraft:feather'), 24),
], N + 'wings_limp', 1);
recipes['anvil_smithing/wings_murk.json'] = {
  type: 'hbm1201machine:anvil_smithing', tier: 1916169,
  inputs: [inp(item(N + 'wings_limp'), 1), inp(item(M + 'particle_tachyon'), 1)],
  result: { item: N + 'wings_murk', count: 1 },
};

recipes['anvil_construction/yellow_barrel.json'] = anvilC(3, [
  inp(item(S + 'tank_steel'), 1), inp(tag('forge:plates/lead'), 2), inp(item(S + 'nuclear_waste'), 10),
], N + 'yellow_barrel', 1);

recipes['crafting_materials/balefire_and_steel.json'] = shapeless([
  tag('forge:ingots/steel'), item(N + 'egg_balefire_shard'),
], S + 'balefire_and_steel', 1);
recipes['crafting_materials/balefire_scrambled.json'] = shapeless([
  item('minecraft:bowl'), item(N + 'egg_balefire'),
], S + 'balefire_scrambled', 1);

recipes['assembly_machines/ass_can_creature.json'] = assembly([
  inp(item(S + 'can_empty'), 1), inp(item('minecraft:potion'), 1), inp(item('minecraft:sugar'), 1),
], S + 'can_creature', 1, 100, 100, { fluid: S + 'diesel', amount: 1000 });

recipes['chemical_plant/chemplant_capacitor_spark.json'] = {
  type: 'hbm1201machine:chemical_plant', duration: 100, power: 100000,
  item_inputs: [
    inp(tag('forge:plates/cast_cmb'), 12), inp(item(S + 'powder_spark_mix'), 32),
    inp(item(S + 'pellet_charged'), 32), inp(item(S + 'circuit_chip_quantum'), 16),
  ],
  fluid_inputs: [{ fluid: S + 'perfluoromethyl_cold', amount: 8000 }],
  item_outputs: [{ item: S + 'capacitor_spark', count: 1 }],
  fluid_outputs: [{ fluid: S + 'perfluoromethyl', amount: 8000 }],
};

recipes['assembly_machines/ass_chocolate_milk.json'] = assembly([
  inp(item('minecraft:glass_pane'), 1), inp(item('minecraft:cocoa_beans'), 1), inp(item('minecraft:milk_bucket'), 1),
], S + 'chocolate_milk', 1, 100, 100, { fluid: S + 'nitroglycerin', amount: 1000 });

recipes['crafting_materials/gas_empty.json'] = shaped(['S ', 'AA', 'AA'], {
  S: tag('forge:plates/copper'), A: tag('forge:plates/steel'),
}, S + 'gas_empty', 2);

recipes['assembly_machines/ass_item_expensive_cmb_tubes.json'] = assembly([
  inp(item(S + 'item_expensive_bronze_tubes'), 3), inp(tag('forge:plates/cast_cmb'), 4), inp(item(S + 'powder_chlorophyte'), 12),
], S + 'item_expensive_cmb_tubes', 1, 6000, 10000000, { fluid: S + 'reformgas', amount: 4000 });

recipes['crafting_materials/mucho_mango.json'] = shapeless([
  item('minecraft:potion'), item('minecraft:sugar'), item('minecraft:sugar'), item('minecraft:orange_dye'),
], S + 'mucho_mango', 1);

recipes['crafting_materials/pellet_antimatter.json'] = shaped(['###', '###', '###'], { '#': item(S + 'cell_antimatter') }, S + 'pellet_antimatter', 1);

for (const [rec, dust] of [['record_lc', 'forge:dusts/lapis'], ['record_ss', 'forge:dusts/red_copper'], ['record_vc', 'forge:dusts/combine_steel']]) {
  recipes['crafting_materials/' + rec + '.json'] = shaped([' S ', 'SDS', ' S '], { S: item(S + 'ingot_pc'), D: tag(dust) }, S + rec, 1);
}

recipes['crafting_materials/rune_blank.json'] = shaped(['PSP', 'SDS', 'PSP'], {
  P: item(S + 'powder_magic'), S: tag('forge:ingots/starmetal'), D: item(S + 'circuit_bismoid'),
}, S + 'rune_blank', 1);
for (const [rune, core] of [['dagaz', 'singularity'], ['hagalaz', 'singularity_super_heated'], ['isa', 'singularity_counter_resonant'], ['jera', 'singularity_spark'], ['thurisaz', 'black_hole']]) {
  recipes['crafting_materials/rune_' + rune + '.json'] = shapeless([
    item(S + 'rune_blank'), item(S + 'powder_spark_mix'), item(S + core),
  ], S + 'rune_' + rune, 1);
}

recipes['shredder_scrap_oil.json'] = {
  type: 'hbm1201machine:shredder', ingredient: { item: N + 'dirt_dead' }, result: { item: S + 'scrap_oil', count: 1 },
};

recipes['crafting_materials/syringe_taint.json'] = shapeless([
  item(S + 'bottle2_empty'), item(S + 'syringe_metal_empty'), item(S + 'ducttape'), item(S + 'powder_magic'),
  tag('forge:nuggets/schrabidium'), item('minecraft:potion'),
], S + 'syringe_taint', 1);

recipes['crafting_materials/heart_container.json'] = shaped(['HAH', 'ACA', 'HAH'], {
  H: item(N + 'heart_piece'), A: tag('forge:ingots/aluminium'), C: item(S + 'coin_creeper'),
}, N + 'heart_container', 1);
recipes['crafting_materials/heart_booster.json'] = shaped(['GHG', 'MCM', 'GHG'], {
  G: item('minecraft:gold_ingot'), H: item(N + 'heart_container'), M: item(N + 'morning_glory'), C: item(S + 'coin_maskman'),
}, N + 'heart_booster', 1);
recipes['crafting_materials/heart_fab.json'] = shaped(['GHG', 'MCM', 'GHG'], {
  G: item(S + 'billet_polonium'), H: item(N + 'heart_booster'), M: item(portItem('hbm:coke_coal')), C: item(S + 'coin_worm'),
}, N + 'heart_fab', 1);

recipes['crafting_materials/decon.json'] = shaped(['BGB', 'SAS', 'BSB'], {
  B: tag('forge:ingots/beryllium'), G: item('minecraft:iron_bars'), S: tag('forge:ingots/steel'), A: item(S + 'rad_absorber'),
}, N + 'decon', 1);
recipes['crafting_materials/back_tesla.json'] = shaped(['DGD', 'GTG', 'DGD'], {
  D: item(S + 'ducttape'), G: tag('forge:wires/gold'), T: item(S + 'tesla'),
}, S + 'back_tesla', 1);
recipes['crafting_materials/drone_linker.json'] = shaped(['T', 'C'], {
  T: item(S + 'drone_waypoint'), C: item(S + 'circuit_basic'),
}, S + 'drone_linker', 1);

// ---------- 3) validate ----------
function itemExists(id) { if (id.startsWith('minecraft:')) return true; const [ns, n] = id.split(':'); return modelExists(ns, n); }
const fluidNames = new Set();
{
  const src = fs.readFileSync(ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/fluid/FluidData.java', 'utf8');
  for (const m of src.matchAll(/new FluidInfo\("([a-z0-9_]+)"/g)) fluidNames.add(m[1]);
}
function checkIng(rel, ing) {
  if (ing.item && !itemExists(ing.item)) throw new Error(rel + ': missing item ' + ing.item);
  if (ing.tag && !tagExists(ing.tag)) throw new Error(rel + ': missing tag ' + ing.tag);
}
function checkFluid(rel, id) { if (!id.startsWith('minecraft:') && !fluidNames.has(id.split(':')[1])) throw new Error(rel + ': missing fluid ' + id); }
for (const [rel, r] of Object.entries(recipes)) {
  if (r.type === 'minecraft:crafting_shaped') { Object.values(r.key).forEach(x => checkIng(rel, x)); if (!itemExists(r.result.item)) throw new Error(rel + ' missing result'); }
  else if (r.type === 'minecraft:crafting_shapeless') { r.ingredients.forEach(x => checkIng(rel, x)); if (!itemExists(r.result.item)) throw new Error(rel + ' missing result'); }
  else if (r.type === 'hbm1201machine:anvil_construction') { r.inputs.forEach(x => checkIng(rel, x.ingredient)); r.outputs.forEach(o => { if (!itemExists(o.item)) throw new Error(rel + ' missing output'); }); }
  else if (r.type === 'hbm1201machine:anvil_smithing') { r.inputs.forEach(x => checkIng(rel, x.ingredient)); if (!itemExists(r.result.item)) throw new Error(rel + ' missing result'); }
  else if (r.type === 'hbm1201machine:assembly_machine') { r.inputs.forEach(x => checkIng(rel, x.ingredient)); if (r.fluid_input) checkFluid(rel, r.fluid_input.fluid); if (!itemExists(r.result.item)) throw new Error(rel + ' missing result'); }
  else if (r.type === 'hbm1201machine:chemical_plant') { r.item_inputs.forEach(x => checkIng(rel, x.ingredient)); r.fluid_inputs.forEach(f => checkFluid(rel, f.fluid)); r.fluid_outputs.forEach(f => checkFluid(rel, f.fluid)); r.item_outputs.forEach(o => { if (!itemExists(o.item)) throw new Error(rel + ' missing output'); }); }
  else if (r.type === 'hbm1201machine:shredder') { checkIng(rel, r.ingredient); if (!itemExists(r.result.item)) throw new Error(rel + ' missing result'); }
  else throw new Error(rel + ' unknown type');
}

// ---------- 4) write ----------
let written = 0, unchanged = 0;
for (const [rel, r] of Object.entries(recipes)) {
  const p = path.join(RECIPES, rel);
  const next = JSON.stringify(r, null, 2) + '\n';
  if (fs.existsSync(p)) { if (fs.readFileSync(p, 'utf8') === next) { unchanged++; continue; } throw new Error('refusing overwrite ' + rel); }
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, next);
  written++;
}
const checks = Object.entries(recipes).map(([rel, r]) => {
  let itemId, count = 1;
  if (r.type === 'hbm1201machine:anvil_construction') { itemId = r.outputs[0].item; count = r.outputs[0].count ?? 1; }
  else if (r.type === 'hbm1201machine:chemical_plant') { itemId = r.item_outputs[0].item; count = r.item_outputs[0].count ?? 1; }
  else { itemId = r.result.item; count = r.result.count ?? 1; }
  return { id: 'hbm1201machine:' + rel.replace(/\.json$/, ''), item: itemId, count };
});
fs.writeFileSync(ROOT + '/hbm_work/ports/final_recipes_1086.json', JSON.stringify({ assetsWritten, written, unchanged, checks }, null, 2) + '\n');
console.log(`1086 assetsWritten=${assetsWritten}, written=${written}, unchanged=${unchanged}, checks=${checks.length}`);
