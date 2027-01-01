#!/usr/bin/env node
// A4 batch: generate liquefaction/solidification recipe JSON from the old 1.7.10 tables.
// Run from the project root: node hbm_work/gen/gen_a4_recipes.mjs
//
// Only recipes whose items/fluids exist in the current port are emitted; skipped old entries are
// listed in 分析/152_A4_液化固化批次.md.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OUT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes');
fs.mkdirSync(OUT, { recursive: true });

// input can be {"item": "..."} or {"tag": "..."}; output.fluid is a fluid id.
const LIQUEFACTION = [
  ['coal', { item: 'minecraft:coal' }, 'hbm1201resource:coaloil', 250],
  ['coal_fragment', { item: 'hbm1201resource:fragment_coal' }, 'hbm1201resource:coaloil', 250],
  ['lignite', { item: 'hbm1201resource:lignite' }, 'hbm1201resource:coaloil', 150],
  ['lignite_fragment', { item: 'hbm1201resource:fragment_lignite' }, 'hbm1201resource:coaloil', 150],
  ['oil_tar', { item: 'hbm1201resource:oil_tar' }, 'hbm1201resource:bitumen', 75],
  ['log', { tag: 'minecraft:logs' }, 'hbm1201resource:mug', 100],
  ['sodium_dust', { item: 'hbm1201resource:powder_sodium' }, 'hbm1201resource:sodium', 100],
  ['lead_ingot', { item: 'hbm1201resource:ingot_lead' }, 'hbm1201resource:lead', 100],
  ['lead_dust', { item: 'hbm1201resource:powder_lead' }, 'hbm1201resource:lead', 100],
  ['lead_block', { item: 'hbm1201resource:block_lead' }, 'hbm1201resource:lead', 900],
  ['netherrack', { item: 'minecraft:netherrack' }, 'minecraft:lava', 250],
  ['cobblestone', { item: 'minecraft:cobblestone' }, 'minecraft:lava', 250],
  ['stone', { item: 'minecraft:stone' }, 'minecraft:lava', 250],
  ['obsidian', { item: 'minecraft:obsidian' }, 'minecraft:lava', 500],
  ['snowball', { item: 'minecraft:snowball' }, 'minecraft:water', 125],
  ['snow_block', { item: 'minecraft:snow_block' }, 'minecraft:water', 500],
  ['ice', { item: 'minecraft:ice' }, 'minecraft:water', 1000],
  ['packed_ice', { item: 'minecraft:packed_ice' }, 'minecraft:water', 1000],
  ['ender_pearl', { item: 'minecraft:ender_pearl' }, 'hbm1201resource:enderjuice', 100],
  ['oil_sand', { item: 'hbm1201resource:ore_oil_sand' }, 'hbm1201resource:bitumen', 100],
  ['sugar', { item: 'minecraft:sugar' }, 'hbm1201resource:ethanol', 100],
  ['melon', { item: 'minecraft:melon_slice' }, 'hbm1201resource:ethanol', 100],
  ['sunflower', { item: 'minecraft:sunflower' }, 'hbm1201resource:sunfloweroil', 100],
  ['wheat_seeds', { item: 'minecraft:wheat_seeds' }, 'hbm1201resource:seedslurry', 50],
  ['vine', { item: 'minecraft:vine' }, 'hbm1201resource:seedslurry', 100],
  ['grass', { item: 'minecraft:grass' }, 'hbm1201resource:seedslurry', 100],
  ['fern', { item: 'minecraft:fern' }, 'hbm1201resource:seedslurry', 100],
  ['fish', { tag: 'minecraft:fishes' }, 'hbm1201resource:fishoil', 100],
  ['dandelion', { item: 'minecraft:dandelion' }, 'hbm1201resource:ethanol', 100],
  ['poppy', { item: 'minecraft:poppy' }, 'hbm1201resource:ethanol', 50]
];

// fluid -> [amount, item id, count]
const SOLIDIFICATION = [
  ['water', 'minecraft:water', 1000, 'minecraft:ice', 1],
  ['lava', 'minecraft:lava', 1000, 'minecraft:obsidian', 1],
  ['mercury', 'hbm1201resource:mercury', 125, 'hbm1201resource:ingot_mercury', 1],
  ['enderjuice', 'hbm1201resource:enderjuice', 100, 'minecraft:ender_pearl', 1],
  ['watz', 'hbm1201resource:watz', 1000, 'hbm1201resource:ingot_mud', 1],
  ['redmud', 'hbm1201resource:redmud', 450, 'minecraft:iron_ingot', 1],
  ['sodium', 'hbm1201resource:sodium', 100, 'hbm1201resource:powder_sodium', 1],
  ['lead', 'hbm1201resource:lead', 100, 'hbm1201resource:ingot_lead', 1],
  ['slop', 'hbm1201resource:slop', 250, 'hbm1201resource:ore_oil_sand', 1],
  ['oil', 'hbm1201resource:oil', 200, 'hbm1201resource:oil_tar', 1],
  ['crackoil', 'hbm1201resource:crackoil', 200, 'hbm1201resource:oil_tar', 1],
  ['coaloil', 'hbm1201resource:coaloil', 200, 'hbm1201resource:oil_tar', 1],
  ['heavyoil', 'hbm1201resource:heavyoil', 150, 'hbm1201resource:oil_tar', 1],
  ['heavyoil_vacuum', 'hbm1201resource:heavyoil_vacuum', 150, 'hbm1201resource:oil_tar', 1],
  ['bitumen', 'hbm1201resource:bitumen', 100, 'hbm1201resource:oil_tar', 1],
  ['coalcreosote', 'hbm1201resource:coalcreosote', 200, 'hbm1201resource:oil_tar', 1],
  ['woodoil', 'hbm1201resource:woodoil', 1000, 'hbm1201resource:oil_tar', 1],
  ['lubricant', 'hbm1201resource:lubricant', 100, 'hbm1201resource:oil_tar', 1]
];

const json = (value) => JSON.stringify(value, null, 2) + '\n';

for (const [name, input, fluid, amount] of LIQUEFACTION) {
  const body = {
    type: 'hbm1201machine:liquefaction',
    input,
    output: { fluid, amount }
  };
  fs.writeFileSync(path.join(OUT, `liquefaction_${name}.json`), json(body));
}
for (const [name, fluid, amount, item, count] of SOLIDIFICATION) {
  const body = {
    type: 'hbm1201machine:solidification',
    input: { fluid, amount },
    output: { item, count }
  };
  fs.writeFileSync(path.join(OUT, `solidification_${name}.json`), json(body));
}
console.log(`liquefaction=${LIQUEFACTION.length} solidification=${SOLIDIFICATION.length}`);
