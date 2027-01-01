// 1089 remaining survival sources: egg_glyphid item/assets + anvil recycle (egg/scrap) +
// vanilla chest loot modifiers for egg/heart/morning glory/coins + smoke assertions.
// Usage: node hbm_work/gen/gen_survival_sources_1089.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const ASSETS = RES + '/assets/hbm1201resource';
const RECIPES = RES + '/data/hbm1201machine/recipes';
const CE_ASSETS = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/assets/hbm';

// --- egg_glyphid item asset/lang ---
fs.mkdirSync(ASSETS + '/models/item', { recursive: true });
fs.mkdirSync(ASSETS + '/textures/item', { recursive: true });
const model = {
  parent: 'minecraft:item/generated',
  textures: { layer0: 'hbm1201resource:item/egg_glyphid' },
};
fs.writeFileSync(ASSETS + '/models/item/egg_glyphid.json', JSON.stringify(model, null, 2) + '\n');
fs.copyFileSync(CE_ASSETS + '/textures/items/egg_glyphid.png',
  ASSETS + '/textures/item/egg_glyphid.png');

for (const [file, key, value] of [
  ['en_us.json', 'item.hbm1201resource.egg_glyphid', 'Glyphid Egg'],
  ['zh_cn.json', 'item.hbm1201resource.egg_glyphid', '异虫蛋'],
]) {
  const p = ASSETS + '/lang/' + file;
  const lang = JSON.parse(fs.readFileSync(p, 'utf8'));
  lang[key] = value;
  fs.writeFileSync(p, JSON.stringify(lang, null, 2) + '\n');
}

