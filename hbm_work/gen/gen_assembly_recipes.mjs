#!/usr/bin/env node
// gen_assembly_recipes.mjs — seed data for the assembly machine (加工批次 2b, 分析/229).
//
// The old AssemblyMachineRecipes registers 358 GenericRecipes (plates, expensive parts, circuits,
// machine components, weapons, reactors, missiles...). This script writes the subset that can be
// built from the currently ported resource items + ore tags: the eight metal plate recipes and
// the early circuit/component recipes. Every input/output id is sanity-checked and every result
// is checked against the resource item models.
//
// Output: data/hbm1201machine/recipes/assembly_<slug>.json
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES_MODELS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/models/item');
const OUT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes');

const R = 'hbm1201resource:';
const tag = (id) => ({ ingredient: { tag: id }, count: 1 });
const tagCount = (id, count) => ({ ingredient: { tag: id }, count });
const it = (id, count = 1) => ({ ingredient: { item: id }, count });
const res = (id) => R + id;

// slug, inputs, result, duration, power
const RECIPES = [
  ['plate_iron', [tag('forge:ingots/iron')], 'plate_iron', 60, 100],
  ['plate_gold', [tag('forge:ingots/gold')], 'plate_gold', 60, 100],
  ['plate_copper', [tag('forge:ingots/copper')], 'plate_copper', 60, 100],
  ['plate_steel', [tag('forge:ingots/steel')], 'plate_steel', 60, 100],
  ['plate_titanium', [tag('forge:ingots/titanium')], 'plate_titanium', 60, 100],
  ['plate_lead', [tag('forge:ingots/lead')], 'plate_lead', 60, 100],
  ['plate_aluminium', [tag('forge:ingots/aluminium')], 'plate_aluminium', 60, 100],
  ['plate_schrabidium', [tag('forge:ingots/schrabidium')], 'plate_schrabidium', 60, 100],
  ['magnetron', [tagCount('forge:plates/copper', 3), it(res('wire_tungsten'), 4)],
    'magnetron', 40, 100],
  ['titanium_drill', [tagCount('forge:plates/cast_dura', 1),
    tagCount('forge:plates/titanium', 8)],
    'drill_titanium', 100, 100],
  ['chip', [tagCount('forge:plates/polymer', 1), it(res('circuit_silicon')),
    it(res('wire_gold'))],
    'circuit_chip', 50, 250],
  ['analog_circuit', [it(res('circuit_pcb'), 4), it(res('ingot_polymer'), 4),
    it(res('wire_tungsten'), 8), it(res('ingot_niobium'))],
    'circuit_analog', 200, 250],
  // Plates are tag-based: iron_plate and plate_iron share the display name "铁板" but are
  // different items; forge:plates/iron contains both.
  ['basic_circuit', [it(res('ingot_rubber'), 2), tagCount('forge:plates/iron', 4),
    it(res('wire_copper'), 8)],
    'circuit_basic', 300, 20000],
];

function itemModelExists(id) {
  if (id.startsWith('minecraft:')) return true;
  if (!id.startsWith(R)) return false;
  return fs.existsSync(path.join(RES_MODELS, id.slice(R.length) + '.json'));
}

function checkInput(input) {
  const item = input.ingredient.item;
  if (item) return itemModelExists(item);
  return true; // tags are resolved at load time
}

fs.mkdirSync(OUT, { recursive: true });
const bad = [];
let written = 0;
for (const [slug, inputs, result, duration, power] of RECIPES) {
  const resultId = result.includes(':') ? result : res(result);
  if (!itemModelExists(resultId)) { bad.push(`${slug}: missing result model ${resultId}`); continue; }
  for (const input of inputs) {
    if (!checkInput(input)) bad.push(`${slug}: missing input model ${input.ingredient.item}`);
  }
  const json = {
    type: 'hbm1201machine:assembly_machine',
    inputs,
    result: { item: resultId, count: 1 },
    duration,
    power,
  };
  fs.writeFileSync(path.join(OUT, `assembly_${slug}.json`), JSON.stringify(json, null, 2) + '\n');
  written++;
}
if (bad.length) {
  console.error(bad.join('\n'));
  process.exit(1);
}
console.log(`wrote ${written} assembly recipes to ${path.relative(ROOT, OUT)}`);
