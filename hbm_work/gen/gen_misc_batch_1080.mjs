// 1080 玻璃熔炉 4 + 棒 24 + 化学染料 10 + 电容 5 + 激光晶体 4 + 钻头 5 + 尾翼 5 = 57
// 用法：node hbm_work/gen/gen_misc_batch_1080.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const ASSETS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets';
const DATA = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data';

const GLASS = ['glass_boron', 'glass_lead', 'glass_polonium', 'glass_uranium'];
const RODS = [
  'rod_co', 'rod_dual_co', 'rod_dual_lead', 'rod_dual_lithium', 'rod_dual_ra226',
  'rod_dual_th232', 'rod_dual_u235', 'rod_dual_u238', 'rod_dual_uranium', 'rod_lead',
  'rod_lithium', 'rod_quad_co', 'rod_quad_lead', 'rod_quad_lithium', 'rod_quad_ra226',
  'rod_quad_th232', 'rod_quad_u235', 'rod_quad_u238', 'rod_quad_uranium', 'rod_ra226',
  'rod_th232', 'rod_u235', 'rod_u238', 'rod_uranium',
];
const DYES = ['chemical_dye_brown', 'chemical_dye_cyan', 'chemical_dye_gray', 'chemical_dye_lightblue',
  'chemical_dye_lime', 'chemical_dye_magenta', 'chemical_dye_orange', 'chemical_dye_pink',
  'chemical_dye_purple', 'chemical_dye_silver'];
const CAPS = ['capacitor_bismuth', 'capacitor_copper', 'capacitor_gold', 'capacitor_niobium', 'capacitor_tantalum'];
const LASERS = ['laser_crystal_bismuth', 'laser_crystal_cmb', 'laser_crystal_co2', 'laser_crystal_dnt'];
const DRILLBITS = ['drillbit_desh_diamond', 'drillbit_ferro_diamond', 'drillbit_hss_diamond',
  'drillbit_steel_diamond', 'drillbit_tcalloy_diamond'];
const FINS = ['fins_big_steel', 'fins_flat', 'fins_quad_titanium', 'fins_small_steel', 'fins_tri_steel'];
const TARGETS = new Set([...GLASS, ...RODS, ...DYES, ...CAPS, ...LASERS, ...DRILLBITS, ...FINS]);

