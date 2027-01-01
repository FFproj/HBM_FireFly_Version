// 1077 工具 13 条 + SILEX（CE 301→端口 38 新）+ RBMK 燃料棒拆解 32 条
// 用法：node hbm_work/gen/gen_tools_silex_recipes_1077.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes/silex';
const ASSETS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets';
const DATA = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data';

const item = id => ({ item: id });
const tag = name => ({ tag: name });
const recipes = {};

function modelExists(ns, name) {
  return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json'));
}
function portItem(ceId) {
  if (typeof ceId !== 'string') throw new Error('portItem non-string: ' + JSON.stringify(ceId));
  if (ceId.startsWith('minecraft:')) return ceId;
  const raw = ceId.replace(/^hbm:/, '');
  if (raw === 'falloutitem') return 'hbm1201nuclear:item_fallout';
  if (raw === 'rbmk_pellet_hep') return 'hbm1201machine:rbmk_pellet_hep239';
  if (raw === 'nugget_mercury_tiny') return 'hbm1201resource:nugget_mercury';
  const waste = raw.match(/^nuclear_waste_(long|short)(_depleted)?(_tiny)?(?:_|$)/);
  if (waste) {
    const name = 'nuclear_waste_' + waste[1] + (waste[2] || '') + (waste[3] || '');
    if (modelExists('hbm1201machine', name)) return 'hbm1201machine:' + name;
  }
  const found = ['hbm1201machine', 'hbm1201resource', 'hbm1201nuclear']
    .filter(ns => modelExists(ns, raw)).map(ns => ns + ':' + raw);
  if (found.length !== 1) throw new Error(`portItem ${ceId}: found ${found.join(',') || 'none'}`);
  return found[0];
}
function tagExists(name) {
  if (name.startsWith('c:')) return fs.existsSync(path.join(DATA, 'c/tags/items', name.slice(2) + '.json'));
  if (name.startsWith('forge:')) return fs.existsSync(path.join(DATA, 'forge/tags/items', name.slice(6) + '.json'));
  return false;
}

