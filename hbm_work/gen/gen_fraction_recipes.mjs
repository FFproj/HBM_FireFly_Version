#!/usr/bin/env node
// Generate fraction-tower recipe JSON (19 entries) from the old FractionRecipes table.
// Run from project root: node hbm_work/gen/gen_fraction_recipes.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OUT = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes');
const TSV = path.join(ROOT, 'hbm_work/ports/fraction_recipes.tsv');
const NS = 'hbm1201resource';

// Old FractionRecipes defaults (input -> two outputs). Amounts are per 100 mB.
const RECIPES = [
  ['heavyoil', [['bitumen', 30], ['smear', 70]]],
  ['heavyoil_vacuum', [['smear', 40], ['heatingoil_vacuum', 60]]],
  ['smear', [['heatingoil', 60], ['lubricant', 40]]],
  ['naphtha', [['heatingoil', 40], ['diesel', 60]]],
  ['naphtha_ds', [['xylene', 60], ['diesel_reform', 40]]],
  ['naphtha_crack', [['heatingoil', 30], ['diesel_crack', 70]]],
  ['lightoil', [['diesel', 40], ['kerosene', 60]]],
  ['lightoil_ds', [['diesel_reform', 60], ['kerosene_reform', 40]]],
  ['lightoil_crack', [['kerosene', 70], ['petroleum', 30]]],
  ['coaloil', [['coalgas', 30], ['oil', 70]]],
  ['coalcreosote', [['coaloil', 10], ['bitumen', 90]]],
  ['reformate', [['aromatics', 40], ['xylene', 60]]],
  ['lightoil_vacuum', [['kerosene', 70], ['reformgas', 30]]],
  ['egg', [['cholesterol', 50], ['radiosolvent', 50]]],
  ['oil_coker', [['crackoil', 30], ['heatingoil', 70]]],
  ['naphtha_coker', [['naphtha_crack', 75], ['lightoil_crack', 25]]],
  ['gas_coker', [['aromatics', 25], ['carbondioxide', 75]]],
  ['chlorocalcite_mix', [['chlorocalcite_cleaned', 50], ['colloid', 50]]],
  ['bauxite_solution', [['redmud', 50], ['sodium_aluminate', 50]]]
];

fs.mkdirSync(OUT, { recursive: true });
const rows = ['input\tout1\tamount1\tout2\tamount2'];
for (const [input, outputs] of RECIPES) {
  const json = {
    type: 'hbm1201machine:fraction',
    input: `${NS}:${input}`,
    inputAmount: 100,
    outputs: outputs.map(([fluid, amount]) => ({ fluid: `${NS}:${fluid}`, amount }))
  };
  const file = path.join(OUT, `fraction_${input}.json`);
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
  rows.push(`${input}\t${outputs[0][0]}\t${outputs[0][1]}\t${outputs[1][0]}\t${outputs[1][1]}`);
}
fs.mkdirSync(path.dirname(TSV), { recursive: true });
fs.writeFileSync(TSV, rows.join('\n') + '\n');
console.log(`wrote ${RECIPES.length} recipes to ${OUT}`);
console.log(`wrote ${TSV}`);
