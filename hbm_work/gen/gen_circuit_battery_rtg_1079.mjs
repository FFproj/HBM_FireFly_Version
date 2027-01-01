// 1079 电路 4 + 电池 19 + RTG pellet 10 + watz_end/armor_table 2 = 35 配方
// 用法：node hbm_work/gen/gen_circuit_battery_rtg_1079.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const ASSETS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets';
const DATA = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data';

const TARGETS = [
  // circuits (4; star-piece family skipped: missing 23 scrap_plastic_* inputs)
  'circuit_capacitor_tantalium', 'circuit_controller_chassis', 'circuit_numitron', 'circuit_vacuum_tube',
  // batteries (19)
  'battery_lead', 'battery_potato', 'battery_potatos', 'battery_quantum', 'battery_redstone',
  'battery_sc_am241', 'battery_sc_au198', 'battery_sc_co60', 'battery_sc_empty', 'battery_sc_pb209',
  'battery_sc_po210', 'battery_sc_pu238', 'battery_sc_ra226', 'battery_sc_tc99', 'battery_sc_waste',
  'battery_schrabidium', 'battery_sodium', 'battery_spark', 'battery_trixite',
  // RTG pellets (10)
  'pellet_rtg', 'pellet_rtg_actinium', 'pellet_rtg_americium', 'pellet_rtg_cobalt', 'pellet_rtg_gold',
  'pellet_rtg_lead', 'pellet_rtg_polonium', 'pellet_rtg_radium', 'pellet_rtg_strontium', 'pellet_rtg_weak',
];

function modelExists(ns, name) { return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json')); }
function portItem(ceId) {
  if (typeof ceId !== 'string') throw new Error('portItem non-string ' + JSON.stringify(ceId));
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
  'forge:billets/am241': { item: 'hbm1201resource:billet_am241' },
  'forge:billets/au198': { item: 'hbm1201resource:billet_au198' },
  'forge:billets/co60': { item: 'hbm1201resource:billet_co60' },
  'forge:billets/pb209': { item: 'hbm1201resource:billet_pb209' },
  'forge:billets/polonium': { item: 'hbm1201resource:billet_polonium' },
  'forge:billets/pu238': { item: 'hbm1201resource:billet_pu238' },
  'forge:billets/ra226': { item: 'hbm1201resource:billet_ra226' },
  'forge:billets/technetium': { item: 'hbm1201resource:billet_technetium' },
  'forge:wires_dense/magnetized_tungsten': { tag: 'forge:wires/dense_magtung' },
  'forge:plates_cast/saturnite': { tag: 'forge:plates/cast_saturn' },
  'forge:storage_blocks/redstone': { item: 'minecraft:redstone_block' },
  'forge:glass_panes': { item: 'minecraft:glass_pane' },
  'forge:ingots/any_plastic': { item: 'hbm1201resource:ingot_pc' },
  'forge:ingots/any_hardplastic': { item: 'hbm1201resource:ingot_polymer' },
  'forge:plates_cast/any_bismoid_bronze': { tag: 'forge:plates/cast_bbronze' },
  'forge:dusts/redstone': { item: 'minecraft:redstone' },
  'c:plates_cast/any_bismoid_bronze': { tag: 'forge:plates/cast_bbronze' },
  'c:plates/steel': { tag: 'forge:plates/steel' },
  'c:ingots/lead': { tag: 'forge:ingots/lead' },
  'c:dusts/schrabidium': { tag: 'forge:dusts/schrabidium' },
  'c:dusts/sodium': { tag: 'forge:dusts/sodium' },
  'c:dusts/iron': { tag: 'forge:dusts/iron' },
  'c:plates/copper': { tag: 'forge:plates/copper' },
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
  if (typeof v === 'string') return v.startsWith('#') ? portTag(v) : { item: portItem(v) };
  if (v.item) return { item: portItem(v.item) };
  if (v.tag) return portTag(v.tag);
  if (Array.isArray(v.items)) {
    if (v.items.length !== 1) throw new Error('multi items unsupported');
    return v.items[0].startsWith('#') ? portTag(v.items[0]) : { item: portItem(v.items[0]) };
  }
  throw new Error('unknown ingredient: ' + JSON.stringify(v));
}
const MATERIAL = {
  'bscco:densewire': { tag: 'forge:wires/dense_bscco' },
};
function materialShape(material, shape) {
  const k = material + ':' + shape;
  if (!MATERIAL[k]) throw new Error('unmapped material/shape ' + k);
  return MATERIAL[k];
}
function fluidId(ceFluid) {
  if (typeof ceFluid !== 'string') throw new Error('bad fluid ' + JSON.stringify(ceFluid));
  if (ceFluid === 'water') return 'minecraft:water';
  if (ceFluid.startsWith('minecraft:')) return ceFluid;
  return 'hbm1201resource:' + ceFluid.replace(/^hbm:/, '');
}

// ---------- CE index ----------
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
const PREF = j => j.type === 'minecraft:crafting_shaped' ? 0
  : j.type === 'minecraft:crafting_shapeless' ? 1
  : j.type === 'hbm:chemical_plant' ? 2
  : j.type === 'hbm:crystallizer' ? 3 : 4;

const recipes = {};
const manual = new Set(['watz_end', 'armor_table']);

for (const w of TARGETS) {
  const cands = (hits[w] || []).filter(x => !x.file.includes('recycle'));
  if (!cands.length) throw new Error('no CE recipe for ' + w);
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
  } else if (j.type === 'hbm:chemical_plant') {
    const item_inputs = (j.input_items || []).map(x => {
      let ing;
      if (x.material && x.shape) ing = materialShape(x.material, x.shape);
      else if (x.ingredient) ing = ingredientFrom(x.ingredient);
      else throw new Error('chem input unknown ' + JSON.stringify(x));
      return { ingredient: ing, count: x.count ?? 1 };
    });
    const fluid_inputs = (j.input_fluids || []).map(f => ({ fluid: fluidId(f.type), amount: f.amount }));
    const item_outputs = (j.output_items || []).map(o => {
      const s = typeof o === 'string' ? o : o.id;
      return { item: portItem(s), count: typeof o === 'object' && o.count ? o.count : 1 };
    });
    const fluid_outputs = (j.output_fluids || []).map(f => ({ fluid: fluidId(f.type), amount: f.amount }));
    out = {
      type: 'hbm1201machine:chemical_plant',
      duration: j.duration ?? 100,
      power: j.power ?? 100,
      item_inputs, fluid_inputs, item_outputs, fluid_outputs,
    };
    rel = 'chemical_plant/chemplant_' + w + '.json';
  } else throw new Error('unsupported type ' + j.type + ' for ' + w);
  recipes[rel] = out;
}

