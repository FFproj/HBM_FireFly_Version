#!/usr/bin/env node
// 868e: plant_dead/flower variants, two-block plant_tall and three-part plant_reeds.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const NS = 'hbm1201nuclear';

function write(file, value) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
}

function crossModel(texture) {
  return { parent: 'minecraft:block/cross', textures: { cross: texture } };
}

// plant_dead 0..4
for (let i = 0; i < 5; i++) {
  write(path.join(RES, 'assets', NS, 'models/block', `plant_dead_${i}.json`),
    crossModel(`${NS}:block/plant_dead_${i}`));
}
write(path.join(RES, 'assets', NS, 'blockstates/plant_dead.json'), {
  variants: Object.fromEntries(Array.from({ length: 5 }, (_, i) =>
    [`variant=${i}`, { model: `${NS}:block/plant_dead_${i}` }])),
});
write(path.join(RES, 'assets', NS, 'models/item/plant_dead.json'),
  { parent: `${NS}:block/plant_dead_0` });

// plant_flower 0..5
for (let i = 0; i < 6; i++) {
  write(path.join(RES, 'assets', NS, 'models/block', `plant_flower_${i}.json`),
    crossModel(`${NS}:block/plant_flower_${i}`));
}
write(path.join(RES, 'assets', NS, 'blockstates/plant_flower.json'), {
  variants: Object.fromEntries(Array.from({ length: 6 }, (_, i) =>
    [`variant=${i}`, { model: `${NS}:block/plant_flower_${i}` }])),
});
write(path.join(RES, 'assets', NS, 'models/item/plant_flower.json'),
  { parent: `${NS}:block/plant_flower_0` });

// plant_tall: 4 variants x lower/upper
const tallVariants = {};
for (let v = 0; v < 4; v++) {
  for (const half of ['lower', 'upper']) {
    const id = `plant_tall_${v}_${half}`;
    write(path.join(RES, 'assets', NS, 'models/block', `${id}.json`),
      crossModel(`${NS}:block/${id}`));
    tallVariants[`half=${half},variant=${v}`] = { model: `${NS}:block/${id}` };
  }
}
write(path.join(RES, 'assets', NS, 'blockstates/plant_tall.json'),
  { variants: tallVariants });
write(path.join(RES, 'assets', NS, 'models/item/plant_tall.json'),
  { parent: `${NS}:block/plant_tall_0_lower` });

// plant_reeds: 3 parts
const reedParts = ['bottom', 'mid', 'top'];
for (let i = 0; i < 3; i++) {
  write(path.join(RES, 'assets', NS, 'models/block', `plant_reeds_${reedParts[i]}.json`),
    crossModel(`${NS}:block/plant_reeds_${reedParts[i]}`));
}
write(path.join(RES, 'assets', NS, 'blockstates/plant_reeds.json'), {
  variants: {
    'part=0': { model: `${NS}:block/plant_reeds_bottom` },
    'part=1': { model: `${NS}:block/plant_reeds_mid` },
    'part=2': { model: `${NS}:block/plant_reeds_top` },
  },
});
write(path.join(RES, 'assets', NS, 'models/item/plant_reeds.json'),
  { parent: `${NS}:block/plant_reeds_bottom` });

console.log('[plant-variants] dead=5 flower=6 tall=8 reeds=3');
