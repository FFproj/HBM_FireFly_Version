// 1076 装饰方块 CE 配方转换（1074 审计中 decorative CE 104 项，跳过缺失中间件的 5 项 + 遗留 ICF 1 项）
// 用法：node hbm_work/gen/gen_deco_recipes_1076.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const ASSETS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets';
const DATA = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data';

const DEC = JSON.parse(fs.readFileSync(ROOT + '/hbm_work/ports/recipe_gaps_1074_classified.json', 'utf8')).decorative.ce;
const SKIP = new Set([
  'glass_ash',        // 缺 hbm:ash_digamma（端口未注册）
  'glass_boron',      // 缺 hbm:sand_boron
  'glass_lead',       // 缺 hbm:sand_lead
  'glass_polonium',   // 缺 hbm:sand_polonium
  'glass_uranium',    // 缺 hbm:sand_uranium
  'struct_icf_core',  // ICF 遗留线，按 PWR/ICF/武器批次不做
]);

const PREF = j => j.type === 'minecraft:crafting_shaped' ? 0
  : j.type === 'minecraft:crafting_shapeless' ? 1
  : j.type === 'minecraft:smelting' ? 2
  : j.type === 'hbm:component_shaped' ? 3
  : j.type === 'hbm:component_shapeless' ? 4 : 5;

// ---------- CE 配方索引 ----------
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
const all = [];
walk(CE, all);
const outsOf = j => {
  const out = [];
  const add = v => {
    if (typeof v === 'string') { if (v.startsWith('hbm:')) out.push(v.slice(4)); return; }
    if (Array.isArray(v)) { v.forEach(add); return; }
    if (v && typeof v === 'object') {
      for (const k of ['id', 'item']) {
        if (typeof v[k] === 'string' && v[k].startsWith('hbm:')) out.push(v[k].slice(4));
      }
    }
  };
  for (const k of ['result', 'output', 'outputs', 'output_items']) if (j[k] != null) add(j[k]);
  return out;
};
const hits = {};
for (const r of all) for (const o of outsOf(r.j)) (hits[o] ||= []).push(r);

// ---------- 映射 ----------
function modelExists(ns, name) {
  return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json'));
}
function portItem(ceItem) {
  if (ceItem.startsWith('minecraft:')) return ceItem;
  if (!ceItem.startsWith('hbm:')) return ceItem;
  const name = ceItem.slice(4);
  const found = ['hbm1201machine', 'hbm1201resource', 'hbm1201nuclear']
    .filter(ns => modelExists(ns, name)).map(ns => ns + ':' + name);
  if (found.length !== 1) throw new Error(`portItem ${ceItem}: found ${found.join(',') || 'none'}`);
  return found[0];
}
const TAG_MAP = {
  'forge:storage_blocks/starmetal': { tag: 'forge:storage_blocks/star' },
  'forge:billets/u238': { item: 'hbm1201resource:billet_u238' },
  'forge:pipes/steel': { item: 'hbm1201resource:pipe_steel' },
  'forge:ingots/iron': { item: 'minecraft:iron_ingot' },
  'forge:glass_blocks': { item: 'minecraft:glass' },
  'forge:glass_panes': { item: 'minecraft:glass_pane' },
  'forge:dyes/red': { item: 'minecraft:red_dye' },
  'forge:dyes/white': { item: 'minecraft:white_dye' },
  'forge:dyes/yellow': { item: 'minecraft:yellow_dye' },
  'forge:dusts/red_phosphorus': { item: 'hbm1201resource:powder_phosphorus' },
  'forge:plates_cast/any_resistant_alloy': { tag: 'forge:plates/cast_tcalloy' },
  'hbm:steel_scaffolds': { item: 'hbm1201machine:steel_scaffold_steel' },
  'forge:concretes': { item: 'hbm1201resource:concrete' },
  'c:concretes': { item: 'hbm1201resource:concrete' },
  'c:plates_welded/any_resistant_alloy': { tag: 'forge:plates/welded_tcalloy' },
  'c:ingots/any_hardplastic': { item: 'hbm1201resource:ingot_polymer' },
  'c:plates/combine_steel': { tag: 'forge:plates/combine_steel' },
  'c:ingots/dineutronium': { tag: 'forge:ingots/dineutronium' },
  'c:ingots/magnetized_tungsten': { tag: 'forge:ingots/magnetized_tungsten' },
};
function tagExists(name) {
  if (name.startsWith('forge:')) return fs.existsSync(path.join(DATA, 'forge/tags/items', name.slice(6) + '.json'));
  if (name.startsWith('c:')) return fs.existsSync(path.join(DATA, 'c/tags/items', name.slice(2) + '.json'));
  return false;
}
function portTag(ceTag) {
  const t = ceTag.startsWith('#') ? ceTag.slice(1) : ceTag;
  if (TAG_MAP[t]) return TAG_MAP[t];
  if (tagExists(t)) return { tag: t };
  throw new Error('unmapped/missing tag: ' + ceTag);
}
function ingredientFrom(v) {
  if (v.item) return { item: portItem(v.item) };
  if (v.tag) return portTag(v.tag);
  if (Array.isArray(v.items)) {
    if (v.items.length !== 1) throw new Error('multi items ingredient not supported: ' + JSON.stringify(v));
    return v.items[0].startsWith('#') ? portTag(v.items[0]) : { item: portItem(v.items[0]) };
  }
  throw new Error('unknown ingredient: ' + JSON.stringify(v));
}

