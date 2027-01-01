// 1085 pellet_gas / inf_water / fluid_tank / singularity chain = 10 配方
// 用法：node hbm_work/gen/gen_infwater_singularity_1085.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const RECIPES = RES + '/data/hbm1201machine/recipes';
const ASSETS = RES + '/assets';
const DATA = RES + '/data';

const item = id => ({ item: id });
const tag = name => ({ tag: name });
const inp = (ingredient, count = 1) => ({ ingredient, count });
const shaped = (pattern, key, result, count = 1) => ({
  type: 'minecraft:crafting_shaped', pattern,
  key: Object.fromEntries(Object.entries(key).map(([k, v]) => [k, v])),
  result: { item: result, count },
});
const shapeless = (ingredients, result, count = 1) => ({
  type: 'minecraft:crafting_shapeless',
  ingredients: ingredients.map(x => x),
  result: { item: result, count },
});
const assembly = (inputs, result, count = 1, duration = 100, power = 100, fluid_input = undefined) => {
  const r = { type: 'hbm1201machine:assembly_machine', inputs, result: { item: result, count }, duration, power };
  if (fluid_input) r.fluid_input = fluid_input;
  return r;
};

const S = 'hbm1201resource:';
const M = 'hbm1201machine:';
const recipes = {
  'crafting_materials/pellet_gas.json': shapeless([
    item('minecraft:water_bucket'), item('minecraft:glowstone_dust'), tag('forge:plates/steel'),
  ], S + 'pellet_gas', 2),
  'assembly_machines/ass_inf_water.json': assembly([
    inp(tag('forge:plates/aluminium'), 6),
    inp(item('minecraft:diamond'), 1),
  ], S + 'inf_water', 1, 100, 100, { fluid: 'minecraft:water', amount: 1000 }),
  'crafting_materials/inf_water_mk2.json': shaped(['BPB', 'PTP', 'BPB'], {
    B: item(S + 'inf_water'), P: item(S + 'pipe_steel'), T: item(S + 'shell_steel'),
  }, S + 'inf_water_mk2', 1),
  'crafting_materials/fluid_tank_empty.json': shaped(['121', '1G1', '121'], {
    '1': tag('forge:plates/aluminium'), '2': tag('forge:plates/iron'), G: item('minecraft:glass_pane'),
  }, S + 'fluid_tank_empty', 8),
  'crafting_materials/fluid_tank_lead_empty.json': shaped(['LUL', 'LTL', 'LUL'], {
    L: tag('forge:plates/lead'), U: item(S + 'billet_u238'), T: item(S + 'fluid_tank_empty'),
  }, S + 'fluid_tank_lead_empty', 4),
  'assembly_machines/ass_singularity.json': assembly([
    inp(tag('forge:nuggets/euphemium'), 4),
    inp(item(S + 'cell_empty'), 4),
    inp(tag('forge:storage_blocks/schrabidium'), 1),
  ], S + 'singularity', 1, 100, 100, { fluid: S + 'aschrab', amount: 4000 }),
  'crafting_materials/singularity_counter_resonant.json': shaped(['CTC', 'TST', 'CTC'], {
    C: tag('forge:plates/combine_steel'), T: tag('forge:ingots/magnetized_tungsten'), S: item(S + 'singularity'),
  }, S + 'singularity_counter_resonant', 1),
  'crafting_materials/singularity_super_heated.json': shaped(['CTC', 'TST', 'CTC'], {
    C: tag('forge:plates/saturnite'), T: item(S + 'powder_power'), S: item(S + 'singularity'),
  }, S + 'singularity_super_heated', 1),
  'crafting_materials/black_hole.json': shaped(['SSS', 'SCS', 'SSS'], {
    S: item(S + 'crystal_xen'), C: item(S + 'singularity'),
  }, S + 'black_hole', 1),
  'crafting_materials/singularity_spark.json': shaped(['XAX', 'BCB', 'XAX'], {
    X: item(S + 'plate_dineutronium'), A: item(S + 'singularity_counter_resonant'),
    B: item(S + 'singularity_super_heated'), C: item(S + 'black_hole'),
  }, S + 'singularity_spark', 1),
};

function modelExists(ns, name) { return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json')); }
function itemExists(id) { if (id.startsWith('minecraft:')) return true; const [ns, n] = id.split(':'); return modelExists(ns, n); }
function tagExists(name) {
  if (name.startsWith('forge:')) return fs.existsSync(path.join(DATA, 'forge/tags/items', name.slice(6) + '.json'));
  if (name.startsWith('c:')) return fs.existsSync(path.join(DATA, 'c/tags/items', name.slice(2) + '.json'));
  return false;
}
const fluidNames = new Set();
{
  const src = fs.readFileSync(ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/fluid/FluidData.java', 'utf8');
  for (const m of src.matchAll(/new FluidInfo\("([a-z0-9_]+)"/g)) fluidNames.add(m[1]);
}
for (const [rel, r] of Object.entries(recipes)) {
  if (r.type === 'minecraft:crafting_shaped') {
    for (const ing of Object.values(r.key)) { if (ing.item && !itemExists(ing.item)) throw new Error(rel + ' missing item ' + ing.item); if (ing.tag && !tagExists(ing.tag)) throw new Error(rel + ' missing tag ' + ing.tag); }
    if (!itemExists(r.result.item)) throw new Error(rel + ' missing result ' + r.result.item);
  } else if (r.type === 'minecraft:crafting_shapeless') {
    for (const ing of r.ingredients) { if (ing.item && !itemExists(ing.item)) throw new Error(rel + ' missing item ' + ing.item); if (ing.tag && !tagExists(ing.tag)) throw new Error(rel + ' missing tag ' + ing.tag); }
    if (!itemExists(r.result.item)) throw new Error(rel + ' missing result ' + r.result.item);
  } else if (r.type === 'hbm1201machine:assembly_machine') {
    for (const x of r.inputs) { if (x.ingredient.item && !itemExists(x.ingredient.item)) throw new Error(rel + ' missing item ' + x.ingredient.item); if (x.ingredient.tag && !tagExists(x.ingredient.tag)) throw new Error(rel + ' missing tag ' + x.ingredient.tag); }
    if (r.fluid_input) { const n = r.fluid_input.fluid.split(':')[1]; if (!fluidNames.has(n)) throw new Error(rel + ' missing fluid ' + n); }
    if (!itemExists(r.result.item)) throw new Error(rel + ' missing result ' + r.result.item);
  }
}
let written = 0, unchanged = 0;
for (const [rel, r] of Object.entries(recipes)) {
  const p = path.join(RECIPES, rel);
  const next = JSON.stringify(r, null, 2) + '\n';
  if (fs.existsSync(p)) { if (fs.readFileSync(p, 'utf8') === next) { unchanged++; continue; } throw new Error('refusing overwrite ' + rel); }
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, next);
  written++;
}
const checks = Object.entries(recipes).map(([rel, r]) => ({
  id: 'hbm1201machine:' + rel.replace(/\.json$/, ''), item: r.result.item, count: r.result.count ?? 1,
}));
fs.writeFileSync(ROOT + '/hbm_work/ports/infwater_singularity_1085.json', JSON.stringify({ written, unchanged, checks }, null, 2) + '\n');
console.log(`1085 written=${written}, unchanged=${unchanged}, total=${checks.length}`);
