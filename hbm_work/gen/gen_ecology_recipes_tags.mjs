#!/usr/bin/env node
// 868d: basic recipes, tags and a few loot tables for the new ecology content.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const NS = 'hbm1201nuclear';

function write(file, value) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
}

function shapeless(ingredients, result, count = 1) {
  return {
    type: 'minecraft:crafting_shapeless',
    ingredients,
    result: { item: result, count },
  };
}

function shaped(pattern, key, result, count = 1) {
  return {
    type: 'minecraft:crafting_shaped',
    pattern,
    key,
    result: { item: result, count },
  };
}

const recipes = {};
const species = ['oak', 'birch', 'spruce', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry'];

for (const s of species) {
  recipes[`frozen_${s}_planks`] = shapeless(
    [{ item: `${NS}:frozen_${s}_log` }], `${NS}:frozen_${s}_planks`, 4);
}

recipes.melon_schrabidium = shaped(
  ['SSS', 'SMS', 'SSS'],
  { S: { tag: 'forge:nuggets/schrabidium' }, M: { item: 'minecraft:melon_slice' } },
  `${NS}:melon_schrabidium`);
recipes.melon_schrabidium_ingot = shaped(
  ['SSS', 'SMS', 'SSS'],
  { S: { tag: 'forge:ingots/schrabidium' }, M: { item: 'minecraft:melon_slice' } },
  `${NS}:melon_schrabidium_ingot`);
recipes.melon_schrabidium_block = shaped(
  ['SSS', 'SMS', 'SSS'],
  { S: { tag: 'forge:storage_blocks/schrabidium' }, M: { item: 'minecraft:melon_slice' } },
  `${NS}:melon_schrabidium_block`);

recipes.giant_apple = shaped(
  ['AAA', 'AAA', 'AAA'], { A: { item: 'minecraft:apple' } }, `${NS}:giant_apple`);
recipes.giant_apple_schrabidium = shaped(
  ['AAA', 'AAA', 'AAA'],
  { A: { item: 'hbm1201resource:apple_schrabidium' } },
  `${NS}:giant_apple_schrabidium`);
recipes.golden_melon = shaped(
  ['MMM', 'MMM', 'MMM'], { M: { item: `${NS}:melon_golden` } }, `${NS}:golden_melon`);
recipes.wildfire_melon = shaped(
  ['MMM', 'MMM', 'MMM'], { M: { item: `${NS}:melon_wildfire` } }, `${NS}:wildfire_melon`);
recipes.giant_melon_schrabidium = shaped(
  ['MMM', 'MMM', 'MMM'], { M: { item: `${NS}:melon_schrabidium` } },
  `${NS}:giant_melon_schrabidium`);

recipes.apple_wildfire = shapeless(
  [{ item: 'minecraft:apple' }, { item: 'minecraft:green_dye' }], `${NS}:apple_wildfire`);
recipes.melon_golden = shaped(
  ['GGG', 'GMG', 'GGG'],
  { G: { tag: 'forge:nuggets/gold' }, M: { item: 'minecraft:melon_slice' } },
  `${NS}:melon_golden`);
recipes.melon_wildfire = shapeless(
  [{ item: 'minecraft:melon_slice' }, { item: 'minecraft:green_dye' }],
  `${NS}:melon_wildfire`);

recipes.explosion_cake = shapeless(
  [{ item: 'minecraft:cake' }, { item: 'minecraft:tnt' }], `${NS}:explosion_cake`);
recipes.sa_flame = shapeless(
  [{ item: `${NS}:egg_sa328` }, { item: 'minecraft:torch' }], `${NS}:sa_flame`, 2);
recipes.egg_sa328 = shaped(
  ['SSS', 'SES', 'SSS'],
  { S: { tag: 'forge:nuggets/schrabidium' }, E: { item: 'minecraft:egg' } },
  `${NS}:egg_sa328`);
recipes.radiant_lens = shaped(
  ['SSS', 'SGS', 'SSS'],
  { S: { item: `${NS}:radiant_amethyst_shard` }, G: { item: 'minecraft:glass' } },
  `${NS}:radiant_lens`);
recipes.resonance_crystal = shapeless(
  [{ item: `${NS}:radiant_amethyst_shard` }, { item: `${NS}:resonant_sculk_cell` }],
  `${NS}:resonance_crystal`);
recipes.sculk_filter = shapeless(
  [{ item: `${NS}:resonant_sculk_cell` }, { item: 'minecraft:paper' },
    { item: 'minecraft:charcoal' }],
  `${NS}:sculk_filter`);
recipes.resonant_sculk_cell = shapeless(
  [{ item: `${NS}:irradiated_sculk` }, { item: 'minecraft:echo_shard' }],
  `${NS}:resonant_sculk_cell`);

recipes.plant_tobacco = shapeless(
  [{ item: `${NS}:plant_flower` }], `${NS}:plant_tobacco`);
recipes.plant_rope = shapeless(
  [{ item: `${NS}:plant_reeds` }], `${NS}:plant_rope`, 2);
recipes.plant_mustardwillow = shapeless(
  [{ item: `${NS}:plant_tall` }], `${NS}:plant_mustardwillow`);
recipes.limestone_powder = shapeless(
  [{ item: 'hbm1201resource:limestone' }], 'hbm1201resource:powder_limestone', 4);

for (const [id, recipe] of Object.entries(recipes)) {
  write(path.join(RES, 'data', NS, 'recipes', `${id}.json`), recipe);
}

// ------------------------------------------------------------------ tags
const frozenLogs = species.map(s => `${NS}:frozen_${s}_log`).concat([`${NS}:frozen_log`]);
const frozenPlanks = species.map(s => `${NS}:frozen_${s}_planks`).concat([`${NS}:frozen_planks`]);
const frozenLeaves = species.map(s => `${NS}:frozen_${s}_leaves`);

write(path.join(RES, 'data/minecraft/tags/blocks/logs.json'),
  { replace: false, values: frozenLogs });
write(path.join(RES, 'data/minecraft/tags/blocks/planks.json'),
  { replace: false, values: frozenPlanks });
write(path.join(RES, 'data/minecraft/tags/blocks/leaves.json'),
  { replace: false, values: frozenLeaves });

// ------------------------------------------------------------------ loot overrides
function drop(name, min, max) {
  return {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      bonus_rolls: 0,
      entries: [{
        type: 'minecraft:item',
        name,
        functions: [{ function: 'minecraft:set_count', count: { min, max } }],
      }],
      conditions: [{ condition: 'minecraft:survives_explosion' }],
    }],
  };
}

write(path.join(RES, 'data', NS, 'loot_tables/blocks/waste_amethyst_cluster.json'),
  drop(`${NS}:waste_amethyst_shard`, 2, 4));
write(path.join(RES, 'data', NS, 'loot_tables/blocks/radiant_amethyst_cluster.json'),
  drop(`${NS}:radiant_amethyst_shard`, 2, 4));
write(path.join(RES, 'data', NS, 'loot_tables/blocks/irradiated_sculk_catalyst.json'),
  drop(`${NS}:resonant_sculk_cell`, 1, 2));

console.log(`[ecology-recipes] recipes=${Object.keys(recipes).length} `
  + `tags=3 loot=3`);
