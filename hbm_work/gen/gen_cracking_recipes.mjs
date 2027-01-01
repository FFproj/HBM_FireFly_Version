// Generate catalytic cracking recipe JSON from the old CrackingRecipes table.
import fs from 'node:fs';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const NS = 'hbm1201resource';

// [input, output1, output2|null] — amounts per 100 mB input.
const recipes = [
  ['oil', ['crackoil', 80], ['petroleum', 20]],
  ['bitumen', ['oil', 80], ['aromatics', 20]],
  ['smear', ['naphtha', 60], ['petroleum', 40]],
  ['gas', ['petroleum', 30], ['unsaturateds', 20]],
  ['diesel', ['kerosene', 40], ['petroleum', 30]],
  ['diesel_crack', ['kerosene', 40], ['petroleum', 30]],
  ['kerosene', ['petroleum', 60], null],
  ['woodoil', ['heatingoil', 40], ['aromatics', 10]],
  ['xylene', ['aromatics', 80], ['petroleum', 20]],
  ['heatingoil_vacuum', ['heatingoil', 80], ['reformgas', 20]],
  ['reformate', ['unsaturateds', 40], ['reformgas', 60]],
  ['biogas', ['petroleum', 20], ['aromatics', 20]],
];

fs.mkdirSync(OUT, { recursive: true });
for (const [input, out1, out2] of recipes) {
  const json = {
    type: 'hbm1201machine:cracking',
    input: `${NS}:${input}`,
    inputAmount: 100,
    steamAmount: 200,
    output1: { fluid: `${NS}:${out1[0]}`, amount: out1[1] },
  };
  if (out2) json.output2 = { fluid: `${NS}:${out2[0]}`, amount: out2[1] };
  const file = `${OUT}/cracking_${input}.json`;
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
  console.log(file);
}
