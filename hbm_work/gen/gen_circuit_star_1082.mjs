// 1082 23 个 scrap_plastic_* 物品资产/语言 + 23 结晶器配方 + 5 circuit_star 工作台配方
// 用法：node hbm_work/gen/gen_circuit_star_1082.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const ASSETS = RES + '/assets/hbm1201resource';
const RECIPES = RES + '/data/hbm1201machine/recipes';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes';

const TYPES = ['board_blank', 'board_converter', 'board_transistor', 'bridge_bios', 'bridge_bus',
  'bridge_chipset', 'bridge_cmos', 'bridge_io', 'bridge_north', 'bridge_south', 'card_board',
  'card_processor', 'cpu_cache', 'cpu_clock', 'cpu_ext', 'cpu_logic', 'cpu_register', 'cpu_socket',
  'mem_16k_a', 'mem_16k_b', 'mem_16k_c', 'mem_16k_d', 'mem_socket'];

// 1) assets: models + lang
fs.mkdirSync(ASSETS + '/models/item', { recursive: true });
const enPath = ASSETS + '/lang/en_us.json';
const zhPath = ASSETS + '/lang/zh_cn.json';
const en = JSON.parse(fs.readFileSync(enPath, 'utf8'));
const zh = JSON.parse(fs.readFileSync(zhPath, 'utf8'));
let modelsWritten = 0, langAdded = 0;
for (const t of TYPES) {
  const id = 'scrap_plastic_' + t;
  const mp = ASSETS + '/models/item/' + id + '.json';
  const model = { parent: 'minecraft:item/generated', textures: { layer0: 'hbm1201resource:item/scrap_plastic' } };
  if (!fs.existsSync(mp)) { fs.writeFileSync(mp, JSON.stringify(model, null, 2) + '\n'); modelsWritten++; }
  const key = 'item.hbm1201resource.' + id;
  const label = t.split('_').map(x => x.charAt(0).toUpperCase() + x.slice(1)).join(' ');
  const enName = 'Plastic Scraps (' + label + ')';
  const zhName = '塑料废料（' + label + '）';
  if (!(key in en) || en[key] !== enName) { en[key] = enName; langAdded++; }
  if (!(key in zh) || zh[key] !== zhName) { zh[key] = zhName; }
}
fs.writeFileSync(enPath, JSON.stringify(en, null, 2) + '\n');
fs.writeFileSync(zhPath, JSON.stringify(zh, null, 2) + '\n');

// 2) recipes
function modelExists(ns, name) { return fs.existsSync(path.join(RES, 'assets', ns, 'models/item', name + '.json')); }
function portItem(ceId) {
  if (ceId.startsWith('minecraft:')) return ceId;
  const raw = ceId.replace(/^hbm:/, '');
  const found = ['hbm1201machine', 'hbm1201resource', 'hbm1201nuclear']
    .filter(ns => modelExists(ns, raw)).map(ns => ns + ':' + raw);
  if (found.length !== 1) throw new Error(`portItem ${ceId}: ${found.join(',') || 'none'}`);
  return found[0];
}

const recipes = {};
// crystallizer: CE scrap_plastic_<type>_peroxide -> circuit_star_piece_<type>
for (const t of TYPES) {
  const ceFile = CE + '/crystallizer/scrap_plastic_' + t + '_peroxide.json';
  if (!fs.existsSync(ceFile)) throw new Error('missing CE crystallizer ' + ceFile);
  const ce = JSON.parse(fs.readFileSync(ceFile, 'utf8'));
  const scrapInput = ce.input.ingredient; // hbm:scrap_plastic_<type>
  const out = ce.output; // hbm:circuit_star_piece_<type>
  const acid = ce.acid || {};
  const fluidName = String(acid.type || 'hbm:peroxide').replace(/^hbm:/, '');
  recipes['crystallizer/scrap_plastic_' + t + '_peroxide.json'] = {
    type: 'hbm1201machine:crystallizer',
    input: { item: portItem(scrapInput) },
    fluid: { id: fluidName, amount: acid.amount ?? 500 },
    result: { item: portItem(out), count: 1 },
    duration: ce.duration ?? 600,
  };
}
// crafting: circuit_star components + circuit_star
for (const name of ['circuit_star_component_card', 'circuit_star_component_chipset',
  'circuit_star_component_cpu', 'circuit_star_component_ram', 'circuit_star']) {
  const ce = JSON.parse(fs.readFileSync(CE + '/' + name + '.json', 'utf8'));
  if (ce.type !== 'minecraft:crafting_shapeless') throw new Error('unexpected type for ' + name);
  const ingredients = ce.ingredients.map(x => {
    if (x.item) return { item: portItem(x.item) };
    if (x.tag) return { tag: x.tag.replace(/^c:/, 'forge:') };
    throw new Error('unexpected ingredient ' + JSON.stringify(x));
  });
  recipes['crafting_materials/' + name + '.json'] = {
    type: 'minecraft:crafting_shapeless',
    ingredients,
    result: { item: portItem(ce.result.item), count: ce.result.count ?? 1 },
  };
}

// 3) validate
function itemExists(id) { if (id.startsWith('minecraft:')) return true; const [ns, n] = id.split(':'); return modelExists(ns, n); }
for (const [rel, r] of Object.entries(recipes)) {
  if (r.type === 'hbm1201machine:crystallizer') {
    if (!itemExists(r.input.item)) throw new Error(rel + ': missing input ' + r.input.item);
    if (!itemExists(r.result.item)) throw new Error(rel + ': missing result ' + r.result.item);
  } else if (r.type === 'minecraft:crafting_shapeless') {
    for (const ing of r.ingredients) {
      if (ing.item && !itemExists(ing.item)) throw new Error(rel + ': missing ingredient ' + ing.item);
      if (ing.tag) throw new Error(rel + ': unexpected tag ' + ing.tag);
    }
    if (!itemExists(r.result.item)) throw new Error(rel + ': missing result ' + r.result.item);
  }
}

// 4) write
let written = 0, unchanged = 0;
for (const [rel, r] of Object.entries(recipes)) {
  const p = path.join(RECIPES, rel);
  const next = JSON.stringify(r, null, 2) + '\n';
  if (fs.existsSync(p)) {
    if (fs.readFileSync(p, 'utf8') === next) { unchanged++; continue; }
    throw new Error('refusing to overwrite ' + rel);
  }
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, next);
  written++;
}
const manifest = Object.entries(recipes).map(([rel, r]) => ({
  id: 'hbm1201machine:' + rel.replace(/\.json$/, ''),
  item: r.result.item,
  count: r.result.count ?? 1,
}));
fs.writeFileSync(ROOT + '/hbm_work/ports/circuit_star_1082.json', JSON.stringify({
  written, unchanged, modelsWritten, langAdded, checks: manifest,
}, null, 2) + '\n');
console.log(`1082 modelsWritten=${modelsWritten}, langAdded=${langAdded}, recipesWritten=${written}, unchanged=${unchanged}, totalRecipes=${manifest.length}`);
