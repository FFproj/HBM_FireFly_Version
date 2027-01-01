// 1084 ash_digamma / dungeon_chain 方块资产 + glass_ash / shackles 2 配方
// 用法：node hbm_work/gen/gen_blocks_1084.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const ASSETS = RES + '/assets/hbm1201resource';
const TEX = ROOT + '/hbm_work/tmp/jar1027_cls/assets/hbm/textures/blocks';
const DATA = RES + '/data/hbm1201resource/loot_tables/blocks';
const RECIPES = RES + '/data/hbm1201machine/recipes';

const BLOCKS = [
  { id: 'ash_digamma', tex: 'ash_digamma.png', en: 'Ash', zh: '灰烬' },
  { id: 'dungeon_chain', tex: 'chain.png', en: 'Metal Chain', zh: '金属链' },
];
let written = 0;
function writeIfAbsent(p, obj) {
  if (fs.existsSync(p)) return;
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, typeof obj === 'string' ? obj : JSON.stringify(obj, null, 2) + '\n');
  written++;
}
for (const b of BLOCKS) {
  const texDst = ASSETS + '/textures/block/' + b.id + '.png';
  if (!fs.existsSync(texDst)) { fs.copyFileSync(TEX + '/' + b.tex, texDst); written++; }
  writeIfAbsent(ASSETS + '/blockstates/' + b.id + '.json', { variants: { '': { model: 'hbm1201resource:block/' + b.id } } });
  writeIfAbsent(ASSETS + '/models/block/' + b.id + '.json', { parent: 'minecraft:block/cube_all', textures: { all: 'hbm1201resource:block/' + b.id } });
  writeIfAbsent(ASSETS + '/models/item/' + b.id + '.json', { parent: 'hbm1201resource:block/' + b.id });
  writeIfAbsent(DATA + '/' + b.id + '.json', {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      entries: [{ type: 'minecraft:item', name: 'hbm1201resource:' + b.id }],
      conditions: [{ condition: 'minecraft:survives_explosion' }],
    }],
  });
  for (const [lang, key] of [['en_us', 'en'], ['zh_cn', 'zh']]) {
    const p = ASSETS + '/lang/' + lang + '.json';
    const j = JSON.parse(fs.readFileSync(p, 'utf8'));
    j['block.hbm1201resource.' + b.id] = b[key];
    fs.writeFileSync(p, JSON.stringify(j, null, 2) + '\n');
  }
}

const recipes = {
  'crafting_deco/glass_ash.json': {
    type: 'minecraft:smelting',
    ingredient: { item: 'hbm1201resource:ash_digamma' },
    result: 'hbm1201machine:glass_ash',
    experience: 10.0,
    cookingtime: 200,
  },
  'crafting_materials/shackles.json': {
    type: 'minecraft:crafting_shaped',
    pattern: ['CIC', 'C C', 'I I'],
    key: {
      C: { item: 'hbm1201resource:dungeon_chain' },
      I: { item: 'hbm1201resource:ingot_chainsteel' },
    },
    result: { item: 'hbm1201nuclear:shackles', count: 1 },
  },
};
let rw = 0, ru = 0;
for (const [rel, r] of Object.entries(recipes)) {
  const p = path.join(RECIPES, rel);
  const next = JSON.stringify(r, null, 2) + '\n';
  if (fs.existsSync(p)) { if (fs.readFileSync(p, 'utf8') === next) { ru++; continue; } }
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, next);
  rw++;
}
const checks = Object.entries(recipes).map(([rel, r]) => ({
  id: 'hbm1201machine:' + rel.replace(/\.json$/, ''),
  item: r.type === 'minecraft:smelting' ? r.result : r.result.item,
  count: r.type === 'minecraft:smelting' ? 1 : (r.result.count ?? 1),
}));
fs.writeFileSync(ROOT + '/hbm_work/ports/blocks_1084.json', JSON.stringify({ assetsWritten: written, recipesWritten: rw, unchanged: ru, checks }, null, 2) + '\n');
console.log(`1084 assetsWritten=${written}, recipesWritten=${rw}, unchanged=${ru}`);
