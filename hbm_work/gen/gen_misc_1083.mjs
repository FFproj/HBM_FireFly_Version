// 1083 ball_dynamite/ballistite 2 物品 + 7 配方（dynamite/ballistite/cordite/presto triplet/植物 3 条）
// 用法：node hbm_work/gen/gen_misc_1083.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const ASSETS = RES + '/assets';
const RECIPES = RES + '/data/hbm1201machine/recipes';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes';
const OLD_TEX = ROOT + '/hbm_work/tmp/jar1027_cls/assets/hbm/textures/items';

function modelExists(ns, name) { return fs.existsSync(path.join(ASSETS, ns, 'models/item', name + '.json')); }
function portItem(ceId) {
  if (typeof ceId !== 'string') throw new Error('bad item');
  if (ceId === 'hbm:plant_flower_foxglove' || ceId === 'hbm:plant_flower_weed' || ceId === 'hbm:plant_flower_tobacco') return 'hbm1201nuclear:plant_flower';
  if (ceId.startsWith('minecraft:')) return ceId;
  const raw = ceId.replace(/^hbm:/, '');
  const found = ['hbm1201machine', 'hbm1201resource', 'hbm1201nuclear']
    .filter(ns => modelExists(ns, raw)).map(ns => ns + ':' + raw);
  if (found.length !== 1) throw new Error(`portItem ${ceId}: ${found.join(',') || 'none'}`);
  return found[0];
}
function tagExists(name) {
  if (name.startsWith('forge:')) return fs.existsSync(path.join(RES, 'data/forge/tags/items', name.slice(6) + '.json'));
  if (name.startsWith('c:')) return fs.existsSync(path.join(RES, 'data/c/tags/items', name.slice(2) + '.json'));
  return false;
}
const TAG_MAP = {
  'forge:dusts/niter': { item: 'hbm1201resource:niter' },
  'c:dusts/niter': { item: 'hbm1201resource:niter' },
  'c:sands': { item: 'minecraft:sand' },
  'forge:sands': { item: 'minecraft:sand' },
};
function ingredientFrom(v) {
  if (typeof v === 'string') return v.startsWith('#') ? portTag(v) : { item: portItem(v) };
  if (v.item) return { item: portItem(v.item) };
  if (v.tag) return portTag(v.tag);
  throw new Error('unknown ingredient ' + JSON.stringify(v));
}
function portTag(ceTag) {
  const t = ceTag.startsWith('#') ? ceTag.slice(1) : ceTag;
  if (TAG_MAP[t]) return TAG_MAP[t];
  if (tagExists(t)) return { tag: t };
  if (t.startsWith('c:') && tagExists('forge:' + t.slice(2))) return { tag: 'forge:' + t.slice(2) };
  throw new Error('missing tag ' + ceTag);
}

// 1) assets: 2 textures/models/lang
let assetsWritten = 0;
for (const id of ['ball_dynamite', 'ballistite']) {
  const texDst = ASSETS + '/hbm1201resource/textures/item/' + id + '.png';
  if (!fs.existsSync(texDst)) { fs.copyFileSync(OLD_TEX + '/' + id + '.png', texDst); assetsWritten++; }
  const modelPath = ASSETS + '/hbm1201resource/models/item/' + id + '.json';
  if (!fs.existsSync(modelPath)) {
    fs.writeFileSync(modelPath, JSON.stringify({ parent: 'minecraft:item/generated', textures: { layer0: 'hbm1201resource:item/' + id } }, null, 2) + '\n');
    assetsWritten++;
  }
}
for (const [lang, names] of [['en_us', { ball_dynamite: 'Dynamite', ballistite: 'Ballistite' }], ['zh_cn', { ball_dynamite: '硝糖炸药', ballistite: '混合无烟火药' }]]) {
  const p = ASSETS + '/hbm1201resource/lang/' + lang + '.json';
  const j = JSON.parse(fs.readFileSync(p, 'utf8'));
  for (const [id, name] of Object.entries(names)) j['item.hbm1201resource.' + id] = name;
  fs.writeFileSync(p, JSON.stringify(j, null, 2) + '\n');
}

