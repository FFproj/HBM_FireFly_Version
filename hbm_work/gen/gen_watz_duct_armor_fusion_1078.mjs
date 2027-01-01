// 1078 WATZ / 流体管道 / 护甲服饰 / 聚变 配方转换（CE 口径；1076 已做的 watz_cooler/red_cable_classic 跳过；fusion_core 无主配方跳过）
// 用法：node hbm_work/gen/gen_watz_duct_armor_fusion_1078.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const ASSETS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets';
const DATA = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data';

const CLS = JSON.parse(fs.readFileSync(ROOT + '/hbm_work/ports/recipe_gaps_1074_classified.json', 'utf8'));
const DONE = new Set(['watz_cooler', 'red_cable_classic']); // 1076 已补
const SKIP = new Set(['fusion_core']); // CE 仅回收配方，无主配方
const groups = {
  watz: new Set(CLS.watz.ce.filter(x => !DONE.has(x) && !SKIP.has(x))),
  fluidDuct: new Set(CLS.fluidDuct.ce.filter(x => !DONE.has(x) && !SKIP.has(x))),
  armorClothes: new Set(CLS.armorClothes.ce.filter(x => !DONE.has(x) && !SKIP.has(x))),
  fusion: new Set(CLS.fusion.ce.filter(x => !DONE.has(x) && !SKIP.has(x))),
};
const ALL = new Set([...groups.watz, ...groups.fluidDuct, ...groups.armorClothes, ...groups.fusion]);
const categoryOf = w => groups.watz.has(w) ? 'watz' : groups.fluidDuct.has(w) ? 'duct' : groups.armorClothes.has(w) ? 'armor' : 'fusion';

