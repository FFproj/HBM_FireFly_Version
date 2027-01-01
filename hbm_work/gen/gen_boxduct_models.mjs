// Generate the 3 material × 5 size legacy box duct as multipart JSON.
// Geometry follows 1.7 FluidDuctBox: lower=0.125+size*0.0625, junction=lower-0.0625.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(process.argv[2] ?? '.');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const OUT_MODEL = path.join(RES, 'models/block');
const OUT_ITEM = path.join(RES, 'models/item');
const OUT_BS = path.join(RES, 'blockstates');
fs.mkdirSync(OUT_MODEL, { recursive: true });
fs.mkdirSync(OUT_ITEM, { recursive: true });

const MATERIALS = ['silver', 'copper', 'white'];
const SIZES = [0, 1, 2, 3, 4];
const FACES = ['north', 'east', 'south', 'west', 'up', 'down'];

function boxModel(texture, from, to) {
  return {
    textures: { particle: `hbm1201machine:block/${texture}`, all: `hbm1201machine:block/${texture}` },
    elements: [{
      from,
      to,
      faces: Object.fromEntries(FACES.map((f) => [f, { texture: '#all' }])),
    }],
  };
}

function writeModel(name, json) {
  fs.writeFileSync(path.join(OUT_MODEL, `${name}.json`), JSON.stringify(json, null, 2) + '\n');
}

for (const material of MATERIALS) {
  for (const size of SIZES) {
    const id = `fluid_duct_box_${material}_${size}`;
    const lower = 0.125 + size * 0.0625;
    const upper = 1 - lower;
    const jLower = 0.0625 + size * 0.0625;
    const jUpper = 1 - jLower;
    const junction = `boxduct_${material}_junction_${size}`;
    const straight = `boxduct_${material}_straight`;

    // core: 1.7 junction cube
    writeModel(`boxduct_${material}_${size}_core`,
      boxModel(junction, [jLower * 16, jLower * 16, jLower * 16], [jUpper * 16, jUpper * 16, jUpper * 16]));

    // one box per arm, from the junction edge to the block edge
    const arms = {
      north: boxModel(straight, [lower * 16, lower * 16, 0], [upper * 16, upper * 16, jLower * 16]),
      south: boxModel(straight, [lower * 16, lower * 16, jUpper * 16], [upper * 16, upper * 16, 16]),
      west: boxModel(straight, [0, lower * 16, lower * 16], [jLower * 16, upper * 16, upper * 16]),
      east: boxModel(straight, [jUpper * 16, lower * 16, lower * 16], [16, upper * 16, upper * 16]),
      down: boxModel(straight, [lower * 16, 0, lower * 16], [upper * 16, jLower * 16, upper * 16]),
      up: boxModel(straight, [lower * 16, jUpper * 16, lower * 16], [upper * 16, 16, upper * 16]),
    };
    for (const [face, model] of Object.entries(arms)) {
      writeModel(`boxduct_${material}_${size}_${face}`, model);
    }

    const multipart = [{ apply: { model: `hbm1201machine:block/boxduct_${material}_${size}_core` } }];
    for (const face of FACES) {
      multipart.push({
        when: { [face]: 'true' },
        apply: { model: `hbm1201machine:block/boxduct_${material}_${size}_${face}` },
      });
    }
    fs.writeFileSync(path.join(OUT_BS, `${id}.json`),
      JSON.stringify({ multipart }, null, 2) + '\n');

    fs.writeFileSync(path.join(OUT_ITEM, `${id}.json`), JSON.stringify({
      parent: 'minecraft:item/generated',
      textures: { layer0: `hbm1201machine:block/${straight}` },
    }, null, 2) + '\n');
  }
}

