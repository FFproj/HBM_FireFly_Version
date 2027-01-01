#!/usr/bin/env node
// A4-4a chemical plant recipes (old ChemicalPlantRecipes). Only entries whose items/fluids exist
// in the current port are emitted; the skipped remainder is listed in 分析/157.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OUT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes/chemical_plant');
fs.mkdirSync(OUT, { recursive: true });

const fluid = (id, amount) => ({
  fluid: id.includes(':') ? id : `hbm1201resource:${id}`, amount
});
// Vanilla water/lava are the port's canonical water/lava (mixer/boilers use minecraft:water).
const W = (amount) => ({ fluid: 'minecraft:water', amount });
const L = (amount) => ({ fluid: 'minecraft:lava', amount });
const item = (id, count = 1) => ({
  item: id.includes(':') ? id : `hbm1201resource:${id}`, count
});
const items = (ids, count = 1) => ({
  items: ids.map((id) => id.includes(':') ? id : `hbm1201resource:${id}`), count
});
// Tag-based ingredient; keeps ore-dictionary-style matching across datapacks.
const tag = (id, count = 1) => ({ ingredient: { tag: id }, count });

// [name, duration, power, itemInputs, fluidInputs, itemOutputs, fluidOutputs]
const RECIPES = [
  ['hydrogen', 20, 400, [tag('minecraft:coals')], [W(8000)], [], [fluid('hydrogen', 500)]],
  ['hydrogencoke', 20, 400, [tag('hbm1201machine:chemplant/coke')], [W(8000)], [], [fluid('hydrogen', 500)]],
  ['oxygen', 20, 400, [], [fluid('air', 8000)], [], [fluid('oxygen', 500)]],
  ['xenon', 300, 1000, [], [fluid('air', 16000)], [], [fluid('xenon', 50)]],
  ['xenonoxy', 20, 1000, [], [fluid('air', 8000), fluid('oxygen', 250)], [], [fluid('xenon', 50)]],
  ['co2', 60, 100, [], [fluid('gas', 1000)], [], [fluid('carbondioxide', 1000)]],
  ['ethanol', 50, 100, [item('minecraft:sugar', 10)], [], [], [fluid('ethanol', 1000)]],
  ['biofuel', 60, 100, [], [fluid('biogas', 1500), fluid('ethanol', 250)], [], [fluid('biofuel', 1000)]],
  ['reoil', 40, 100, [], [fluid('smear', 1000)], [], [fluid('reclaimed', 800)]],
  ['gasoline', 40, 100, [], [fluid('naphtha', 1000)], [], [fluid('gasoline', 800)]],
  ['coallube', 40, 100, [], [fluid('coalcreosote', 1000)], [], [fluid('lubricant', 1000)]],
  ['heavylube', 40, 100, [], [fluid('heavyoil', 2000)], [], [fluid('lubricant', 1000)]],
  ['cobble', 20, 100, [], [W(1000), L(25)], [item('minecraft:cobblestone')], []],
  ['stone', 60, 500, [], [W(1000), L(25), fluid('air', 4000)], [item('minecraft:stone')], []],
  ['obsidian', 60, 500, [], [W(1000), L(500), fluid('air', 4000)], [item('minecraft:obsidian')], []],
  ['aggregate', 320, 500, [item('minecraft:cobblestone', 16)], [], [item('minecraft:gravel', 8), item('minecraft:sand', 8)], []],
  ['liquidconk', 100, 100, [item('powder_cement', 1), item('minecraft:gravel', 8), item('minecraft:sand', 8)], [W(2000)], [], [fluid('concrete', 16000)]],
  ['bakelite', 100, 100, [], [fluid('aromatics', 500), fluid('petroleum', 500)], [item('ingot_bakelite')], []],
  ['hardplastic', 100, 1000, [], [fluid('xylene', 500), fluid('phosgene', 500)], [item('ingot_pc')], []],
  ['kevlar', 60, 300, [], [fluid('aromatics', 200), fluid('nitric_acid', 100), fluid('chlorine', 100)], [item('plate_kevlar', 4)], []],
  ['peroxide', 50, 100, [], [W(1000)], [], [fluid('peroxide', 1000)]],
  ['birkeland', 200, 5000, [], [fluid('air', 8000), W(2000)], [], [fluid('nitric_acid', 1000)]],
  ['coltancleaning', 60, 100, [item('powder_coltan_ore', 2), item('powder_coal', 1)], [fluid('peroxide', 250), fluid('hydrogen', 500)], [item('powder_coltan'), item('powder_niobium_tiny'), item('dust')], [W(500)]],
  ['coltancrystal', 80, 100, [], [fluid('pain', 1000), fluid('peroxide', 500)], [item('gem_tantalium'), item('dust', 3)], [W(250)]],
  ['napalm', 40, 100, [item('canister_empty')], [fluid('gasoline', 100), fluid('aromatics', 50)], [item('canister_napalm')], []],
  ['dhc', 400, 500, [], [fluid('deuterium', 500), fluid('reformgas', 250), fluid('syngas', 250)], [], [fluid('dhc', 500)]],
  ['epearl', 100, 300, [item('powder_diamond')], [fluid('xpjuice', 500)], [], [fluid('enderjuice', 100)]],
  ['oilelectrodes', 600, 100, [], [fluid('heatingoil', 4000)], [item('arc_electrode_graphite')], []],
  ['lubeelectrodes', 600, 100, [], [fluid('lubricant', 8000)], [item('arc_electrode_graphite')], []]
];

const json = (value) => JSON.stringify(value, null, 2) + '\n';
for (const [name, duration, power, itemInputs, fluidInputs, itemOutputs, fluidOutputs] of RECIPES) {
  const body = {
    type: 'hbm1201machine:chemical_plant',
    duration,
    power,
    item_inputs: itemInputs,
    fluid_inputs: fluidInputs,
    item_outputs: itemOutputs,
    fluid_outputs: fluidOutputs
  };
  fs.writeFileSync(path.join(OUT, `chemplant_${name}.json`), json(body));
}
console.log(`chemical plant recipes=${RECIPES.length}`);
