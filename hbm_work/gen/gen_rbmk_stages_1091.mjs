// 1091: RBMK dynamic disassembly recipe files + SILEX per-stage pellet recipes (CE 255 rows,
// DRX excluded) + pellet tooltip lang keys + smoke assertions.
// Usage: node hbm_work/gen/gen_rbmk_stages_1091.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes/silex';
const ASSETS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets';
const DATA = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data';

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
const isUndefined = o => (typeof o.data === 'string' ? o.data === 'hbm:undefined'
  : o.data && o.data.id === 'hbm:undefined');

// --- SILEX staged pellet rows ---
let rows = 0, skippedDrx = 0, skippedUndefined = 0;
const writtenSilex = [];
for (const f of fs.readdirSync(CE).filter(f => f.startsWith('rbmk_pellet_') && f.endsWith('.json')).sort()) {
  const j = JSON.parse(fs.readFileSync(path.join(CE, f), 'utf8'));
  if (!j.input || !j.input.rbmk_pellet) continue;
  if (j.input.rbmk_pellet === 'hbm:rbmk_pellet_drx') { skippedDrx++; continue; }
  const rawOuts = j.outputs || [];
  if (!rawOuts.length || rawOuts.some(isUndefined)) { skippedUndefined++; continue; }
  const port = portItem(j.input.rbmk_pellet);
  const stage = j.input.stage;
  const suffix = port.replace(/^.*:/, '').replace(/^rbmk_pellet_/, '');
  const outputs = mergeOutputs(rawOuts.map(mapOutputEntry));
  const recipe = {
    type: 'hbm1201machine:silex',
    input: { item: port },
    pellet_stage: stage,
    fluid_produced: j.fluid_produced,
    fluid_consumed: j.fluid_consumed,
    laser: String(j.laser_strength || 'visible').toUpperCase(),
    outputs,
  };
  const rel = 'silex/pellet_' + suffix + (stage === 4 ? '' : '_s' + stage) + '.json';
  const p = path.join(OUT, rel);
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, JSON.stringify(recipe, null, 2) + '\n');
  writtenSilex.push(rel);
  rows++;
}

// --- RBMK disassembly recipe files (custom dynamic type) ---
const rodModels = fs.readdirSync(path.join(ASSETS, 'hbm1201machine/models/item'))
  .filter(f => f.startsWith('rbmk_fuel_') && f.endsWith('.json'))
  .map(f => f.slice(0, -5))
  .filter(id => id !== 'rbmk_fuel_empty' && id !== 'rbmk_fuel_test');
let rods = 0;
for (const rodId of rodModels.sort()) {
  const suffix = rodId.replace(/^rbmk_fuel_/, '');
  const pelletId = 'rbmk_pellet_' + suffix;
  if (!modelExists('hbm1201machine', pelletId)) throw new Error('no pellet for ' + rodId);
  const rel = 'crafting_rbmk/disassemble_' + suffix + '.json';
  const p = path.join(OUT, rel);
  fs.writeFileSync(p, JSON.stringify({
    type: 'hbm1201machine:rbmk_disassembly',
    rod: 'hbm1201machine:' + rodId,
  }, null, 2) + '\n');
  rods++;
}

// --- pellet tooltip lang keys ---
const langKeys = {
  'trait.rbmk.pellet.recycling': ['Recycling Material', '可回收材料'],
  'trait.rbmk.pellet.brandNew': ['Brand New', '全新'],
  'trait.rbmk.pellet.barelyDepleted': ['Barely Depleted', '几乎未消耗'],
  'trait.rbmk.pellet.moderatelyDepleted': ['Moderately Depleted', '中等消耗'],
  'trait.rbmk.pellet.highlyDepleted': ['Highly Depleted', '高度消耗'],
  'trait.rbmk.pellet.fullyDepleted': ['Fully Depleted', '完全消耗'],
  'trait.rbmk.pellet.xenon': ['Xenon-135 Poisoned', '氙-135 中毒'],
};
for (const [file, idx] of [['en_us.json', 0], ['zh_cn.json', 1]]) {
  const p = ASSETS + '/hbm1201machine/lang/' + file;
  const lang = JSON.parse(fs.readFileSync(p, 'utf8'));
  for (const [k, v] of Object.entries(langKeys)) lang[k] = v[idx];
  fs.writeFileSync(p, JSON.stringify(lang, null, 2) + '\n');
}

// --- smoke assertions (idempotent) ---
const smokePath = ROOT + '/hbm_work/gen/smoke_machine_crafting.sh';
let smoke = fs.readFileSync(smokePath, 'utf8');
const marker = '# 1091: RBMK dynamic disassembly + SILEX staged pellets.';
if (!smoke.includes(marker)) {
  const lines = ['', '', marker,
    'check_recipe "hbm1201machine:crafting_rbmk/disassemble_heu235" "hbm1201machine:rbmk_pellet_heu235" 8',
    'check_recipe_exists "hbm1201machine:silex/pellet_heu235"',
    'check_recipe_exists "hbm1201machine:silex/pellet_heu235_s0"',
    'check_recipe_exists "hbm1201machine:silex/pellet_heu235_s9"',
    'check_recipe_exists "hbm1201machine:silex/pellet_balefire_s0"',
    'check_recipe_exists "hbm1201machine:silex/pellet_balefire"',
  ];
  const anchor = 'if grep -qE "Failed to parse';
  if (!smoke.includes(anchor)) throw new Error('smoke anchor not found');
  smoke = smoke.replace(anchor, lines.join('\n') + '\n\n' + anchor);
  fs.writeFileSync(smokePath, smoke);
}

fs.writeFileSync(ROOT + '/hbm_work/ports/rbmk_stages_1091.json', JSON.stringify({
  silexRows: rows, skippedDrx, skippedUndefined, rods,
  silexFiles: writtenSilex.length,
}, null, 2) + '\n');
console.log(`1091 silexRows=${rows} skippedDrx=${skippedDrx} skippedUndefined=${skippedUndefined} rods=${rods} silexFiles=${writtenSilex.length}`);