// --- anvil recycle recipes (1.7/CE anvil_construction) ---
const item = id => ({ item: id });
const out = (id, count = 1, chance = 1) => ({ item: id, count, chance });
const anvil = (tier, input, outputs) => ({
  type: 'hbm1201machine:anvil_construction',
  tier,
  inputs: [{ ingredient: input, count: 1 }],
  outputs,
});
const anvilRecipes = {
  'anvil_construction/recycle_egg_glyphid.json': anvil(1, item('hbm1201resource:egg_glyphid'), [
    out('hbm1201resource:glyphid_meat', 2),
    out('hbm1201resource:glyphid_meat', 1, 0.5),
    out('minecraft:bone', 1, 0.75),
    out('minecraft:experience_bottle', 1, 0.5),
  ]),
  'anvil_construction/recycle_deco_computer.json': anvil(2, item('hbm1201machine:deco_computer'), [
    out('hbm1201resource:crt_display', 1),
    out('hbm1201resource:scrap', 3),
    out('hbm1201resource:wire_copper', 4),
    out('hbm1201resource:circuit_pcb', 2),
    out('hbm1201resource:circuit_vacuum_tube', 1, 0.5),
    out('hbm1201resource:circuit_capacitor', 1, 0.75),
    out('hbm1201resource:circuit_capacitor', 1, 0.5),
    out('hbm1201resource:circuit_analog', 1, 0.1),
  ]),
  'anvil_construction/recycle_deco_crt.json': anvil(2, item('hbm1201machine:deco_crt'), [
    out('hbm1201resource:crt_display', 1),
    out('hbm1201resource:scrap', 2),
    out('hbm1201resource:wire_copper', 2),
    out('hbm1201resource:wire_gold', 2, 0.25),
    out('hbm1201resource:circuit_vacuum_tube', 1, 0.25),
  ]),
  'anvil_construction/recycle_deco_crt_broken.json': anvil(2, item('hbm1201machine:deco_crt_broken'), [
    out('hbm1201resource:crt_display', 1),
    out('hbm1201resource:scrap', 2),
    out('hbm1201resource:wire_copper', 2),
    out('hbm1201resource:wire_gold', 2, 0.25),
    out('hbm1201resource:circuit_vacuum_tube', 1, 0.25),
  ]),
  'anvil_construction/recycle_deco_crt_blinking.json': anvil(2, item('hbm1201machine:deco_crt_blinking'), [
    out('hbm1201resource:crt_display', 1),
    out('hbm1201resource:scrap', 2),
    out('hbm1201resource:wire_copper', 2),
    out('hbm1201resource:wire_gold', 2, 0.25),
    out('hbm1201resource:circuit_vacuum_tube', 1, 0.25),
  ]),
  'anvil_construction/recycle_deco_crt_bsod.json': anvil(2, item('hbm1201machine:deco_crt_bsod'), [
    out('hbm1201resource:crt_display', 1),
    out('hbm1201resource:scrap', 2),
    out('hbm1201resource:wire_copper', 2),
    out('hbm1201resource:wire_gold', 2, 0.25),
    out('hbm1201resource:circuit_vacuum_tube', 1, 0.25),
  ]),
  'anvil_construction/recycle_deco_toaster.json': anvil(2, item('hbm1201machine:deco_toaster'), [
    out('hbm1201resource:plate_iron', 3),
    out('hbm1201resource:scrap', 1),
    out('hbm1201resource:coil_tungsten', 1),
    out('minecraft:bread', 1, 0.5),
    out('hbm1201machine:fusion_core', 1, 0.01),
  ]),
  'anvil_construction/recycle_deco_toaster_steel.json': anvil(2, item('hbm1201machine:deco_toaster_steel'), [
    out('hbm1201resource:plate_steel', 3),
    out('hbm1201resource:scrap', 1),
    out('hbm1201resource:coil_tungsten', 2),
    out('minecraft:bread', 1, 0.5),
    out('hbm1201resource:battery_sc_ra226', 1, 0.1),
    out('hbm1201machine:fusion_core', 1, 0.05),
  ]),
  'anvil_construction/recycle_deco_toaster_wood.json': anvil(2, item('hbm1201machine:deco_toaster_wood'), [
    out('hbm1201resource:powder_sawdust', 4),
    out('hbm1201resource:scrap', 1),
    out('hbm1201resource:coil_tungsten', 4),
    out('minecraft:bread', 1, 0.5),
    out('hbm1201machine:fusion_core', 1, 0.5),
    out('hbm1201machine:fusion_core', 1, 0.5),
    out('hbm1201resource:gem_alexandrite', 1, 0.25),
    out('hbm1201resource:flame_pony', 1, 0.01),
  ]),
  'anvil_construction/recycle_filing_cabinet.json': anvil(1, item('hbm1201machine:filing_cabinet'), [
    out('hbm1201resource:plate_steel', 2),
    out('hbm1201resource:plate_steel', 2, 0.5),
    out('hbm1201resource:plate_polymer', 2, 0.25),
    out('hbm1201resource:scrap', 1),
  ]),
};
let recipesWritten = 0, unchanged = 0;
for (const [rel, r] of Object.entries(anvilRecipes)) {
  const p = path.join(RECIPES, rel);
  const next = JSON.stringify(r, null, 2) + '\n';
  if (fs.existsSync(p)) {
    if (fs.readFileSync(p, 'utf8') === next) { unchanged++; continue; }
    throw new Error('refusing to overwrite ' + rel);
  }
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, next);
  recipesWritten++;
}