// ---------- 自动转换 ----------
function convertAuto(r) {
  const j = r.j;
  if (j.type === 'minecraft:crafting_shaped' || j.type === 'hbm:component_shaped') {
    const key = {};
    for (const [k, v] of Object.entries(j.key)) key[k] = ingredientFrom(v);
    const res = { item: portItem(j.result.item) };
    if (j.result.count && j.result.count !== 1) res.count = j.result.count;
    return { type: 'minecraft:crafting_shaped', pattern: j.pattern, key, result: res };
  }
  if (j.type === 'minecraft:crafting_shapeless' || j.type === 'hbm:component_shapeless') {
    const ingredients = j.ingredients.map(ingredientFrom);
    const res = { item: portItem(j.result.item) };
    if (j.result.count && j.result.count !== 1) res.count = j.result.count;
    return { type: 'minecraft:crafting_shapeless', ingredients, result: res };
  }
  if (j.type === 'minecraft:smelting') {
    return {
      type: 'minecraft:smelting',
      ingredient: ingredientFrom(j.ingredient),
      result: portItem(j.result),
      experience: j.experience,
      cookingtime: j.cookingtime,
    };
  }
  throw new Error('convertAuto unsupported type: ' + j.type);
}

// ---------- 手动转换（端口无 component_shaped / component_shapeless；统一用装配机/铁砧） ----------
const manual = {};
const assembly = (inputs, result, count, duration, power, fluid_input) => {
  const r = {
    type: 'hbm1201machine:assembly_machine',
    inputs,
    result: { item: result, count },
    duration,
    power,
  };
  if (fluid_input) r.fluid_input = fluid_input;
  return r;
};
const inp = (ingredient, count = 1) => ({ ingredient, count });

manual['crafting_deco/coil_tungsten.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['WWW', 'WIW', 'WWW'],
  key: { W: { tag: 'forge:wires/tungsten' }, I: { item: 'minecraft:iron_ingot' } },
  result: { item: 'hbm1201resource:coil_tungsten' },
};
manual['crafting_deco/circuit_capacitor.json'] = {
  type: 'minecraft:crafting_shaped',
  pattern: ['I', 'N', 'W'],
  key: {
    I: { item: 'hbm1201resource:plate_polymer' },
    N: { tag: 'forge:nuggets/niobium' },
    W: { tag: 'forge:wires/aluminium' },
  },
  result: { item: 'hbm1201resource:circuit_capacitor' },
};
manual['assembly_machines/ass_watz_cooler.json'] = assembly([
  inp({ tag: 'forge:plates/cast_steel' }, 2),
  inp({ tag: 'forge:plates/cast_copper' }, 4),
  inp({ tag: 'forge:ingots/rubber' }, 2),
], 'hbm1201machine:watz_cooler', 3, 200, 100);