// ---------- A. 工具 13 条（CE 原配方） ----------
const tools = {
  mirror_tool: {
    type: 'minecraft:crafting_shaped',
    pattern: [' A ', ' IA', 'I  '],
    key: { A: tag('forge:ingots/aluminium'), I: item('minecraft:iron_ingot') },
    result: { item: 'hbm1201machine:mirror_tool' },
  },
  defuser_gold: {
    type: 'minecraft:crafting_shaped',
    pattern: ['GPG', 'PRP', 'GPG'],
    key: { G: item('minecraft:gunpowder'), P: tag('forge:plates/gold'), R: item('minecraft:music_disc_13') },
    result: { item: 'hbm1201nuclear:defuser_gold' },
  },
  detonator: {
    type: 'minecraft:crafting_shaped',
    pattern: ['C', 'S'],
    key: { C: item('hbm1201resource:circuit_basic'), S: tag('forge:plates/steel') },
    result: { item: 'hbm1201nuclear:detonator' },
  },
  detonator_deadman: {
    type: 'minecraft:crafting_shapeless',
    ingredients: [item('hbm1201nuclear:detonator'), item('hbm1201nuclear:defuser'), item('hbm1201resource:ducttape')],
    result: { item: 'hbm1201nuclear:detonator_deadman' },
  },
  detonator_de: {
    type: 'minecraft:crafting_shaped',
    pattern: ['T', 'D', 'T'],
    key: { T: item('minecraft:tnt'), D: item('hbm1201nuclear:detonator_deadman') },
    result: { item: 'hbm1201nuclear:detonator_de' },
  },
  detonator_laser: {
    type: 'minecraft:crafting_shapeless',
    ingredients: [item('hbm1201resource:rangefinder'), item('hbm1201resource:circuit_advanced'), tag('forge:ingots/rubber'), tag('forge:wires/dense_gold')],
    result: { item: 'hbm1201nuclear:detonator_laser' },
  },
  detonator_multi: {
    type: 'minecraft:crafting_shapeless',
    ingredients: [item('hbm1201nuclear:detonator'), item('hbm1201resource:circuit_advanced')],
    result: { item: 'hbm1201nuclear:detonator_multi' },
  },
  igniter: {
    type: 'minecraft:crafting_shaped',
    pattern: [' W', 'SC', 'CE'],
    key: { W: tag('forge:wires/schrabidium'), S: tag('forge:plates/steel'), C: item('hbm1201resource:circuit_advanced'), E: tag('forge:ingots/euphemium') },
    result: { item: 'hbm1201nuclear:igniter' },
  },
  power_net_tool: {
    type: 'minecraft:crafting_shaped',
    pattern: ['WRW', ' I ', ' B '],
    key: { W: item('hbm1201resource:wiring_red_copper'), R: item('minecraft:redstone'), I: item('minecraft:iron_ingot'), B: item('hbm1201resource:battery_lead') },
    result: { item: 'hbm1201resource:power_net_tool' },
  },
  screwdriver: {
    type: 'minecraft:crafting_shaped',
    pattern: ['  I', ' I ', 'S  '],
    key: { S: tag('forge:ingots/steel'), I: item('minecraft:iron_ingot') },
    result: { item: 'hbm1201resource:screwdriver' },
  },
  screwdriver_desh: {
    type: 'minecraft:crafting_shaped',
    pattern: ['  I', ' I ', 'S  '],
    key: { S: item('hbm1201resource:ingot_pc'), I: tag('forge:ingots/desh') },
    result: { item: 'hbm1201resource:screwdriver_desh' },
  },
  wrench: {
    type: 'minecraft:crafting_shaped',
    pattern: [' S ', ' IS', 'I  '],
    key: { S: tag('forge:ingots/steel'), I: item('minecraft:iron_ingot') },
    result: { item: 'hbm1201resource:wrench' },
  },
  wrench_flipped: {
    type: 'minecraft:crafting_shaped',
    pattern: ['S', 'D', 'W'],
    key: { S: item('minecraft:iron_sword'), D: item('hbm1201resource:ducttape'), W: item('hbm1201resource:wrench') },
    result: { item: 'hbm1201resource:wrench_flipped' },
  },
};
for (const [name, r] of Object.entries(tools)) recipes['crafting_tools/' + name + '.json'] = r;

// ---------- B. SILEX ----------
function readExistingSilexKeys() {
  const dir = path.join(OUT, 'silex');
  const keys = new Set();
  if (!fs.existsSync(dir)) return keys;
  for (const f of fs.readdirSync(dir)) {
    if (!f.endsWith('.json')) continue;
    const j = JSON.parse(fs.readFileSync(path.join(dir, f), 'utf8'));
    let key;
    if (j.input?.item) key = 'item:' + j.input.item;
    else if (j.input?.tag) key = 'tag:' + j.input.tag;
    else if (j.fluid_input) key = 'fluid:' + j.fluid_input;
    else key = 'other:' + JSON.stringify(j.input || null);
    keys.add(key);
  }
  return keys;
}
const existingSilexKeys = readExistingSilexKeys();

function mapOutputEntry(o) {
  let id, count = 1;
  if (typeof o.data === 'string') id = o.data;
  else if (o.data && typeof o.data === 'object') { id = o.data.id; count = o.data.count ?? 1; }
  else if (o.item) { id = o.item; count = o.count ?? 1; }
  else if (o.id) { id = o.id; count = o.count ?? 1; }
  else throw new Error('bad output: ' + JSON.stringify(o));
  return { item: portItem(id), count, weight: Math.max(1, o.weight ?? 1) };
}
function mergeOutputs(list) {
  const map = new Map();
  for (const o of list) {
    const k = o.item + '|' + o.count;
    const cur = map.get(k);
    if (cur) cur.weight += o.weight;
    else map.set(k, { ...o });
  }
  return [...map.values()].map(o => ({ item: o.item, count: o.count, weight: o.weight }));
}