// Old FluidDuctBoxExhaust: five sizes, one exhaust texture set.
for (const size of SIZES) {
  const id = `fluid_duct_exhaust_${size}`;
  const lower = 0.125 + size * 0.0625;
  const upper = 1 - lower;
  const jLower = 0.0625 + size * 0.0625;
  const jUpper = 1 - jLower;
  const junction = `boxduct_exhaust_junction_${size}`;
  const straight = 'boxduct_exhaust_straight';

  writeModel(`boxduct_exhaust_${size}_core`,
    boxModel(junction, [jLower * 16, jLower * 16, jLower * 16], [jUpper * 16, jUpper * 16, jUpper * 16]));
  const arms = {
    north: boxModel(straight, [lower * 16, lower * 16, 0], [upper * 16, upper * 16, jLower * 16]),
    south: boxModel(straight, [lower * 16, lower * 16, jUpper * 16], [upper * 16, upper * 16, 16]),
    west: boxModel(straight, [0, lower * 16, lower * 16], [jLower * 16, upper * 16, upper * 16]),
    east: boxModel(straight, [jUpper * 16, lower * 16, lower * 16], [16, upper * 16, upper * 16]),
    down: boxModel(straight, [lower * 16, 0, lower * 16], [upper * 16, jLower * 16, upper * 16]),
    up: boxModel(straight, [lower * 16, jUpper * 16, lower * 16], [upper * 16, 16, upper * 16]),
  };
  for (const [face, model] of Object.entries(arms)) {
    writeModel(`boxduct_exhaust_${size}_${face}`, model);
  }
  const multipart = [{ apply: { model: `hbm1201machine:block/boxduct_exhaust_${size}_core` } }];
  for (const face of FACES) {
    multipart.push({
      when: { [face]: 'true' },
      apply: { model: `hbm1201machine:block/boxduct_exhaust_${size}_${face}` },
    });
  }
  fs.writeFileSync(path.join(OUT_BS, `${id}.json`), JSON.stringify({ multipart }, null, 2) + '\n');
  fs.writeFileSync(path.join(OUT_ITEM, `${id}.json`), JSON.stringify({
    parent: 'minecraft:item/generated',
    textures: { layer0: `hbm1201machine:block/${straight}` },
  }, null, 2) + '\n');
}
// Old PowerCableBox: five sizes, no wider junction (jLower = lower).
for (const size of SIZES) {
  const id = `red_cable_box_${size}`;
  const lower = 0.125 + size * 0.0625;
  const upper = 1 - lower;
  const straight = 'boxduct_cable_straight';
  const junction = 'boxduct_cable_junction';

  writeModel(`red_cable_box_${size}_core`,
    boxModel(junction, [lower * 16, lower * 16, lower * 16], [upper * 16, upper * 16, upper * 16]));
  const arms = {
    north: boxModel(straight, [lower * 16, lower * 16, 0], [upper * 16, upper * 16, lower * 16]),
    south: boxModel(straight, [lower * 16, lower * 16, upper * 16], [upper * 16, upper * 16, 16]),
    west: boxModel(straight, [0, lower * 16, lower * 16], [lower * 16, upper * 16, upper * 16]),
    east: boxModel(straight, [upper * 16, lower * 16, lower * 16], [16, upper * 16, upper * 16]),
    down: boxModel(straight, [lower * 16, 0, lower * 16], [upper * 16, lower * 16, upper * 16]),
    up: boxModel(straight, [lower * 16, upper * 16, lower * 16], [upper * 16, 16, upper * 16]),
  };
  for (const [face, model] of Object.entries(arms)) {
    writeModel(`red_cable_box_${size}_${face}`, model);
  }
  const multipart = [{ apply: { model: `hbm1201machine:block/red_cable_box_${size}_core` } }];
  for (const face of FACES) {
    multipart.push({
      when: { [face]: 'true' },
      apply: { model: `hbm1201machine:block/red_cable_box_${size}_${face}` },
    });
  }
  fs.writeFileSync(path.join(OUT_BS, `${id}.json`), JSON.stringify({ multipart }, null, 2) + '\n');
  fs.writeFileSync(path.join(OUT_ITEM, `${id}.json`), JSON.stringify({
    parent: 'minecraft:item/generated',
    textures: { layer0: `hbm1201machine:block/${straight}` },
  }, null, 2) + '\n');
}
console.log('boxduct: 15 blocks, 105 multipart models; exhaust: 5 blocks, 35 models; cable box: 5 blocks, 35 models');