// 2) recipes
const recipes = {};
// 2.1 CE shapeless / smelting simple
function convertSimple(file, outName) {
  const j = JSON.parse(fs.readFileSync(CE + '/' + file, 'utf8'));
  if (j.type === 'minecraft:crafting_shapeless') {
    const res = { item: portItem(j.result.item), count: j.result.count ?? 1 };
    return { type: 'minecraft:crafting_shapeless', ingredients: j.ingredients.map(ingredientFrom), result: res };
  }
  if (j.type === 'minecraft:crafting_shaped') {
    const key = {}; for (const [k, v] of Object.entries(j.key)) key[k] = ingredientFrom(v);
    const res = { item: portItem(j.result.item), count: j.result.count ?? 1 };
    return { type: 'minecraft:crafting_shaped', pattern: j.pattern, key, result: res };
  }
  if (j.type === 'minecraft:smelting') {
    return { type: 'minecraft:smelting', ingredient: ingredientFrom(j.ingredient), result: portItem(j.result), experience: j.experience ?? 0.1, cookingtime: j.cookingtime ?? 200 };
  }
  throw new Error('unexpected type ' + j.type + ' in ' + file);
}
recipes['crafting_materials/ballistite.json'] = convertSimple('ballistite.json');
recipes['crafting_materials/solid_fuel_presto_triplet.json'] = convertSimple('solid_fuel_presto_triplet.json');
recipes['crafting_materials/pill_herbal.json'] = convertSimple('pill_herbal.json');
recipes['crafting_materials/plant_item_rope.json'] = convertSimple('terrain_plant_item_rope_from_hemp.json');
recipes['crafting_materials/plant_item_tobacco.json'] = convertSimple('plant_item_tobacco.json');

// 2.2 CE chemical_plant dynamite/cordite
function convertChem(file) {
  const j = JSON.parse(fs.readFileSync(CE + '/chemical_plant/' + file, 'utf8'));
  const item_inputs = (j.input_items || []).map(x => ({ ingredient: ingredientFrom(x.ingredient), count: x.count ?? 1 }));
  const fluid_inputs = (j.input_fluids || []).map(f => ({ fluid: 'hbm1201resource:' + String(f.type).replace(/^hbm:/, ''), amount: f.amount }));
  const item_outputs = (j.output_items || []).map(o => ({ item: portItem(o.id), count: o.count ?? 1 }));
  const fluid_outputs = (j.output_fluids || []).map(f => ({ fluid: 'hbm1201resource:' + String(f.type).replace(/^hbm:/, ''), amount: f.amount }));
  return { type: 'hbm1201machine:chemical_plant', duration: j.duration ?? 100, power: j.power ?? 100, item_inputs, fluid_inputs, item_outputs, fluid_outputs };
}
recipes['chemical_plant/chemplant_ball_dynamite.json'] = convertChem('dynamite.json');
recipes['chemical_plant/chemplant_cordite.json'] = convertChem('cordite.json');

// 3) validate
function itemExists(id) { if (id.startsWith('minecraft:')) return true; const [ns, n] = id.split(':'); return modelExists(ns, n); }
for (const [rel, r] of Object.entries(recipes)) {
  if (r.type === 'minecraft:crafting_shaped') {
    for (const ing of Object.values(r.key)) { if (ing.item && !itemExists(ing.item)) throw new Error(rel + ': missing ' + ing.item); }
    if (!itemExists(r.result.item)) throw new Error(rel + ': missing result ' + r.result.item);
  } else if (r.type === 'minecraft:crafting_shapeless') {
    for (const ing of r.ingredients) { if (ing.item && !itemExists(ing.item)) throw new Error(rel + ': missing ' + ing.item); if (ing.tag && !tagExists(ing.tag)) throw new Error(rel + ': missing tag ' + ing.tag); }
    if (!itemExists(r.result.item)) throw new Error(rel + ': missing result ' + r.result.item);
  } else if (r.type === 'minecraft:smelting') {
    if (r.ingredient.item && !itemExists(r.ingredient.item)) throw new Error(rel + ': missing ' + r.ingredient.item);
    if (!itemExists(r.result)) throw new Error(rel + ': missing result ' + r.result);
  } else if (r.type === 'hbm1201machine:chemical_plant') {
    for (const x of r.item_inputs) { if (x.ingredient.item && !itemExists(x.ingredient.item)) throw new Error(rel + ': missing ' + x.ingredient.item); if (x.ingredient.tag && !tagExists(x.ingredient.tag)) throw new Error(rel + ': missing tag'); }
    for (const o of r.item_outputs) if (!itemExists(o.item)) throw new Error(rel + ': missing output ' + o.item);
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
  id: 'hbm1201machine:' + rel.replace(/\.json$/, ''),
  item: r.type === 'minecraft:smelting' ? r.result : (r.type === 'hbm1201machine:chemical_plant' ? r.item_outputs[0].item : r.result.item),
  count: r.type === 'minecraft:smelting' ? 1 : (r.type === 'hbm1201machine:chemical_plant' ? r.item_outputs[0].count : (r.result.count ?? 1)),
}));
fs.writeFileSync(ROOT + '/hbm_work/ports/misc_1083.json', JSON.stringify({ assetsWritten, written, unchanged, checks }, null, 2) + '\n');
console.log(`1083 assetsWritten=${assetsWritten}, recipesWritten=${written}, unchanged=${unchanged}, checks=${checks.length}`);