const silexFiles = fs.readdirSync(CE).filter(f => f.endsWith('.json'));
const ceNonPellet = [];
const cePellets = new Map(); // ce pellet id -> {stage: {file, j}}
for (const f of silexFiles) {
  const j = JSON.parse(fs.readFileSync(path.join(CE, f), 'utf8'));
  const inp = j.input || {};
  if (inp.rbmk_pellet) {
    if (!cePellets.has(inp.rbmk_pellet)) cePellets.set(inp.rbmk_pellet, {});
    cePellets.get(inp.rbmk_pellet)[inp.stage] = { file: f, j };
  } else {
    ceNonPellet.push({ file: f, j });
  }
}

// 非 pellet：按端口 input 分组（核废料 24 条塌缩为 4 组，其余唯一）
const groups = new Map();
for (const { file, j } of ceNonPellet) {
  const inp = j.input || {};
  let key, inputJson;
  if (inp.fluid_icon) {
    const fluid = inp.fluid_icon.replace(/^hbm:/, '');
    key = 'fluid:' + fluid;
    inputJson = null;
  } else if (inp.ingredient) {
    if (inp.ingredient.startsWith('#')) {
      const t = inp.ingredient.slice(1);
      key = 'tag:' + t;
      inputJson = { tag: t };
    } else {
      const p = portItem(inp.ingredient);
      key = 'item:' + p;
      inputJson = { item: p };
    }
  } else throw new Error('unknown SILEX input in ' + file);
  if (!groups.has(key)) groups.set(key, { key, inputJson, files: [], items: [] });
  groups.get(key).files.push(file);
  groups.get(key).items.push({ file, j });
}

let silexWritten = 0, silexSkippedExisting = 0;
for (const [key, g] of groups) {
  if (existingSilexKeys.has(key)) { silexSkippedExisting += g.files.length; continue; }
  // 校验组内 fluid 一致；laser 取众数
  const fps = new Set(g.items.map(x => x.j.fluid_produced));
  const fcs = new Set(g.items.map(x => x.j.fluid_consumed));
  if (fps.size !== 1 || fcs.size !== 1) throw new Error('inconsistent fluid in group ' + key);
  const laserCounts = {};
  for (const { j } of g.items) {
    const ls = String(j.laser_strength || 'visible').toUpperCase();
    laserCounts[ls] = (laserCounts[ls] || 0) + 1;
  }
  const laser = Object.entries(laserCounts).sort((a, b) => b[1] - a[1])[0][0];
  const rawOuts = g.items.flatMap(x => (x.j.outputs || [])).filter(o => !(typeof o.data === 'string' ? o.data === 'hbm:undefined' : o.data && o.data.id === 'hbm:undefined'));
  if (!rawOuts.length) { console.log('skip no-output SILEX group', key); continue; }
  const outputs = mergeOutputs(rawOuts.map(mapOutputEntry));
  const recipe = {
    type: 'hbm1201machine:silex',
    ...(g.inputJson ? { input: g.inputJson } : { fluid_input: key.slice('fluid:'.length) }),
    fluid_produced: g.items[0].j.fluid_produced,
    fluid_consumed: g.items[0].j.fluid_consumed,
    laser,
    outputs,
  };
  // 文件名：核废料组用组名，其余沿用第一条 CE 文件名
  let fname;
  if (key.startsWith('item:hbm1201machine:nuclear_waste_')) fname = key.split(':')[2] + '.json';
  else fname = g.files[0].replace(/^minecraft_/, '');
  if (fname === 'ingot_am_mix.json') fname = 'am_mix.json';
  recipes['silex/' + fname] = recipe;
  silexWritten++;
}
// 手动保证核废料文件名无冲突（不同 key 已映射不同名）

