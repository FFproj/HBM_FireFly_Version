// 1081 小家族收尾：utility/medical/material 零件（CE shaped/shapeless/assembly/smelting 自动转换，缺料自动跳过并登记）
// 用法：node hbm_work/gen/gen_small_families_1081.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const ASSETS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets';
const DATA = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data';

const TARGETS = [
  'anvil_iron', 'anvil_lead',
  'arc_electrode_desh', 'arc_electrode_lanthanium', 'arc_electrode_saturnite',
  'bolt_lead', 'bolt_spike', 'bolt_steel', 'bolt_tungsten',
  'coil_copper_torus', 'coil_gold_torus', 'coil_magnetized_tungsten',
  'hand_drill', 'hand_drill_desh', 'injector_5htp', 'injector_knife', 'motor_bismuth', 'motor_desh',
  'padlock', 'padlock_reinforced', 'padlock_rusty', 'padlock_unbreakable',
  'pads_rubber', 'pads_slime', 'pads_static',
  'part_generic_piston_electric', 'part_generic_piston_pneumatic', 'part_lithium',
  'pill_herbal', 'pill_iodine', 'plant_item_rope', 'plant_item_tobacco',
  'radaway', 'radaway_flush', 'radaway_strong',
  'egg_balefire', 'egg_balefire_shard',
  'vent_chlorine', 'vent_chlorine_seal',
  'anchor_remote', 'pole_top', 'reactor_sensor', 'solid_fuel_presto_triplet', 'trapdoor_steel',
  'bathwater_mk2', 'cargo_elevator', 'decon', 'fireworks', 'horseshoe_magnet', 'industrial_magnet',
  'ink', 'medal_liquidator', 'night_vision', 'radx', 'refueler', 'shackles', 'back_tesla',
  'bottle_opener', 'catalytic_converter', 'cbt_device', 'containment_box', 'cordite', 'crackpipe',
  'definitelyfood', 'drone_linker', 'gear_large_steel', 'glowing_stew', 'lemon', 'loops',
  'pedestal_steel', 'pin', 'piston_selenium', 'polaroid', 'safety_fuse', 'sawblade',
  'schnitzel_vegan', 'watch', 'wiring_red_copper', 'xanax',
];

