// Generate electrolyser fluid recipe JSON from the old ElectrolyserFluidRecipes table (all 8).
// Vitriol/redmud/alumina use fluids and byproducts that are already ported.
import fs from 'node:fs';

const OUT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/hbm1.20.1_machine/hbm1201machine/' +
  'src/main/resources/data/hbm1201machine/recipes';
const NS = 'hbm1201resource';
// Old Fluids.WATER maps to vanilla water; the resource module deliberately does not register
// hbm1201resource:water (ModFluids skips water/lava).
const fluidId = id => id === 'water' ? 'minecraft:water' : `${NS}:${id}`;

const recipes = [
  {
    input: 'water', amount: 2000, duration: 10,
    out1: ['hydrogen', 200], out2: ['oxygen', 200], by: [],
  },
  {
    input: 'heavywater', amount: 2000, duration: 10,
    out1: ['deuterium', 200], out2: ['oxygen', 200], by: [],
  },
  {
    input: 'vitriol', amount: 1000, duration: 20,
    out1: ['sulfuric_acid', 500], out2: ['chlorine', 500],
    by: [['powder_iron', 1], ['ingot_mercury', 1]],
  },
  {
    input: 'slop', amount: 1000, duration: 20,
    out1: ['mercury', 250], out2: null,
    by: [['niter', 2], ['powder_limestone', 2], ['sulfur', 1]],
  },
  {
    input: 'redmud', amount: 450, duration: 20,
    out1: ['mercury', 150], out2: ['lye', 50],
    by: [['powder_titanium', 3], ['powder_iron', 3], ['powder_aluminium', 2]],
  },
  {
    input: 'alumina', amount: 200, duration: 40,
    out1: ['carbondioxide', 100], out2: null,
    by: [['powder_aluminium', 7], ['fluorite', 2]],
  },
  {
    input: 'potassium_chloride', amount: 250, duration: 20,
    out1: ['chlorine', 125], out2: null, by: [['dust', 1]],
  },
  {
    input: 'calcium_chloride', amount: 250, duration: 20,
    out1: ['chlorine', 125], out2: ['calcium_solution', 125], by: [],
  },
];

fs.mkdirSync(OUT, { recursive: true });
for (const r of recipes) {
  const json = {
    type: 'hbm1201machine:electrolysis',
    input: fluidId(r.input),
    inputAmount: r.amount,
    duration: r.duration,
    output1: { fluid: fluidId(r.out1[0]), amount: r.out1[1] },
  };
  if (r.out2) json.output2 = { fluid: fluidId(r.out2[0]), amount: r.out2[1] };
  if (r.by.length) json.byproducts = r.by.map(([id, count]) => ({ item: `${NS}:${id}`, count }));
  const file = `${OUT}/electrolysis_${r.input}.json`;
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
  console.log(file);
}