recipes['assembly_machines/ass_watz_end.json'] = {
  type: 'hbm1201machine:assembly_machine',
  inputs: [
    { ingredient: { tag: 'forge:plates/welded_tcalloy' }, count: 1 },
    { ingredient: { tag: 'forge:ingots/boron' }, count: 3 },
    { ingredient: { tag: 'forge:plates/welded_steel' }, count: 2 },
  ],
  result: { item: 'hbm1201machine:watz_end', count: 3 },
  duration: 100, power: 100,
};
recipes['crafting_armor/armor_table.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['PPP', 'TCT', 'TST'],
  key: {
    P: { tag: 'forge:plates/steel' },
    T: { tag: 'forge:ingots/tungsten' },
    C: { item: 'minecraft:crafting_table' },
    S: { tag: 'forge:storage_blocks/steel' },
  },
  result: { item: 'hbm1201nuclear:armor_table', count: 1 },
};

// ---------- validate ----------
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
const PORT_FLUID = p => p.startsWith('minecraft:') ? p : p;
for (const [rel, r] of Object.entries(recipes)) {
  if (r.type === 'minecraft:crafting_shaped') {
    for (const [k, ing] of Object.entries(r.key)) checkIng(`${rel} key ${k}`, ing);
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'minecraft:crafting_shapeless') {
    r.ingredients.forEach((ing, i) => checkIng(`${rel} ing ${i}`, ing));
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'hbm1201machine:assembly_machine') {
    r.inputs.forEach((x, i) => checkIng(`${rel} input ${i}`, x.ingredient));
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'hbm1201machine:chemical_plant') {
    r.item_inputs.forEach((x, i) => checkIng(`${rel} input ${i}`, x.ingredient));
    for (const f of [...r.fluid_inputs, ...r.fluid_outputs]) {
      if (f.fluid.startsWith('minecraft:')) continue;
      const name = f.fluid.split(':')[1];
      if (!fluidNames.has(name)) throw new Error(`${rel}: missing fluid ${f.fluid}`);
    }
    for (const o of r.item_outputs) if (!itemExists(o.item)) throw new Error(`${rel}: missing output ${o.item}`);
  } else throw new Error(`${rel}: unknown type`);
}

// ---------- write ----------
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
  if (r.type === 'hbm1201machine:chemical_plant') { itemId = r.item_outputs[0].item; count = r.item_outputs[0].count; }
  else { itemId = r.result.item; count = r.result.count ?? 1; }
  manifest.push({ id: 'hbm1201machine:' + rel.replace(/\.json$/, ''), item: itemId, count });
}
fs.writeFileSync(ROOT + '/hbm_work/ports/circuit_battery_rtg_1079.json', JSON.stringify({
  written, total: Object.keys(recipes).length, checks: manifest,
}, null, 2) + '\n');
console.log(`1079 written=${written}, unchanged=${unchanged}, total=${Object.keys(recipes).length}`);