function modelExists(ns, name) { return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json')); }
function portItem(ceId) {
  if (typeof ceId !== 'string') throw new Error('bad item ' + JSON.stringify(ceId));
  if (ceId === 'hbm:undefined' || ceId.includes('undefined')) throw new Error('ce undefined item');
  if (ceId.startsWith('minecraft:')) return ceId;
  const raw = ceId.replace(/^hbm:/, '');
  const found = ['hbm1201machine', 'hbm1201resource', 'hbm1201nuclear']
    .filter(ns => modelExists(ns, raw)).map(ns => ns + ':' + raw);
  if (found.length !== 1) throw new Error(`portItem ${ceId}: ${found.join(',') || 'none'}`);
  return found[0];
}
function tagExists(name) {
  if (name.startsWith('forge:')) return fs.existsSync(path.join(DATA, 'forge/tags/items', name.slice(6) + '.json'));
  if (name.startsWith('c:')) return fs.existsSync(path.join(DATA, 'c/tags/items', name.slice(2) + '.json'));
  return false;
}
const TAG_MAP = {
  'forge:ingots/iron': { item: 'minecraft:iron_ingot' },
  'forge:ingots/any_plastic': { item: 'hbm1201resource:ingot_pc' },
  'forge:ingots/any_hardplastic': { item: 'hbm1201resource:ingot_polymer' },
  'forge:ingots/any_rubber': { tag: 'forge:ingots/rubber' },
  'forge:ingots/any_resistant_alloy': { tag: 'forge:ingots/tcalloy' },
  'forge:bolts/dura_steel': { item: 'hbm1201resource:bolt_dura' },
  'forge:pipes/dura_steel': { item: 'hbm1201resource:pipe_dura' },
  'forge:wires_dense/neodymium': { tag: 'forge:wires/dense_neodymium' },
  'forge:wires_dense/gold': { tag: 'forge:wires/dense_gold' },
  'forge:wires_dense/magnetized_tungsten': { tag: 'forge:wires/magtung' },
  'forge:wires/magnetized_tungsten': { tag: 'forge:wires/magtung' },
  'forge:plates_cast/steel': { tag: 'forge:plates/cast_steel' },
  'forge:plates_cast/any_resistant_alloy': { tag: 'forge:plates/cast_tcalloy' },
  'forge:plates_cast/saturnite': { tag: 'forge:plates/cast_saturn' },
  'forge:dusts/red_phosphorus': { item: 'hbm1201resource:powder_phosphorus' },
  'forge:slime_balls': { item: 'minecraft:slime_ball' },
  'forge:billets/polonium': { item: 'hbm1201resource:billet_polonium' },
  'forge:gems/diamond': { item: 'minecraft:diamond' },
  'forge:shells/steel': { item: 'hbm1201resource:shell_steel' },
  'minecraft:planks': { item: 'minecraft:oak_planks' },
  'minecraft:wooden_trapdoors': { item: 'minecraft:oak_trapdoor' },
  'forge:glass_blocks': { item: 'minecraft:glass' },
  'forge:ingots/any_bismoid': { tag: 'forge:ingots/bismuth_bronze' },
  'forge:wires_dense/red_copper': { item: 'hbm1201resource:wiring_red_copper' },
  'forge:dusts/niter': { item: 'hbm1201resource:niter' },
  'hbm:red_flowers': { item: 'minecraft:poppy' },
  'forge:dyes/black': { item: 'minecraft:black_dye' },
  'c:plates/titanium': { tag: 'forge:plates/titanium' },
  'c:dusts/lithium': { tag: 'forge:dusts/lithium' },
  'c:dusts/red_phosphorus': { item: 'hbm1201resource:powder_phosphorus' },
  'c:ingots/any_resistant_alloy': { tag: 'forge:ingots/tcalloy' },
  'c:ingots/any_plastic': { item: 'hbm1201resource:ingot_pc' },
  'c:ingots/any_hardplastic': { item: 'hbm1201resource:ingot_polymer' },
};
function portTag(ceTag) {
  const t = ceTag.startsWith('#') ? ceTag.slice(1) : ceTag;
  if (TAG_MAP[t]) return TAG_MAP[t];
  if (tagExists(t)) return { tag: t };
  if (t.startsWith('c:') && tagExists('forge:' + t.slice(2))) return { tag: 'forge:' + t.slice(2) };
  throw new Error('unmapped/missing tag ' + ceTag);
}
function ingredientFrom(v) {
  if (typeof v === 'string') return v.startsWith('#') ? portTag(v) : { item: portItem(v) };
  if (v.item) return { item: portItem(v.item) };
  if (v.tag) return portTag(v.tag);
  if (Array.isArray(v.items)) {
    if (v.items.length !== 1) throw new Error('multi items');
    return v.items[0].startsWith('#') ? portTag(v.items[0]) : { item: portItem(v.items[0]) };
  }
  throw new Error('unknown ingredient ' + JSON.stringify(v));
}

function walk(d, out) {
  for (const e of fs.readdirSync(d, { withFileTypes: true })) {
    const p = path.join(d, e.name);
    if (e.isDirectory()) walk(p, out);
    else if (e.name.endsWith('.json')) {
      let j; try { j = JSON.parse(fs.readFileSync(p, 'utf8')); } catch { continue; }
      out.push({ file: path.relative(CE, p).split(path.sep).join('/'), j });
    }
  }
}
const all = []; walk(CE, all);
const outsOf = j => {
  const out = [];
  const add = v => {
    if (typeof v === 'string') { if (v.startsWith('hbm:')) out.push(v.slice(4)); return; }
    if (Array.isArray(v)) { v.forEach(add); return; }
    if (v && typeof v === 'object') for (const k of ['id', 'item']) if (typeof v[k] === 'string' && v[k].startsWith('hbm:')) out.push(v[k].slice(4));
  };
  for (const k of ['result', 'output', 'outputs', 'output_items', 'item_outputs']) if (j[k] != null) add(j[k]);
  return out;
};
const hits = {};
for (const r of all) for (const o of outsOf(r.j)) (hits[o] ||= []).push(r);
const PREF = j => j.type === 'minecraft:crafting_shaped' ? 0
  : j.type === 'minecraft:crafting_shapeless' ? 1
  : j.type === 'minecraft:smelting' ? 2
  : j.type === 'hbm:assembly_machine' ? 3
  : j.type === 'hbm:anvil_construction' ? 4
  : j.type === 'hbm:component_shaped' ? 5 : 6;

const recipes = {};
const skipped = [];
for (const w of TARGETS) {
  try {
    const cands = (hits[w] || []).filter(x => !x.file.includes('recycle'));
    if (!cands.length) throw new Error('no CE recipe');
    const r = cands.slice().sort((a, b) => PREF(a.j) - PREF(b.j) || a.file.localeCompare(b.file))[0];
    const j = r.j;
    let out, rel;
    if (j.type === 'minecraft:crafting_shaped') {
      const key = {};
      for (const [k, v] of Object.entries(j.key)) key[k] = ingredientFrom(v);
      const res = { item: portItem(j.result.item) };
      if (j.result.count && j.result.count !== 1) res.count = j.result.count;
      out = { type: 'minecraft:crafting_shaped', pattern: j.pattern, key, result: res };
      rel = 'crafting_materials/' + w + '.json';
    } else if (j.type === 'minecraft:crafting_shapeless') {
      const res = { item: portItem(j.result.item) };
      if (j.result.count && j.result.count !== 1) res.count = j.result.count;
      out = { type: 'minecraft:crafting_shapeless', ingredients: j.ingredients.map(ingredientFrom), result: res };
      rel = 'crafting_materials/' + w + '.json';
    } else if (j.type === 'minecraft:smelting') {
      out = { type: 'minecraft:smelting', ingredient: ingredientFrom(j.ingredient), result: portItem(j.result), experience: j.experience ?? 0.1, cookingtime: j.cookingtime ?? 200 };
      rel = 'crafting_materials/' + w + '.json';
    } else if (j.type === 'hbm:assembly_machine') {
      const inputs = (j.input_items || []).map(x => {
        if (x.material && x.shape) throw new Error('material shape unsupported: ' + x.material + ':' + x.shape);
        return { ingredient: ingredientFrom(x.ingredient), count: x.count ?? 1 };
      });
      const oi = j.output_items || [];
      if (oi.length !== 1) throw new Error('assembly output != 1');
      const o = oi[0];
      const res = typeof o === 'string' ? { item: portItem(o), count: 1 } : { item: portItem(o.id), count: o.count ?? 1 };
      out = { type: 'hbm1201machine:assembly_machine', inputs, result: res, duration: j.duration ?? 100, power: j.power ?? 100 };
      rel = 'assembly_machines/ass_' + w + '.json';
    } else if (j.type === 'hbm:anvil_construction') {
      throw new Error('anvil unsupported in this batch');
    } else {
      throw new Error('unsupported type ' + j.type);
    }
    // validate
    const itemExists = id => { if (id.startsWith('minecraft:')) return true; const [ns, name] = id.split(':'); return modelExists(ns, name); };
    const checkIng = ing => {
      if (ing.item && !itemExists(ing.item)) throw new Error('missing item ' + ing.item);
      if (ing.tag && !tagExists(ing.tag)) throw new Error('missing tag ' + ing.tag);
    };
    if (out.type === 'minecraft:crafting_shaped') {
      Object.values(out.key).forEach(checkIng);
      if (!itemExists(out.result.item)) throw new Error('missing result ' + out.result.item);
    } else if (out.type === 'minecraft:crafting_shapeless') {
      out.ingredients.forEach(checkIng);
      if (!itemExists(out.result.item)) throw new Error('missing result ' + out.result.item);
    } else if (out.type === 'minecraft:smelting') {
      checkIng(out.ingredient);
      if (!itemExists(out.result)) throw new Error('missing result ' + out.result);
    } else if (out.type === 'hbm1201machine:assembly_machine') {
      out.inputs.forEach(x => checkIng(x.ingredient));
      if (!itemExists(out.result.item)) throw new Error('missing result ' + out.result.item);
    }
    recipes[rel] = out;
  } catch (e) {
    skipped.push([w, e.message]);
  }
}

let written = 0, unchanged = 0;
for (const [rel, r] of Object.entries(recipes)) {
  const p = path.join(OUT, rel);
  const next = JSON.stringify(r, null, 2) + String.fromCharCode(10);
  if (fs.existsSync(p)) {
    if (fs.readFileSync(p, "utf8") === next) { unchanged++; continue; }
    throw new Error("refusing to overwrite existing recipe " + rel);
  }
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, next);
  written++;
}
const manifest = [];
for (const [rel, r] of Object.entries(recipes)) {
  let itemId, count = 1;
  if (r.type === 'minecraft:smelting') itemId = r.result;
  else { itemId = r.result.item; count = r.result.count ?? 1; }
  manifest.push({ id: 'hbm1201machine:' + rel.replace(/\.json$/, ''), item: itemId, count });
}
fs.writeFileSync(ROOT + '/hbm_work/ports/small_families_1081.json', JSON.stringify({ written, total: Object.keys(recipes).length, skipped, checks: manifest }, null, 2) + '\n');
console.log(`1081 written=${written}, unchanged=${unchanged}, skipped=${skipped.length}`);
for (const [w, msg] of skipped) console.log('  SKIP', w, '-', msg);