function modelExists(ns, name) { return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json')); }
function portItem(ceId) {
  if (typeof ceId !== 'string') throw new Error('portItem non-string ' + JSON.stringify(ceId));
  if (ceId.startsWith('minecraft:')) return ceId;
  const raw = ceId.replace(/^hbm:/, '');
  if (RODS.includes(raw)) return 'hbm1201machine:' + raw;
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
  'forge:billets/cobalt': { item: 'hbm1201resource:billet_cobalt' },
  'forge:billets/ra226': { item: 'hbm1201resource:billet_ra226' },
  'forge:billets/thorium': { item: 'hbm1201resource:billet_thorium' },
  'forge:billets/u235': { item: 'hbm1201resource:billet_u235' },
  'forge:billets/u238': { item: 'hbm1201resource:billet_u238' },
  'forge:billets/uranium': { item: 'hbm1201resource:billet_uranium' },
  'forge:billets/neptunium': { item: 'hbm1201resource:billet_neptunium' },
  'forge:ingots/lithium': { item: 'hbm1201resource:lithium' },
  'c:dusts/diamond': { tag: 'forge:dusts/diamond' },
  'c:ingots/any_hardplastic': { item: 'hbm1201resource:ingot_polymer' },
  'c:ingots/any_plastic': { item: 'hbm1201resource:ingot_pc' },
  'c:ingots/bismuth': { tag: 'forge:ingots/bismuth' },
  'c:plates/steel': { tag: 'forge:plates/steel' },
  'c:ingots/tantalium': { tag: 'forge:ingots/tantalium' },
  'c:ingots/niobium': { tag: 'forge:ingots/niobium' },
  'c:ingots/desh': { tag: 'forge:ingots/desh' },
  'c:ingots/combine_steel': { tag: 'forge:ingots/combine_steel' },
  'c:ingots/schrabidate': { tag: 'forge:ingots/schrabidate' },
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
  'gold:densewire': { tag: 'forge:wires/dense_gold' },
  'niobium:densewire': { tag: 'forge:wires/dense_niobium' },
};
function materialShape(material, shape) {
  const k = material + ':' + shape;
  if (!MATERIAL[k]) throw new Error('unmapped material/shape ' + k);
  return MATERIAL[k];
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
  : j.type === 'minecraft:smelting' ? 2
  : j.type === 'hbm:assembly_machine' ? 3 : 4;

const recipes = {};

// 玻璃 4（旧 sand_mix_* 扁平物品 -> 熔炉）
for (const g of GLASS) {
  const ce = 'hbm:' + g.replace('glass_', 'sand_');
  const mat = { boron: 'boron', lead: 'lead', polonium: 'polonium', uranium: 'uranium' }[g.replace('glass_', '')];
  recipes['crafting_deco/' + g + '.json'] = {
    type: 'minecraft:smelting',
    ingredient: { item: 'hbm1201resource:sand_mix_' + mat },
    result: portItem('hbm:' + g),
    experience: 0.25,
    cookingtime: 200,
  };
}

// 激光晶体：cmb/co2 为 component_shaped + 流体，改装配机
recipes['assembly_machines/ass_laser_crystal_cmb.json'] = {
  type: 'hbm1201machine:assembly_machine',
  inputs: [
    { ingredient: { item: 'hbm1201machine:glass_quartz' }, count: 4 },
    { ingredient: { tag: 'forge:ingots/combine_steel' }, count: 2 },
    { ingredient: { tag: 'forge:ingots/schrabidate' }, count: 2 },
  ],
  fluid_input: { fluid: 'hbm1201resource:aschrab', amount: 1000 },
  result: { item: portItem('hbm:laser_crystal_cmb'), count: 1 },
  duration: 100, power: 100,
};
recipes['assembly_machines/ass_laser_crystal_co2.json'] = {
  type: 'hbm1201machine:assembly_machine',
  inputs: [
    { ingredient: { item: 'hbm1201machine:glass_quartz' }, count: 4 },
    { ingredient: { tag: 'forge:ingots/desh' }, count: 2 },
    { ingredient: { tag: 'forge:ingots/niobium' }, count: 2 },
  ],
  fluid_input: { fluid: 'hbm1201resource:carbondioxide', amount: 1000 },
  result: { item: portItem('hbm:laser_crystal_co2'), count: 1 },
  duration: 100, power: 100,
};
const MANUAL = new Set(['laser_crystal_cmb', 'laser_crystal_co2']);

// 其余 CE 目标自动转换
for (const w of TARGETS) {
  if (GLASS.includes(w) || MANUAL.has(w)) continue;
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
  } else if (j.type === 'hbm:assembly_machine') {
    const inputs = (j.input_items || []).map(x => {
      let ing;
      if (x.material && x.shape) ing = materialShape(x.material, x.shape);
      else if (x.ingredient) ing = ingredientFrom(x.ingredient);
      else throw new Error('assembly input unknown ' + JSON.stringify(x));
      return { ingredient: ing, count: x.count ?? 1 };
    });
    const oi = j.output_items || [];
    if (oi.length !== 1) throw new Error('assembly output != 1 ' + w);
    const o = oi[0];
    const res = typeof o === 'string' ? { item: portItem(o), count: 1 } : { item: portItem(o.id), count: o.count ?? 1 };
    out = { type: 'hbm1201machine:assembly_machine', inputs, result: res, duration: j.duration ?? 100, power: j.power ?? 100 };
    rel = 'assembly_machines/ass_' + w + '.json';
  } else throw new Error('unsupported type ' + j.type + ' for ' + w);
  recipes[rel] = out;
}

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
for (const [rel, r] of Object.entries(recipes)) {
  if (r.type === 'minecraft:crafting_shaped') {
    for (const [k, ing] of Object.entries(r.key)) checkIng(`${rel} key ${k}`, ing);
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'minecraft:crafting_shapeless') {
    r.ingredients.forEach((ing, i) => checkIng(`${rel} ing ${i}`, ing));
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'minecraft:smelting') {
    checkIng(`${rel} ingredient`, r.ingredient);
    if (!itemExists(r.result)) throw new Error(`${rel}: missing result ${r.result}`);
  } else if (r.type === 'hbm1201machine:assembly_machine') {
    r.inputs.forEach((x, i) => checkIng(`${rel} input ${i}`, x.ingredient));
    if (r.fluid_input) {
      const name = r.fluid_input.fluid.split(':')[1];
      if (!fluidNames.has(name)) throw new Error(`${rel}: missing fluid ${r.fluid_input.fluid}`);
    }
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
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
  if (r.type === 'minecraft:smelting') itemId = r.result;
  else { itemId = r.result.item; count = r.result.count ?? 1; }
  manifest.push({ id: 'hbm1201machine:' + rel.replace(/\.json$/, ''), item: itemId, count });
}
fs.writeFileSync(ROOT + '/hbm_work/ports/misc_batch_1080.json', JSON.stringify({
  written, total: Object.keys(recipes).length, checks: manifest,
}, null, 2) + '\n');
console.log(`1080 written=${written}, unchanged=${unchanged}, total=${Object.keys(recipes).length}`);
