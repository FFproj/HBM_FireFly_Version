#!/usr/bin/env node
// A4-2 mixer recipes from the old MixerRecipes table. Only entries whose fluids/items exist in
// the current port are emitted; skipped entries are listed in 分析/154_A4_mixer批次.md.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OUT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes');
fs.mkdirSync(OUT, { recursive: true });

// [name, outputFluid, outputAmount, duration, input1?, input2?, solid?, solidCount?]
const F = (id, amount) => ({ fluid: `hbm1201resource:${id}`, amount });
const W = (amount) => ({ fluid: 'minecraft:water', amount });
const I = (id) => ({ item: `hbm1201resource:${id}` });
const T = (id) => ({ tag: id });

const RECIPES = [
  ['coolant', 'coolant', 2000, 50, W(1800), null, I('niter'), 1],
  ['cryogel', 'cryogel', 2000, 50, F('coolant', 1800), null, I('powder_ice'), 1],
  ['nitan', 'nitan', 1000, 50, F('kerosene', 600), F('mercury', 200), I('powder_nitan_mix'), 1],
  ['fracsol_sulfuric', 'fracsol', 1000, 20, F('sulfuric_acid', 900), F('petroleum', 100), null, 0],
  ['fracsol_water', 'fracsol', 1000, 20, W(1000), F('petroleum', 100), I('powder_sulfur'), 1],
  ['enderjuice', 'enderjuice', 100, 100, F('xpjuice', 500), null, I('fragment_diamond'), 1],
  ['salient', 'salient', 1000, 20, F('seedslurry', 500), F('blood', 500), null, 0],
  ['colloid', 'colloid', 500, 20, W(500), null, I('dust'), 1],
  ['phosgene', 'phosgene', 1000, 20, F('unsaturateds', 500), F('chlorine', 500), null, 0],
  ['mustardgas', 'mustardgas', 1000, 20, F('reformgas', 750), F('chlorine', 250), I('powder_sulfur'), 1],
  ['egg', 'egg', 1000, 50, F('radiosolvent', 500), null, { item: 'minecraft:egg' }, 1],
  ['fishoil', 'fishoil', 100, 50, null, null, T('minecraft:fishes'), 1],
  ['sunfloweroil', 'sunfloweroil', 100, 50, null, null, { item: 'minecraft:sunflower' }, 1],
  ['fullerene', 'fullerene', 250, 50, F('radiosolvent', 500), null, I('powder_ash_soot'), 1],
  ['solvent_naphtha', 'solvent', 1000, 50, F('naphtha', 500), F('aromatics', 500), null, 0],
  ['solvent_naphtha_crack', 'solvent', 1000, 50, F('naphtha_crack', 500), F('aromatics', 500), null, 0],
  ['solvent_naphtha_ds', 'solvent', 1000, 50, F('naphtha_ds', 500), F('aromatics', 500), null, 0],
  ['solvent_naphtha_coker', 'solvent', 1000, 50, F('naphtha_coker', 500), F('aromatics', 500), null, 0],
  ['sulfuric_acid', 'sulfuric_acid', 500, 50, F('peroxide', 800), null, I('powder_sulfur'), 1],
  ['nitric_acid', 'nitric_acid', 1000, 50, F('sulfuric_acid', 500), null, I('niter'), 1],
  ['radiosolvent', 'radiosolvent', 1000, 50, F('reformgas', 750), F('chlorine', 250), null, 0],
  ['petroil', 'petroil', 1000, 30, F('reclaimed', 800), F('lubricant', 200), null, 0],
  ['lubricant_heating', 'lubricant', 1000, 20, F('heatingoil', 500), F('unsaturateds', 500), null, 0],
  ['lubricant_fish', 'lubricant', 1000, 20, F('fishoil', 800), F('ethanol', 200), null, 0],
  ['lubricant_sunflower', 'lubricant', 1000, 20, F('sunfloweroil', 800), F('ethanol', 200), null, 0],
  ['biofuel_fish', 'biofuel', 250, 20, F('fishoil', 500), F('woodoil', 500), null, 0],
  ['biofuel_sunflower', 'biofuel', 200, 20, F('sunfloweroil', 500), F('woodoil', 500), null, 0],
  ['nitroglycerin_petroleum', 'nitroglycerin', 1000, 20, F('petroleum', 1000), F('nitric_acid', 1000), null, 0],
  ['nitroglycerin_fish', 'nitroglycerin', 1000, 20, F('fishoil', 500), F('nitric_acid', 500), null, 0],
  ['thorium_salt', 'thorium_salt', 1000, 30, F('chlorine', 1000), null, I('powder_thorium'), 1],
  ['syngas', 'syngas', 1000, 50, F('coaloil', 500), F('steam', 500), null, 0],
  ['oxyhydrogen_air', 'oxyhydrogen', 1000, 50, F('hydrogen', 500), F('air', 2000), null, 0],
  ['oxyhydrogen_oxygen', 'oxyhydrogen', 1000, 50, F('hydrogen', 500), F('oxygen', 500), null, 0],
  ['diesel_reform', 'diesel_reform', 1000, 50, F('diesel', 900), F('reformate', 100), null, 0],
  ['diesel_crack_reform', 'diesel_crack_reform', 1000, 50, F('diesel_crack', 900), F('reformate', 100), null, 0],
  ['kerosene_reform', 'kerosene_reform', 1000, 50, F('kerosene', 900), F('reformate', 100), null, 0],
  ['perfluoromethyl', 'perfluoromethyl', 1000, 20, F('petroleum', 1000), F('unsaturateds', 500), I('powder_fluorite'), 1],
  ['bitumen', 'bitumen', 50, 20, null, null, I('oil_tar'), 1],
  ['alumina', 'alumina', 200, 40, F('sodium_aluminate', 150), null, I('powder_fluorite'), 3]
];

const json = (v) => JSON.stringify(v, null, 2) + '\n';
for (const [name, output, outputAmount, duration, input1, input2, solid, solidCount] of RECIPES) {
  const body = {
    type: 'hbm1201machine:mixer',
    output: { fluid: `hbm1201resource:${output}`, amount: outputAmount, duration }
  };
  if (input1) body.input1 = input1;
  if (input2) body.input2 = input2;
  if (solid) { body.solid = solid; body.solidCount = solidCount; }
  fs.writeFileSync(path.join(OUT, `mixer_${name}.json`), json(body));
}
console.log(`mixer recipes=${RECIPES.length}`);