// component_shaped 带液体的 barbed_wire_acid -> 装配机 + peroxide 1000 mB
manual['assembly_machines/ass_barbed_wire_acid.json'] = assembly(
  [inp({ item: 'hbm1201machine:barbed_wire' }, 8)],
  'hbm1201machine:barbed_wire_acid', 8, 100, 100,
  { fluid: 'hbm1201resource:peroxide', amount: 1000 });

// component_shapeless 带 TRITIUM 1000 mB 的氚灯 -> 装配机
manual['assembly_machines/ass_lamp_tritium_blue_off.json'] = assembly([
  inp({ item: 'minecraft:glass' }, 1),
  inp({ item: 'hbm1201resource:powder_phosphorus' }, 1),
  inp({ tag: 'forge:dusts/aluminium' }, 1),
], 'hbm1201machine:lamp_tritium_blue_off', 1, 100, 100,
  { fluid: 'hbm1201resource:tritium', amount: 1000 });
manual['assembly_machines/ass_lamp_tritium_green_off.json'] = assembly([
  inp({ item: 'minecraft:glass' }, 1),
  inp({ item: 'hbm1201resource:powder_phosphorus' }, 1),
  inp({ tag: 'forge:dusts/sulfur' }, 1),
], 'hbm1201machine:lamp_tritium_green_off', 1, 100, 100,
  { fluid: 'hbm1201resource:tritium', amount: 1000 });

// CE assembly_machine：cmb_brick / cmb_brick_reinforced / struct_torus_core
manual['assembly_machines/ass_cmb_brick.json'] = assembly([
  inp({ item: 'hbm1201resource:concrete' }, 4),
  inp({ tag: 'forge:plates/combine_steel' }, 4),
], 'hbm1201resource:cmb_brick', 8, 100, 100);
manual['assembly_machines/ass_cmb_brick_reinforced.json'] = assembly([
  inp({ tag: 'forge:ingots/magnetized_tungsten' }, 8),
  inp({ item: 'hbm1201machine:ducrete' }, 4),
  inp({ item: 'hbm1201resource:cmb_brick' }, 8),
], 'hbm1201resource:cmb_brick_reinforced', 8, 100, 100);
manual['assembly_machines/ass_struct_torus_core.json'] = assembly([
  inp({ tag: 'forge:plates/welded_tcalloy' }, 8),
  inp({ item: 'hbm1201resource:ingot_polymer' }, 32),
  inp({ item: 'hbm1201resource:circuit_bismoid' }, 8),
  inp({ item: 'hbm1201machine:drive_flash_particlesim' }, 4),
], 'hbm1201machine:struct_torus_core', 1, 600, 100);

// CE anvil_construction depth_dnt（tier 1916169 = murky anvil）
manual['anvil_construction/depth_dnt.json'] = {
  type: 'hbm1201machine:anvil_construction',
  tier: 1916169,
  inputs: [
    inp({ tag: 'forge:ingots/dineutronium' }, 4),
    inp({ item: 'hbm1201machine:depth_brick' }, 1),
  ],
  outputs: [{ item: 'hbm1201machine:depth_dnt', count: 1, chance: 1 }],
};

// ---------- 收集目标配方 ----------
const recipes = {}; // rel path -> json object

