// Generate catalytic reforming recipe JSON from the old ReformingRecipes table.
import fs from 'node:fs';

const OUT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/hbm1.20.1_machine/hbm1201machine/' +
  'src/main/resources/data/hbm1201machine/recipes';
const NS = 'hbm1201resource';

// [input, [out1, amount], [out2, amount], [out3, amount]] — per 100 mB input.
const recipes = [
  ['heatingoil', ['naphtha', 50], ['petroleum', 15], ['hydrogen', 10]],
  ['naphtha', ['reformate', 50], ['petroleum', 15], ['hydrogen', 10]],
  ['naphtha_crack', ['reformate', 50], ['aromatics', 10], ['hydrogen', 5]],
  ['naphtha_coker', ['reformate', 50], ['reformgas', 10], ['hydrogen', 5]],
  ['lightoil', ['aromatics', 50], ['reformgas', 10], ['hydrogen', 15]],
  ['lightoil_crack', ['aromatics', 50], ['reformgas', 5], ['hydrogen', 20]],
  ['petroleum', ['unsaturateds', 85], ['reformgas', 10], ['hydrogen', 5]],
  ['sourgas', ['sulfuric_acid', 75], ['petroleum', 10], ['hydrogen', 15]],
  ['cholesterol', ['estradiol', 50], ['reformgas', 35], ['hydrogen', 15]],
];

fs.mkdirSync(OUT, { recursive: true });
for (const [input, out1, out2, out3] of recipes) {
  const json = {
    type: 'hbm1201machine:reforming',
    input: `${NS}:${input}`,
    inputAmount: 100,
    output1: { fluid: `${NS}:${out1[0]}`, amount: out1[1] },
    output2: { fluid: `${NS}:${out2[0]}`, amount: out2[1] },
    output3: { fluid: `${NS}:${out3[0]}`, amount: out3[1] },
  };
  const file = `${OUT}/reforming_${input}.json`;
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
  console.log(file);
}
