// Generate coker recipe JSON from the old CokerRecipes table.
// Auto amounts were computed with the old formula:
//   mB = trunc(820_000 * 1000 / max(flammable, combustible)), rounded down by magnitude;
//   byproduct = max(10, mB / 10).
// Explicit recipes use the old values. The old calcium_solution/vitriol recipes are included now
// that powder_calcium/powder_iron exist in the resource module.
import fs from 'node:fs';

const OUT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/hbm1.20.1_machine/hbm1201machine/' +
  'src/main/resources/data/hbm1201machine/recipes';
const NS = 'hbm1201resource';
const PETCOKE = `${NS}:coke_petroleum`;

// [input, amount, outputId, outputCount, byproductId|null, byproductAmount]
const recipes = [
  ['heavyoil', 16000, PETCOKE, 1, 'oil_coker', 1600],
  ['smear', 16000, PETCOKE, 1, 'oil_coker', 1600],
  ['heatingoil', 5400, PETCOKE, 1, 'oil_coker', 540],
  ['reclaimed', 4100, PETCOKE, 1, 'naphtha_coker', 410],
  ['naphtha', 4100, PETCOKE, 1, 'naphtha_coker', 410],
  ['naphtha_crack', 4100, PETCOKE, 1, 'naphtha_coker', 410],
  ['diesel', 1600, PETCOKE, 1, 'naphtha_coker', 160],
  ['diesel_crack', 1800, PETCOKE, 1, 'gas_coker', 180],
  ['lightoil', 1600, PETCOKE, 1, 'gas_coker', 160],
  ['lightoil_crack', 1600, PETCOKE, 1, 'gas_coker', 160],
  ['biofuel', 2000, PETCOKE, 1, 'gas_coker', 200],
  ['aromatics', 32000, PETCOKE, 1, 'gas_coker', 3200],
  ['bitumen', 16000, PETCOKE, 1, 'oil_coker', 1600],
  ['lubricant', 12000, PETCOKE, 1, 'oil_coker', 1200],
  ['redmud', 450, 'minecraft:iron_ingot', 1, 'mercury', 50],
  ['sourgas', 1000, `${NS}:sulfur`, 1, 'gas_coker', 150],
  ['slop', 1000, `${NS}:powder_limestone`, 1, 'colloid', 250],
  ['watz', 4000, `${NS}:ingot_mud`, 4, null, 0],
  ['calcium_solution', 125, `${NS}:powder_calcium`, 1, 'spentsteam', 100],
  ['vitriol', 4000, `${NS}:powder_iron`, 1, 'sulfuric_acid', 500],
];

fs.mkdirSync(OUT, { recursive: true });
for (const [input, amount, output, count, byproduct, byAmount] of recipes) {
  const json = {
    type: 'hbm1201machine:coker',
    input: `${NS}:${input}`,
    inputAmount: amount,
    output: { item: output, count },
  };
  if (byproduct) json.byproduct = { fluid: `${NS}:${byproduct}`, amount: byAmount };
  const file = `${OUT}/coker_${input}.json`;
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
  console.log(file);
}