// --- vanilla chest loot modifiers ---
const CHESTS = [
  'minecraft:chests/simple_dungeon',
  'minecraft:chests/abandoned_mineshaft',
  'minecraft:chests/desert_pyramid',
  'minecraft:chests/jungle_temple',
  'minecraft:chests/stronghold_library',
  'minecraft:chests/stronghold_corridor',
  'minecraft:chests/stronghold_crossing',
  'minecraft:chests/woodland_mansion',
];
const lootModifiers = {
  egg_glyphid: {
    type: 'hbm1201machine:add_item',
    conditions: [],
    tables: ['minecraft:chests/abandoned_mineshaft', 'minecraft:chests/simple_dungeon'],
    item: 'hbm1201resource:egg_glyphid',
    min: 1, max: 2, chance: 0.08,
  },
  heart_piece: {
    type: 'hbm1201machine:add_item',
    conditions: [],
    tables: ['minecraft:chests/simple_dungeon', 'minecraft:chests/desert_pyramid',
      'minecraft:chests/jungle_temple'],
    item: 'hbm1201nuclear:heart_piece',
    min: 1, max: 1, chance: 0.06,
  },
  morning_glory: {
    type: 'hbm1201machine:add_item',
    conditions: [],
    tables: ['minecraft:chests/woodland_mansion', 'minecraft:chests/stronghold_library'],
    item: 'hbm1201nuclear:morning_glory',
    min: 1, max: 1, chance: 0.05,
  },
  coin_maskman: {
    type: 'hbm1201machine:add_item',
    conditions: [],
    tables: ['minecraft:chests/simple_dungeon', 'minecraft:chests/stronghold_corridor',
      'minecraft:chests/stronghold_crossing', 'minecraft:chests/woodland_mansion'],
    item: 'hbm1201resource:coin_maskman',
    min: 1, max: 1, chance: 0.03,
  },
  coin_worm: {
    type: 'hbm1201machine:add_item',
    conditions: [],
    tables: ['minecraft:chests/abandoned_mineshaft', 'minecraft:chests/stronghold_corridor',
      'minecraft:chests/stronghold_crossing', 'minecraft:chests/woodland_mansion'],
    item: 'hbm1201resource:coin_worm',
    min: 1, max: 1, chance: 0.03,
  },
};
const LOOT_DIR = RES + '/data/hbm1201machine/loot_modifiers';
fs.mkdirSync(LOOT_DIR, { recursive: true });
for (const [name, json] of Object.entries(lootModifiers)) {
  // keep JSON compact arrays but readable
  fs.writeFileSync(LOOT_DIR + '/' + name + '.json', JSON.stringify(json, null, 2) + '\n');
}
const globalPath = RES + '/data/forge/loot_modifiers/global_loot_modifiers.json';
const global = JSON.parse(fs.readFileSync(globalPath, 'utf8'));
let lootAdded = 0;
for (const name of Object.keys(lootModifiers)) {
  const id = 'hbm1201machine:' + name;
  if (!global.entries.includes(id)) { global.entries.push(id); lootAdded++; }
}
fs.writeFileSync(globalPath, JSON.stringify(global, null, 2) + '\n');

// --- smoke assertions (idempotent) ---
const smokePath = ROOT + '/hbm_work/gen/smoke_machine_crafting.sh';
let smoke = fs.readFileSync(smokePath, 'utf8');
const marker = '# 1089: survival sources (egg_glyphid + anvil recycle + chest loot).';
if (!smoke.includes(marker)) {
  const checks = [
    ['hbm1201machine:anvil_construction/recycle_egg_glyphid', 'hbm1201resource:glyphid_meat', 2],
    ['hbm1201machine:anvil_construction/recycle_deco_computer', 'hbm1201resource:crt_display', 1],
    ['hbm1201machine:anvil_construction/recycle_deco_crt', 'hbm1201resource:crt_display', 1],
    ['hbm1201machine:anvil_construction/recycle_deco_crt_broken', 'hbm1201resource:crt_display', 1],
    ['hbm1201machine:anvil_construction/recycle_deco_crt_blinking', 'hbm1201resource:crt_display', 1],
    ['hbm1201machine:anvil_construction/recycle_deco_crt_bsod', 'hbm1201resource:crt_display', 1],
    ['hbm1201machine:anvil_construction/recycle_deco_toaster', 'hbm1201resource:plate_iron', 3],
    ['hbm1201machine:anvil_construction/recycle_deco_toaster_steel', 'hbm1201resource:plate_steel', 3],
    ['hbm1201machine:anvil_construction/recycle_deco_toaster_wood', 'hbm1201resource:powder_sawdust', 4],
    ['hbm1201machine:anvil_construction/recycle_filing_cabinet', 'hbm1201resource:plate_steel', 2],
  ];
  const lines = ['', '', marker];
  for (const [id, it, count] of checks) lines.push(`check_recipe "${id}" "${it}" ${count}`);
  const anchor = 'if grep -qE "Failed to parse';
  if (!smoke.includes(anchor)) throw new Error('smoke anchor not found');
  smoke = smoke.replace(anchor, lines.join('\n') + '\n\n' + anchor);
  fs.writeFileSync(smokePath, smoke);
}

fs.writeFileSync(ROOT + '/hbm_work/ports/survival_sources_1089.json', JSON.stringify({
  recipesWritten, recipesUnchanged: unchanged,
  lootModifiers: Object.keys(lootModifiers), lootAdded,
}, null, 2) + '\n');
console.log(`1089 recipesWritten=${recipesWritten} unchanged=${unchanged} lootModifiers=${Object.keys(lootModifiers).length} lootAdded=${lootAdded}`);
