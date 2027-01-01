#!/usr/bin/env node
// gen_shredder_recipes.mjs — seed data for the shredder (加工批次 2a, 分析/228).
//
// The old ShredderRecipes had ~250 defaults plus an ore-dictionary auto-generation pass. This
// script writes the common subset (ore/ingot/plate/gem/block -> dust, crystal -> powder, vanilla
// scrap conversions). Every result id is verified against the resource module's item models so a
// typo fails here instead of silently producing a recipe that can never match.
//
// Output: data/hbm1201machine/recipes/shredder_<slug>.json
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES_MODELS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/models/item');
const OUT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes');

const R = 'hbm1201resource:';
const tag = (id) => ({ tag: id });
const item = (id) => ({ item: id });
const res = (id) => R + id;

// name, ingredient, result, count
const RECIPES = [
  // --- ores -> 2 dust (old generateRecipes("ore", ..., 2)) ---
  ['ore_iron', tag('forge:ores/iron'), 'powder_iron', 2],
  ['ore_gold', tag('forge:ores/gold'), 'powder_gold', 2],
  ['ore_copper', tag('forge:ores/copper'), 'powder_copper', 2],
  ['ore_lead', tag('forge:ores/lead'), 'powder_lead', 2],
  ['ore_uranium', tag('forge:ores/uranium'), 'powder_uranium', 2],
  ['ore_thorium', tag('forge:ores/thorium'), 'powder_thorium', 2],
  ['ore_plutonium', tag('forge:ores/plutonium'), 'powder_plutonium', 2],
  ['ore_titanium', tag('forge:ores/titanium'), 'powder_titanium', 2],
  ['ore_tungsten', tag('forge:ores/tungsten'), 'powder_tungsten', 2],
  ['ore_aluminium', tag('forge:ores/aluminium'), 'powder_aluminium', 2],
  ['ore_beryllium', tag('forge:ores/beryllium'), 'powder_beryllium', 2],
  ['ore_cobalt', tag('forge:ores/cobalt'), 'powder_cobalt', 2],
  ['ore_lithium', tag('forge:ores/lithium'), 'powder_lithium', 2],
  ['ore_fluorite', tag('forge:ores/fluorite'), 'powder_fluorite', 2],
  ['ore_sulfur', tag('forge:ores/sulfur'), 'powder_sulfur', 2],
  ['ore_zirconium', tag('forge:ores/zirconium'), 'powder_zirconium', 2],
  ['ore_coal', tag('forge:ores/coal'), 'powder_coal', 2],
  ['ore_quartz', tag('forge:ores/quartz'), 'powder_quartz', 2],

  // --- ingots -> 1 dust (old generateRecipes("ingot", ..., 1)) ---
  ['ingot_iron', tag('forge:ingots/iron'), 'powder_iron', 1],
  ['ingot_gold', tag('forge:ingots/gold'), 'powder_gold', 1],
  ['ingot_copper', tag('forge:ingots/copper'), 'powder_copper', 1],
  ['ingot_uranium', tag('forge:ingots/uranium'), 'powder_uranium', 1],
  ['ingot_thorium', tag('forge:ingots/thorium'), 'powder_thorium', 1],
  ['ingot_steel', tag('forge:ingots/steel'), 'powder_steel', 1],

  // --- plates -> 1 dust (old generateRecipes("plate", ..., 1)) ---
  ['plate_iron', tag('forge:plates/iron'), 'powder_iron', 1],
  ['plate_gold', tag('forge:plates/gold'), 'powder_gold', 1],
  ['plate_copper', tag('forge:plates/copper'), 'powder_copper', 1],
  ['plate_lead', tag('forge:plates/lead'), 'powder_lead', 1],
  ['plate_steel', tag('forge:plates/steel'), 'powder_steel', 1],
  ['plate_titanium', tag('forge:plates/titanium'), 'powder_titanium', 1],

  // --- gems -> 1 dust (old generateRecipes("gem", ..., 1)) ---
  ['gem_diamond', tag('forge:gems/diamond'), 'powder_diamond', 1],
  ['gem_emerald', tag('forge:gems/emerald'), 'powder_emerald', 1],

  // --- raw materials -> 2 dust (modern raw-ore drops; all routed through the shared tags) ---
  ['raw_iron', tag('forge:raw_materials/iron'), 'powder_iron', 2],
  ['raw_gold', tag('forge:raw_materials/gold'), 'powder_gold', 2],
  ['raw_copper', tag('forge:raw_materials/copper'), 'powder_copper', 2],
  ['raw_uranium', tag('forge:raw_materials/uranium'), 'powder_uranium', 2],
  ['raw_thorium', tag('forge:raw_materials/thorium'), 'powder_thorium', 2],
  ['raw_aluminium', tag('forge:raw_materials/aluminium'), 'powder_aluminium', 2],
  ['raw_beryllium', tag('forge:raw_materials/beryllium'), 'powder_beryllium', 2],
  ['raw_cobalt', tag('forge:raw_materials/cobalt'), 'powder_cobalt', 2],
  ['raw_lead', tag('forge:raw_materials/lead'), 'powder_lead', 2],
  ['raw_lithium', tag('forge:raw_materials/lithium'), 'powder_lithium', 2],
  ['raw_plutonium', tag('forge:raw_materials/plutonium'), 'powder_plutonium', 2],
  ['raw_schrabidium', tag('forge:raw_materials/schrabidium'), 'powder_schrabidium', 2],
  ['raw_titanium', tag('forge:raw_materials/titanium'), 'powder_titanium', 2],
  ['raw_tungsten', tag('forge:raw_materials/tungsten'), 'powder_tungsten', 2],

  // --- storage blocks -> 9 dust (old block -> 9 if an ingot/gem with that name exists) ---
  ['block_iron', tag('forge:storage_blocks/iron'), 'powder_iron', 9],
  ['block_gold', tag('forge:storage_blocks/gold'), 'powder_gold', 9],
  ['block_copper', tag('forge:storage_blocks/copper'), 'powder_copper', 9],
  ['block_lead', tag('forge:storage_blocks/lead'), 'powder_lead', 9],
  ['block_uranium', tag('forge:storage_blocks/uranium'), 'powder_uranium', 9],
  ['block_steel', tag('forge:storage_blocks/steel'), 'powder_steel', 9],

  // --- crystals -> 3 powder (old explicit Crystal processing block) ---
  ['crystal_iron', item(res('crystal_iron')), 'powder_iron', 3],
  ['crystal_gold', item(res('crystal_gold')), 'powder_gold', 3],
  ['crystal_copper', item(res('crystal_copper')), 'powder_copper', 3],
  ['crystal_uranium', item(res('crystal_uranium')), 'powder_uranium', 3],
  ['crystal_thorium', item(res('crystal_thorium')), 'powder_thorium', 3],
  ['crystal_plutonium', item(res('crystal_plutonium')), 'powder_plutonium', 3],
  ['crystal_titanium', item(res('crystal_titanium')), 'powder_titanium', 3],
  ['crystal_tungsten', item(res('crystal_tungsten')), 'powder_tungsten', 3],
  ['crystal_aluminium', item(res('crystal_aluminium')), 'powder_aluminium', 3],
  ['crystal_lead', item(res('crystal_lead')), 'powder_lead', 3],
  ['crystal_lithium', item(res('crystal_lithium')), 'powder_lithium', 3],
  ['crystal_cobalt', item(res('crystal_cobalt')), 'powder_cobalt', 3],
  ['crystal_beryllium', item(res('crystal_beryllium')), 'powder_beryllium', 3],
  ['crystal_diamond', item(res('crystal_diamond')), 'powder_diamond', 3],
  ['crystal_schrabidium', item(res('crystal_schrabidium')), 'powder_schrabidium', 3],
  ['crystal_coal', item(res('crystal_coal')), 'powder_coal', 3],
  ['crystal_lapis', item(res('crystal_lapis')), 'powder_lapis', 8],
  ['crystal_redstone', item(res('crystal_redstone')), 'minecraft:redstone', 8],
  ['crystal_sulfur', item(res('crystal_sulfur')), res('sulfur'), 8],
  ['crystal_fluorite', item(res('crystal_fluorite')), res('fluorite'), 8],
  ['crystal_niter', item(res('crystal_niter')), res('niter'), 8],
  ['crystal_rare', item(res('crystal_rare')), 'powder_desh_mix', 2],
  ['crystal_phosphorus', item(res('crystal_phosphorus')), 'powder_fire', 8],
  ['crystal_trixite', item(res('crystal_trixite')), 'powder_plutonium', 6],
  ['crystal_starmetal', item(res('crystal_starmetal')), 'powder_dura_steel', 6],

  // --- vanilla scrap conversions (old primary recipes) ---
  ['stone', item('minecraft:stone'), 'minecraft:gravel', 1],
  ['cobblestone', item('minecraft:cobblestone'), 'minecraft:gravel', 1],
  ['stone_bricks', item('minecraft:stone_bricks'), 'minecraft:gravel', 1],
  ['obsidian', item('minecraft:obsidian'), 'minecraft:gravel', 1],
  ['gravel', item('minecraft:gravel'), 'minecraft:sand', 1],
  ['sand', item('minecraft:sand'), res('dust'), 2],
  ['sandstone', item('minecraft:sandstone'), 'minecraft:sand', 4],
  ['clay', item('minecraft:clay'), 'minecraft:clay_ball', 4],
  ['terracotta', tag('minecraft:terracotta'), 'minecraft:clay_ball', 4],
  ['bricks', item('minecraft:bricks'), 'minecraft:brick', 4],
  ['glowstone', item('minecraft:glowstone'), 'minecraft:glowstone_dust', 4],
  ['quartz', item('minecraft:quartz'), 'powder_quartz', 1],
  ['quartz_block', item('minecraft:quartz_block'), 'powder_quartz', 4],
  ['tnt', item('minecraft:tnt'), 'minecraft:gunpowder', 5],
  ['anvil', item('minecraft:anvil'), 'powder_iron', 31],
  ['sugar_cane', item('minecraft:sugar_cane'), 'minecraft:sugar', 3],
  ['apple', item('minecraft:apple'), 'minecraft:sugar', 1],
  ['carrot', item('minecraft:carrot'), 'minecraft:sugar', 1],
  ['poisonous_potato', item('minecraft:poisonous_potato'), 'powder_poison', 1],
  ['fermented_spider_eye', item('minecraft:fermented_spider_eye'), 'powder_poison', 3],
  ['coal', item('minecraft:coal'), 'powder_coal', 1],
  ['charcoal', item('minecraft:charcoal'), 'powder_coal', 1],
  ['log', tag('minecraft:logs'), 'powder_sawdust', 4],
  ['planks', tag('minecraft:planks'), 'powder_sawdust', 1],
  ['sapling', tag('minecraft:saplings'), 'minecraft:stick', 1],
  ['wool', tag('minecraft:wool'), 'minecraft:string', 4],
  ['coal_infernal', item(res('coal_infernal')), 'powder_coal', 2],

  // --- scrap/dust pass-through (old scrap -> dust) ---
  ['scrap', item(res('scrap')), res('dust'), 1],
  ['dust', item(res('dust')), res('dust'), 1],
  ['dust_tiny', item(res('dust_tiny')), res('dust_tiny'), 1],
];

function itemModelExists(id) {
  if (id.startsWith('minecraft:')) return true; // vanilla ids are assumed correct
  if (!id.startsWith(R)) return false;
  return fs.existsSync(path.join(RES_MODELS, id.slice(R.length) + '.json'));
}

fs.mkdirSync(OUT, { recursive: true });
const seen = new Set();
let written = 0;
const bad = [];
for (const [name, ingredient, result, count] of RECIPES) {
  if (seen.has(name)) { bad.push(`duplicate recipe name ${name}`); continue; }
  seen.add(name);
  // Bare legacy ids (powder_iron, dust, ...) live in the resource namespace.
  const resultId = result.includes(':') ? result : res(result);
  if (!itemModelExists(resultId)) { bad.push(`${name}: missing result model ${resultId}`); continue; }
  const json = {
    type: 'hbm1201machine:shredder',
    ingredient,
    result: { item: resultId, count },
  };
  fs.writeFileSync(path.join(OUT, `shredder_${name}.json`), JSON.stringify(json, null, 2) + '\n');
  written++;
}
if (bad.length) {
  console.error(bad.join('\n'));
  process.exit(1);
}
console.log(`wrote ${written} shredder recipes to ${path.relative(ROOT, OUT)}`);
