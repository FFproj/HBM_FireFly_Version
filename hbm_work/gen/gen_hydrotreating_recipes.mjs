// Generate hydrotreater recipe JSON from the old HydrotreatingRecipes table (all 6).
// Old format: 100 mB input + hydrogen (pressure 1) -> desulfated product + sour gas.
import fs from 'node:fs';

const OUT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/hbm1.20.1_machine/hbm1201machine/' +
  'src/main/resources/data/hbm1201machine/recipes';
const NS = 'hbm1201resource';
const fluidId = id => `${NS}:${id}`;

const recipes = [
  { input: 'oil',               hydrogen: 5,  out1: ['oil_ds', 90],           out2: ['sourgas', 15] },
  { input: 'crackoil',          hydrogen: 5,  out1: ['crackoil_ds', 90],      out2: ['sourgas', 15] },
  { input: 'gas',               hydrogen: 5,  out1: ['petroleum', 80],        out2: ['sourgas', 15] },
  { input: 'diesel_crack',      hydrogen: 10, out1: ['diesel', 80],           out2: ['sourgas', 30] },
  { input: 'diesel_crack_reform', hydrogen: 10, out1: ['diesel_reform', 80],  out2: ['sourgas', 30] },
  { input: 'coaloil',           hydrogen: 10, out1: ['coalgas', 80],          out2: ['sourgas', 15] },
];

fs.mkdirSync(OUT, { recursive: true });
for (const r of recipes) {
  const json = {
    type: 'hbm1201machine:hydrotreating',
    input: fluidId(r.input),
    inputAmount: 100,
    hydrogen: r.hydrogen,
    hydrogenPressure: 1,
    output1: { fluid: fluidId(r.out1[0]), amount: r.out1[1] },
    output2: { fluid: fluidId(r.out2[0]), amount: r.out2[1] },
  };
  const file = `${OUT}/hydrotreating_${r.input}.json`;
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
  console.log(file);
}