// pellet：每个 CE 类型取 stage 4（完全消耗、非氙）；输出合并同物品
let pelletWritten = 0;
for (const [cePellet, stages] of cePellets) {
  const pick = stages[4] || stages[Object.keys(stages).sort((a, b) => Number(b) - Number(a))[0]];
  if (!pick) throw new Error('no pellet stage for ' + cePellet);
  const port = portItem(cePellet);
  const key = 'item:' + port;
  if (existingSilexKeys.has(key)) continue;
  const j = pick.j;
  const rawOuts = (j.outputs || []).filter(o => !(typeof o.data === 'string' ? o.data === 'hbm:undefined' : o.data && o.data.id === 'hbm:undefined'));
  if (!rawOuts.length) { console.log('skip no-output pellet', cePellet); continue; }
  const outputs = mergeOutputs(rawOuts.map(mapOutputEntry));
  const suffix = port.replace(/^.*:/, '').replace(/^rbmk_pellet_/, '');
  recipes['silex/pellet_' + suffix + '.json'] = {
    type: 'hbm1201machine:silex',
    input: { item: port },
    fluid_produced: j.fluid_produced,
    fluid_consumed: j.fluid_consumed,
    laser: String(j.laser_strength || 'visible').toUpperCase(),
    outputs,
  };
  pelletWritten++;
}

// ---------- C. RBMK 燃料棒拆解（端口近似：shapeless 1 棒 → 8 pellet） ----------
const rodModels = fs.readdirSync(path.join(ASSETS, 'hbm1201machine/models/item'))
  .filter(f => f.startsWith('rbmk_fuel_') && f.endsWith('.json'))
  .map(f => f.slice(0, -5))
  .filter(id => id !== 'rbmk_fuel_empty' && id !== 'rbmk_fuel_test');
let rbmkWritten = 0;
for (const rodId of rodModels.sort()) {
  const suffix = rodId.replace(/^rbmk_fuel_/, '');
  const pelletId = 'rbmk_pellet_' + suffix;
  if (!modelExists('hbm1201machine', pelletId)) throw new Error('no pellet for rod ' + rodId);
  recipes['crafting_rbmk/disassemble_' + suffix + '.json'] = {
    type: 'minecraft:crafting_shapeless',
    ingredients: [item('hbm1201machine:' + rodId)],
    result: { item: 'hbm1201machine:' + pelletId, count: 8 },
  };
  rbmkWritten++;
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
  } else if (r.type === 'hbm1201machine:silex') {
    if (r.input) checkIng(`${rel} input`, r.input);
    if (r.fluid_input && !fluidNames.has(r.fluid_input)) throw new Error(`${rel}: missing fluid ${r.fluid_input}`);
    if (!r.input && !r.fluid_input) throw new Error(`${rel}: no input`);
    for (const o of r.outputs) {
      if (!itemExists(o.item)) throw new Error(`${rel}: missing output ${o.item}`);
      if (!(o.count >= 1) || !(o.weight >= 1)) throw new Error(`${rel}: bad output ${JSON.stringify(o)}`);
    }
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
// 清单（供冒烟）
const manifest = [];
for (const [rel, r] of Object.entries(recipes)) {
  let itemId, count = 1;
  if (r.type === 'hbm1201machine:silex') continue; // SILEX result item is empty; existence check only
  itemId = r.result.item; count = r.result.count ?? 1;
  manifest.push({ id: 'hbm1201machine:' + rel.replace(/\.json$/, ''), item: itemId, count });
}
const silexManifest = Object.entries(recipes)
  .filter(([, r]) => r.type === 'hbm1201machine:silex')
  .map(([rel]) => 'hbm1201machine:' + rel.replace(/\.json$/, ''));
fs.writeFileSync(ROOT + '/hbm_work/ports/tools_silex_1077.json', JSON.stringify({
  written, tools: 13, silexNew: silexWritten + pelletWritten, silexNonPellet: silexWritten, silexPellet: pelletWritten,
  silexSkippedExisting: silexSkippedExisting, rbmkDisassemble: rbmkWritten,
  checks: manifest, silexChecks: silexManifest,
}, null, 2) + '\n');

console.log(`1077 written=${written}, unchanged=${unchanged}`);
console.log(`  tools=13, silex non-pellet=${silexWritten} (skipped existing ${silexSkippedExisting} CE files), pellet=${pelletWritten}, rbmk disassembly=${rbmkWritten}`);