// ---------- 工具函数 ----------
function modelExists(ns, name) { return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json')); }
function portItem(ceId) {
  if (typeof ceId !== 'string') throw new Error('portItem non-string ' + JSON.stringify(ceId));
  if (ceId.startsWith('minecraft:')) return ceId;
  const raw = ceId.replace(/^hbm:/, '');
  if (raw === 'red_wire_coated') return 'hbm1201machine:red_cable_classic';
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
  'forge:bolts/dura_steel': { item: 'hbm1201resource:bolt_dura' },
  'forge:pipes/dura_steel': { item: 'hbm1201resource:pipe_dura' },
  'forge:ingots/any_plastic': { item: 'hbm1201resource:ingot_pc' },
  'forge:ingots/any_rubber': { tag: 'forge:ingots/rubber' },
  'forge:plates_cast/any_resistant_alloy': { tag: 'forge:plates/cast_tcalloy' },
  'forge:wires_dense/red_copper': { item: 'hbm1201resource:wiring_red_copper' },
  'forge:wires/red_copper': { item: 'hbm1201resource:wiring_red_copper' },
  'forge:dyes': { item: 'minecraft:red_dye' },
  'forge:dusts/redstone': { item: 'minecraft:redstone' },
  'forge:plates_cast/copper': { tag: 'forge:plates/cast_copper' },
  'c:plates/copper': { tag: 'forge:plates/copper' },
  'c:plates/iron': { tag: 'forge:plates/iron' },
  'c:plates/aluminium': { tag: 'forge:plates/aluminium' },
  'c:plates/steel': { tag: 'forge:plates/steel' },
  'c:ingots/red_copper': { tag: 'forge:ingots/red_copper' },
  'c:ingots/graphite': { tag: 'forge:ingots/graphite' },
  'c:ingots/boron': { tag: 'forge:ingots/boron' },
  'c:ingots/zirconium': { tag: 'forge:ingots/zirconium' },
  'c:ingots/rubber': { tag: 'forge:ingots/rubber' },
  'c:plates_cast/any_resistant_alloy': { tag: 'forge:plates/cast_tcalloy' },
  'c:plates_cast/any_bismoid_bronze': { tag: 'forge:plates/cast_bbronze' },
  'c:plates_welded/any_resistant_alloy': { tag: 'forge:plates/welded_tcalloy' },
  'c:ingots/any_resistant_alloy': { tag: 'forge:ingots/tcalloy' },
  'c:ingots/any_hardplastic': { item: 'hbm1201resource:ingot_polymer' },
  'c:ingots/any_plastic': { item: 'hbm1201resource:ingot_pc' },
};
function portTag(ceTag) {
  const t = ceTag.startsWith('#') ? ceTag.slice(1) : ceTag;
  if (TAG_MAP[t]) return TAG_MAP[t];
  if (tagExists(t)) return { tag: t };
  if (t.startsWith('c:') && tagExists('forge:' + t.slice(2))) return { tag: 'forge:' + t.slice(2) };
  throw new Error('unmapped/missing tag: ' + ceTag);
}
function ingredientFrom(v) {
  if (typeof v === 'string') {
    if (v.startsWith('#')) return portTag(v);
    return { item: portItem(v) };
  }
  if (v.item) return { item: portItem(v.item) };
  if (v.tag) return portTag(v.tag);
  if (Array.isArray(v.items)) {
    if (v.items.length !== 1) throw new Error('multi items not supported: ' + JSON.stringify(v));
    return v.items[0].startsWith('#') ? portTag(v.items[0]) : { item: portItem(v.items[0]) };
  }
  throw new Error('unknown ingredient: ' + JSON.stringify(v));
}
function materialShape(material, shape) {
  const key = material + ':' + shape;
  const map = {
    'steel:castplate': { tag: 'forge:plates/cast_steel' },
    'copper:shell': { item: 'hbm1201resource:shell_copper' },
    'steel:pipe': { item: 'hbm1201resource:pipe_steel' },
    'copper:pipe': { item: 'hbm1201resource:pipe_copper' },
    'bscco:densewire': { tag: 'forge:wires/dense_bscco' },
    'copper:castplate': { tag: 'forge:plates/cast_copper' },
    'tungsten:weldedplate': { tag: 'forge:plates/welded_tungsten' },
    'copper:weldedplate': { tag: 'forge:plates/welded_copper' },
    'schrabidate:densewire': { tag: 'forge:wires/dense_schrabidate' },
  };
  if (!map[key]) throw new Error('unmapped material/shape: ' + key);
  return map[key];
}

// ---------- CE 索引 ----------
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
function outsOf(j) {
  const out = [];
  const add = v => {
    if (typeof v === 'string') { if (v.startsWith('hbm:')) out.push(v.slice(4)); return; }
    if (Array.isArray(v)) { v.forEach(add); return; }
    if (v && typeof v === 'object') for (const k of ['id', 'item']) if (typeof v[k] === 'string' && v[k].startsWith('hbm:')) out.push(v[k].slice(4));
  };
  for (const k of ['result', 'output', 'outputs', 'output_items', 'item_outputs']) if (j[k] != null) add(j[k]);
  return out;
}
const hits = {};
for (const r of all) for (const o of outsOf(r.j)) (hits[o] ||= []).push(r);

// ---------- 选择主配方 ----------
const PICK_FILE = { hev_battery: 'hev_battery.json' };
const PREF = j => j.type === 'minecraft:crafting_shaped' ? 0
  : j.type === 'minecraft:crafting_shapeless' ? 1
  : j.type === 'hbm:anvil_construction' ? 2
  : j.type === 'hbm:assembly_machine' ? 3
  : j.type === 'hbm:component_shaped' ? 4
  : j.type === 'hbm:component_shapeless' ? 5 : 6;
const chosen = {};
for (const w of ALL) {
  const cands = (hits[w] || []).filter(x => !x.file.includes('recycle'));
  if (!cands.length) throw new Error('no CE recipe for ' + w);
  if (PICK_FILE[w]) chosen[w] = cands.find(x => x.file === PICK_FILE[w]);
  else chosen[w] = cands.slice().sort((a, b) => PREF(a.j) - PREF(b.j) || a.file.localeCompare(b.file))[0];
  if (!chosen[w]) throw new Error('pick failed ' + w);
}

// ---------- 转换 ----------
const recipes = {};
const manual = new Set(['bj_plate_jetpack', 'jetpack_tank']);
function convert(r) {
  const j = r.j;
  if (j.type === 'minecraft:crafting_shaped') {
    const key = {};
    for (const [k, v] of Object.entries(j.key)) key[k] = ingredientFrom(v);
    const res = { item: portItem(j.result.item) };
    if (j.result.count && j.result.count !== 1) res.count = j.result.count;
    return { type: 'minecraft:crafting_shaped', pattern: j.pattern, key, result: res };
  }
  if (j.type === 'minecraft:crafting_shapeless') {
    const ingredients = j.ingredients.map(ingredientFrom);
    const res = { item: portItem(j.result.item) };
    if (j.result.count && j.result.count !== 1) res.count = j.result.count;
    return { type: 'minecraft:crafting_shapeless', ingredients, result: res };
  }
  if (j.type === 'hbm:anvil_construction') {
    const inputs = (j.inputs || []).map(x => {
      const ing = typeof x === 'string' ? ingredientFrom(x) : ingredientFrom(x.ingredient);
      const count = typeof x === 'object' && x.count ? x.count : 1;
      return { ingredient: ing, count };
    });
    const outputs = (j.outputs || []).map(o => ({
      item: portItem(o.id), count: o.count ?? 1, chance: o.chance ?? 1.0,
    }));
    return { type: 'hbm1201machine:anvil_construction', tier: j.tier ?? 1, inputs, outputs };
  }
  if (j.type === 'hbm:assembly_machine') {
    const inputs = (j.input_items || []).map(x => {
      let ing;
      if (x.material && x.shape) ing = materialShape(x.material, x.shape);
      else if (x.ingredient) ing = ingredientFrom(x.ingredient);
      else throw new Error('assembly input unknown ' + JSON.stringify(x));
      return { ingredient: ing, count: x.count ?? 1 };
    });
    let result;
    const oi = j.output_items || [];
    if (oi.length !== 1) throw new Error('assembly output count != 1: ' + r.file);
    const o = oi[0];
    if (typeof o === 'string') result = { item: portItem(o), count: 1 };
    else result = { item: portItem(o.id), count: o.count ?? 1 };
    return {
      type: 'hbm1201machine:assembly_machine', inputs, result,
      duration: j.duration ?? 100, power: j.power ?? 100,
    };
  }
  throw new Error('convert unsupported ' + j.type + ' in ' + r.file);
}

for (const w of [...ALL].sort()) {
  const cat = categoryOf(w);
  let rel;
  if (manual.has(w)) {
    if (w === 'bj_plate_jetpack') {
      recipes['assembly_machines/ass_bj_plate_jetpack.json'] = {
        type: 'hbm1201machine:assembly_machine',
        inputs: [
          { ingredient: { item: 'hbm1201resource:plate_armor_lunar' }, count: 2 },
          { ingredient: { item: 'hbm1201resource:fins_quad_titanium' }, count: 1 },
          { ingredient: { item: 'hbm1201nuclear:bj_plate' }, count: 1 },
          { ingredient: { item: 'hbm1201machine:mp_thruster_10_xenon' }, count: 2 },
          { ingredient: { item: 'hbm1201resource:crystal_phosphorus' }, count: 1 },
        ],
        fluid_input: { fluid: 'hbm1201resource:xenon', amount: 1000 },
        result: { item: 'hbm1201nuclear:bj_plate_jetpack', count: 1 },
        duration: 100, power: 100,
      };
    } else {
      recipes['assembly_machines/ass_jetpack_tank.json'] = {
        type: 'hbm1201machine:assembly_machine',
        inputs: [
          { ingredient: { tag: 'forge:plates/steel' }, count: 2 },
          { ingredient: { tag: 'forge:bolts/steel' }, count: 2 },
        ],
        fluid_input: { fluid: 'hbm1201resource:kerosene', amount: 1000 },
        result: { item: 'hbm1201resource:jetpack_tank', count: 1 },
        duration: 100, power: 100,
      };
    }
    continue;
  }
  const conv = convert(chosen[w]);
  if (conv.type === 'hbm1201machine:anvil_construction') rel = 'anvil_construction/' + w + '.json';
  else if (conv.type === 'hbm1201machine:assembly_machine') rel = 'assembly_machines/ass_' + w + '.json';
  else if (cat === 'armor') rel = 'crafting_armor/' + w + '.json';
  else if (cat === 'duct') rel = 'crafting_deco/' + w + '.json';
  else if (cat === 'watz') rel = 'crafting_machines/' + w + '.json';
  else rel = 'crafting_machines/' + w + '.json';
  recipes[rel] = conv;
}

// ---------- 校验 ----------
function itemExists(id) {
  if (id.startsWith('minecraft:')) return true;
  const [ns, name] = id.split(':');
  return modelExists(ns, name);
}
function checkIng(where, ing) {
  if (ing.item && !itemExists(ing.item)) throw new Error(`${where}: missing item ${ing.item}`);
  if (ing.tag && !tagExists(ing.tag)) throw new Error(`${where}: missing tag ${ing.tag}`);
  if (!ing.item && !ing.tag) throw new Error(`${where}: empty ingredient`);
}
const fluidNames = new Set();
{
  const src = fs.readFileSync(ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/fluid/FluidData.java', 'utf8');
  for (const m of src.matchAll(/new FluidInfo\("([a-z0-9_]+)"/g)) fluidNames.add(m[1]);
}
for (const [rel, r] of Object.entries(recipes)) {
  if (r.type === 'minecraft:crafting_shaped') {
    for (const [k, ing] of Object.entries(r.key)) checkIng(`${rel} key ${k}`, ing);
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'minecraft:crafting_shapeless') {
    r.ingredients.forEach((ing, i) => checkIng(`${rel} ing ${i}`, ing));
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'hbm1201machine:anvil_construction') {
    r.inputs.forEach((x, i) => checkIng(`${rel} input ${i}`, x.ingredient));
    r.outputs.forEach((o, i) => { if (!itemExists(o.item)) throw new Error(`${rel}: missing output ${o.item}`); });
  } else if (r.type === 'hbm1201machine:assembly_machine') {
    r.inputs.forEach((x, i) => checkIng(`${rel} input ${i}`, x.ingredient));
    if (r.fluid_input && !fluidNames.has(r.fluid_input.fluid.split(':')[1])) throw new Error(`${rel}: missing fluid ${r.fluid_input.fluid}`);
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else throw new Error(`${rel}: unknown type ${r.type}`);
}

// ---------- 写入 ----------
let written = 0, unchanged = 0;
for (const [rel, r] of Object.entries(recipes)) {
  const p = path.join(OUT, rel);
  const next = JSON.stringify(r, null, 2) + '\n';
  if (fs.existsSync(p)) {
    const old = fs.readFileSync(p, 'utf8');
    if (old === next) { unchanged++; continue; }
    throw new Error('refusing to overwrite existing recipe: ' + rel);
  }
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, next);
  written++;
}
const manifest = [];
for (const [rel, r] of Object.entries(recipes)) {
  let itemId, count = 1;
  if (r.type === 'hbm1201machine:anvil_construction') { itemId = r.outputs[0].item; count = r.outputs[0].count ?? 1; }
  else { itemId = r.result.item; count = r.result.count ?? 1; }
  manifest.push({ id: 'hbm1201machine:' + rel.replace(/\.json$/, ''), item: itemId, count });
}
fs.writeFileSync(ROOT + '/hbm_work/ports/watz_duct_armor_fusion_1078.json', JSON.stringify({
  written, total: Object.keys(recipes).length, targets: ALL.size,
  skipped: [...SKIP], groups: Object.fromEntries(Object.entries(groups).map(([k, v]) => [k, v.size])),
  checks: manifest,
}, null, 2) + '\n');
console.log(`1078 written=${written}, unchanged=${unchanged}, total=${Object.keys(recipes).length}, targets=${ALL.size}`);
console.log('  groups', Object.fromEntries(Object.entries(groups).map(([k, v]) => [k, v.size])));