const MANUAL_TARGET = new Set([
  'barbed_wire_acid', 'cmb_brick', 'cmb_brick_reinforced', 'depth_dnt',
  'lamp_tritium_blue_off', 'lamp_tritium_green_off', 'struct_torus_core',
]);
const FILE_PICK = {
  brick_concrete: 'brick_concrete_2.json',
  brick_ducrete: 'brick_ducrete.json',
  steel_beam: 'steel_beam.json',
  steel_grate: 'steel_grate.json',
  glass_trinitite: 'glass_trinitite.json',
};

for (const w of DEC) {
  if (SKIP.has(w) || MANUAL_TARGET.has(w)) continue;
  const cands = (hits[w] || []).filter(x => !x.file.startsWith('anvil_construction/recycle'));
  if (FILE_PICK[w]) {
    const r = cands.find(x => x.file === FILE_PICK[w]);
    if (!r) throw new Error('pick missing for ' + w);
    recipes['crafting_deco/' + w + '.json'] = convertAuto(r);
  } else {
    if (!cands.length) throw new Error('no CE recipe for ' + w);
    const r = cands.slice().sort((a, b) => PREF(a.j) - PREF(b.j) || a.file.localeCompare(b.file))[0];
    recipes['crafting_deco/' + w + '.json'] = convertAuto(r);
  }
}
// glass_trinitite 第二条（waste_trinitite_red）
{
  const r = hits['glass_trinitite'].find(x => x.file === 'glass_trinitite_1.json');
  if (!r) throw new Error('glass_trinitite_1 missing');
  recipes['crafting_deco/glass_trinitite_from_red.json'] = convertAuto(r);
}

// 合并 manual 与 dependency
for (const [rel, j] of Object.entries(manual)) recipes[rel] = j;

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
    r.inputs.forEach((s, i) => checkIng(`${rel} input ${i}`, s.ingredient));
    if (r.fluid_input && r.fluid_input.fluid !== 'hbm1201resource:peroxide' && r.fluid_input.fluid !== 'hbm1201resource:tritium') {
      throw new Error(`${rel}: unexpected fluid ${r.fluid_input.fluid}`);
    }
    if (!itemExists(r.result.item)) throw new Error(`${rel}: missing result ${r.result.item}`);
  } else if (r.type === 'hbm1201machine:anvil_construction') {
    r.inputs.forEach((s, i) => checkIng(`${rel} input ${i}`, s.ingredient));
    r.outputs.forEach((o, i) => { if (!itemExists(o.item)) throw new Error(`${rel}: missing output ${o.item}`); });
  } else throw new Error(`${rel}: unknown type ${r.type}`);
}

// ---------- 写入（拒绝覆盖已有文件） ----------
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
console.log(`1076 decorative recipes: written=${written}, unchanged=${unchanged}, total=${Object.keys(recipes).length}`);
console.log(`  targets=${DEC.length}, skipped=${SKIP.size}, manual=${Object.keys(manual).length}`);
const missingTargets = DEC.filter(w => !SKIP.has(w) && !Object.values(recipes).some(r => (r.result?.item || (typeof r.result === 'string' ? r.result : ''))?.endsWith(':' + w)));
console.log('  targets without generated result:', missingTargets.join(', ') || 'none');

// manifest for smoke/logs
const manifest = [];
for (const [rel, r] of Object.entries(recipes)) {
  const id = 'hbm1201machine:' + rel.replace(/.json$/, '');
  let item, count = 1;
  if (r.type === 'minecraft:smelting') { item = r.result; }
  else if (r.type === 'hbm1201machine:anvil_construction') { item = r.outputs[0].item; count = r.outputs[0].count ?? 1; }
  else { item = r.result.item; count = r.result.count ?? 1; }
  manifest.push({ id, item, count });
}
fs.writeFileSync(ROOT + '/hbm_work/ports/deco_recipes_1076.json', JSON.stringify({ skipped: [...SKIP], recipes: manifest }, null, 2) + String.fromCharCode(10));
