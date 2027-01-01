#!/usr/bin/env node
// Ecology registration batch 851: placeholder blockstates/models/item models/loot/lang.
// These are deliberately vanilla-texture stand-ins; the ecology line replaces them with the
// real old/1.20-native textures. Existing files are never overwritten.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');

const NUCLEAR = 'hbm1201nuclear';
const RESOURCE = 'hbm1201resource';

// model: {parent, textures?}; parent-only models are used for cross/cluster stand-ins.
const blocks = [
  // old plant/soil line (vanilla stand-ins until the real plant assets land)
  { ns: NUCLEAR, id: 'dirt_dead', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/coarse_dirt' },
  { ns: NUCLEAR, id: 'dirt_oily', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/rooted_dirt' },
  { ns: NUCLEAR, id: 'plant_dead', parent: 'minecraft:block/dead_bush' },
  { ns: NUCLEAR, id: 'plant_flower', parent: 'minecraft:block/poppy' },
  { ns: NUCLEAR, id: 'plant_tall', parent: 'minecraft:block/fern' },
  { ns: NUCLEAR, id: 'plant_reeds', parent: 'minecraft:block/sugar_cane' },

  // 1.20-native amethyst family
  { ns: NUCLEAR, id: 'scorched_amethyst_block', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/blackstone' },
  { ns: NUCLEAR, id: 'waste_amethyst_block', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/tuff' },
  { ns: NUCLEAR, id: 'radiant_amethyst_block', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/amethyst_block' },
  { ns: NUCLEAR, id: 'budding_waste_amethyst', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/budding_amethyst' },
  { ns: NUCLEAR, id: 'budding_radiant_amethyst', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/budding_amethyst' },
  { ns: NUCLEAR, id: 'waste_amethyst_cluster', parent: 'minecraft:block/amethyst_cluster' },
  { ns: NUCLEAR, id: 'radiant_amethyst_cluster', parent: 'minecraft:block/amethyst_cluster' },

  // calcite / limestone post-nuke family
  { ns: RESOURCE, id: 'limestone', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/stone' },
  { ns: NUCLEAR, id: 'scorched_calcite', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/calcite' },
  { ns: NUCLEAR, id: 'waste_calcite', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/tuff' },
  { ns: NUCLEAR, id: 'scorched_limestone', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/stone' },
  { ns: NUCLEAR, id: 'waste_limestone', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/tuff' },

  // 1.20-native sculk radiation family (MVP)
  { ns: NUCLEAR, id: 'irradiated_sculk', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/sculk' },
  { ns: NUCLEAR, id: 'irradiated_sculk_vein', parent: 'minecraft:block/sculk_vein' },
  { ns: NUCLEAR, id: 'irradiated_sculk_catalyst', parent: 'minecraft:block/cube_all', texture: 'minecraft:block/sculk_catalyst' },
];

const items = [
  { ns: NUCLEAR, id: 'radiant_amethyst_shard', texture: 'minecraft:item/amethyst_shard' },
  { ns: NUCLEAR, id: 'waste_amethyst_shard', texture: 'minecraft:item/amethyst_shard' },
  { ns: NUCLEAR, id: 'radiant_lens', texture: 'minecraft:item/spyglass' },
  { ns: NUCLEAR, id: 'resonance_crystal', texture: 'minecraft:item/echo_shard' },
  { ns: NUCLEAR, id: 'resonant_sculk_cell', texture: 'minecraft:item/echo_shard' },
  { ns: NUCLEAR, id: 'sculk_filter', texture: 'minecraft:item/paper' },
  { ns: NUCLEAR, id: 'plant_tobacco', texture: 'minecraft:item/wheat' },
  { ns: NUCLEAR, id: 'plant_rope', texture: 'minecraft:item/sugar_cane' },
  { ns: NUCLEAR, id: 'plant_mustardwillow', texture: 'minecraft:item/kelp' },
];

function writeIfMissing(file, value) {
  if (fs.existsSync(file)) return false;
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
  return true;
}

function blockModel(block) {
  if (block.texture) {
    return { parent: block.parent, textures: { all: block.texture } };
  }
  return { parent: block.parent };
}

let written = 0;
let skipped = 0;

for (const block of blocks) {
  const assets = path.join(RES, 'assets', block.ns);
  const data = path.join(RES, 'data', block.ns);

  const blockstate = { variants: { '': { model: `${block.ns}:block/${block.id}` } } };
  const model = blockModel(block);
  const itemModel = { parent: `${block.ns}:block/${block.id}` };
  const loot = {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      bonus_rolls: 0,
      entries: [{ type: 'minecraft:item', name: `${block.ns}:${block.id}` }],
      conditions: [{ condition: 'minecraft:survives_explosion' }],
    }],
  };

  for (const [file, value] of [
    [path.join(assets, 'blockstates', `${block.id}.json`), blockstate],
    [path.join(assets, 'models/block', `${block.id}.json`), model],
    [path.join(assets, 'models/item', `${block.id}.json`), itemModel],
    [path.join(data, 'loot_tables/blocks', `${block.id}.json`), loot],
  ]) {
    if (writeIfMissing(file, value)) written++;
    else skipped++;
  }
}

for (const item of items) {
  const file = path.join(RES, 'assets', item.ns, 'models/item', `${item.id}.json`);
  const model = { parent: 'minecraft:item/generated', textures: { layer0: item.texture } };
  if (writeIfMissing(file, model)) written++;
  else skipped++;
}

// --- language -------------------------------------------------------------------
const en = {
  'itemGroup.hbm1201nuclear.ecology': 'Ecology',
  'block.hbm1201nuclear.dirt_dead': 'Dead Dirt',
  'block.hbm1201nuclear.dirt_oily': 'Oily Dirt',
  'block.hbm1201nuclear.plant_dead': 'Dead Plant',
  'block.hbm1201nuclear.plant_flower': 'Mutant Flower',
  'block.hbm1201nuclear.plant_tall': 'Tall Weed',
  'block.hbm1201nuclear.plant_reeds': 'Waste Reeds',
  'block.hbm1201nuclear.scorched_amethyst_block': 'Scorched Amethyst Block',
  'block.hbm1201nuclear.waste_amethyst_block': 'Waste Amethyst Block',
  'block.hbm1201nuclear.radiant_amethyst_block': 'Radiant Amethyst Block',
  'block.hbm1201nuclear.budding_waste_amethyst': 'Budding Waste Amethyst',
  'block.hbm1201nuclear.budding_radiant_amethyst': 'Budding Radiant Amethyst',
  'block.hbm1201nuclear.waste_amethyst_cluster': 'Waste Amethyst Cluster',
  'block.hbm1201nuclear.radiant_amethyst_cluster': 'Radiant Amethyst Cluster',
  'block.hbm1201nuclear.scorched_calcite': 'Scorched Calcite',
  'block.hbm1201nuclear.waste_calcite': 'Waste Calcite',
  'block.hbm1201nuclear.scorched_limestone': 'Scorched Limestone',
  'block.hbm1201nuclear.waste_limestone': 'Waste Limestone',
  'block.hbm1201nuclear.irradiated_sculk': 'Irradiated Sculk',
  'block.hbm1201nuclear.irradiated_sculk_vein': 'Irradiated Sculk Vein',
  'block.hbm1201nuclear.irradiated_sculk_catalyst': 'Irradiated Sculk Catalyst',
  'item.hbm1201nuclear.radiant_amethyst_shard': 'Radiant Amethyst Shard',
  'item.hbm1201nuclear.waste_amethyst_shard': 'Waste Amethyst Shard',
  'item.hbm1201nuclear.radiant_lens': 'Radiant Lens',
  'item.hbm1201nuclear.resonance_crystal': 'Resonance Crystal',
  'item.hbm1201nuclear.resonant_sculk_cell': 'Resonant Sculk Cell',
  'item.hbm1201nuclear.sculk_filter': 'Sculk Filter',
  'item.hbm1201nuclear.plant_tobacco': 'Tobacco Leaf',
  'item.hbm1201nuclear.plant_rope': 'Rope Fiber',
  'item.hbm1201nuclear.plant_mustardwillow': 'Mustard Willow Fiber',
};

const zh = {
  'itemGroup.hbm1201nuclear.ecology': '生态',
  'block.hbm1201nuclear.dirt_dead': '死土',
  'block.hbm1201nuclear.dirt_oily': '油污土',
  'block.hbm1201nuclear.plant_dead': '枯死植物',
  'block.hbm1201nuclear.plant_flower': '变异花',
  'block.hbm1201nuclear.plant_tall': '高草',
  'block.hbm1201nuclear.plant_reeds': '废土芦苇',
  'block.hbm1201nuclear.scorched_amethyst_block': '焦化紫水晶块',
  'block.hbm1201nuclear.waste_amethyst_block': '废土紫水晶块',
  'block.hbm1201nuclear.radiant_amethyst_block': '辐射紫水晶块',
  'block.hbm1201nuclear.budding_waste_amethyst': '废土紫水晶母岩',
  'block.hbm1201nuclear.budding_radiant_amethyst': '辐射紫水晶母岩',
  'block.hbm1201nuclear.waste_amethyst_cluster': '废土紫水晶簇',
  'block.hbm1201nuclear.radiant_amethyst_cluster': '辐射紫水晶簇',
  'block.hbm1201nuclear.scorched_calcite': '焦化方解石',
  'block.hbm1201nuclear.waste_calcite': '废土方解石',
  'block.hbm1201nuclear.scorched_limestone': '焦化石灰石',
  'block.hbm1201nuclear.waste_limestone': '废土石灰石',
  'block.hbm1201nuclear.irradiated_sculk': '辐射幽匿',
  'block.hbm1201nuclear.irradiated_sculk_vein': '辐射幽匿脉络',
  'block.hbm1201nuclear.irradiated_sculk_catalyst': '辐射幽匿催化体',
  'item.hbm1201nuclear.radiant_amethyst_shard': '辐射紫水晶碎片',
  'item.hbm1201nuclear.waste_amethyst_shard': '废土紫水晶碎片',
  'item.hbm1201nuclear.radiant_lens': '辐射透镜',
  'item.hbm1201nuclear.resonance_crystal': '共振水晶',
  'item.hbm1201nuclear.resonant_sculk_cell': '共振幽匿细胞',
  'item.hbm1201nuclear.sculk_filter': '幽匿滤芯',
  'item.hbm1201nuclear.plant_tobacco': '烟叶',
  'item.hbm1201nuclear.plant_rope': '绳索纤维',
  'item.hbm1201nuclear.plant_mustardwillow': '芥柳纤维',
};

function addLang(file, entries) {
  if (!fs.existsSync(file)) return 0;
  let text = fs.readFileSync(file, 'utf8');
  const missing = Object.entries(entries).filter(([key]) => !text.includes(`"${key}"`));
  if (missing.length === 0) return 0;
  const close = text.lastIndexOf('}');
  let head = text.slice(0, close).replace(/\s*$/, '');
  if (!head.endsWith('{')) head += ',';
  const body = missing.map(([key, value]) => `  ${JSON.stringify(key)}: ${JSON.stringify(value)}`)
    .join(',\n');
  fs.writeFileSync(file, `${head}\n${body}\n${text.slice(close)}`);
  return missing.length;
}

const langFiles = [
  { file: path.join(RES, 'assets', NUCLEAR, 'lang/en_us.json'), entries: en },
  { file: path.join(RES, 'assets', NUCLEAR, 'lang/zh_cn.json'), entries: zh },
  { file: path.join(RES, 'assets', RESOURCE, 'lang/en_us.json'), entries: { 'block.hbm1201resource.limestone': 'Limestone' } },
  { file: path.join(RES, 'assets', RESOURCE, 'lang/zh_cn.json'), entries: { 'block.hbm1201resource.limestone': '石灰石' } },
];

let langAdded = 0;
for (const { file, entries } of langFiles) langAdded += addLang(file, entries);

console.log(`[ecology-assets] wrote=${written} skipped=${skipped} lang+${langAdded}`);
