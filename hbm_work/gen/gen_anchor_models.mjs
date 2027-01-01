// Generate the six facing models for the legacy pipe anchors.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(process.argv[2] ?? '.');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const OUT_MODEL = path.join(RES, 'models/block');
const OUT_ITEM = path.join(RES, 'models/item');
const OUT_BS = path.join(RES, 'blockstates');
fs.mkdirSync(OUT_MODEL, { recursive: true });
fs.mkdirSync(OUT_ITEM, { recursive: true });

const FACES = ['up', 'down', 'north', 'south', 'west', 'east'];
const STUB = {
  up: [[4, 0, 4], [12, 4, 12]],
  down: [[4, 12, 4], [12, 16, 12]],
  north: [[4, 4, 0], [12, 12, 4]],
  south: [[4, 4, 12], [12, 12, 16]],
  west: [[0, 4, 4], [4, 12, 12]],
  east: [[12, 4, 4], [16, 12, 12]],
};

function model(from, to) {
  return {
    textures: { particle: 'hbm1201machine:block/pipe_anchor', all: 'hbm1201machine:block/pipe_anchor' },
    elements: [
      { from: [4, 4, 4], to: [12, 12, 12], faces: faceMap() },
      { from, to, faces: faceMap() },
    ],
  };
}
function faceMap() {
  return { north: { texture: '#all' }, east: { texture: '#all' }, south: { texture: '#all' },
    west: { texture: '#all' }, up: { texture: '#all' }, down: { texture: '#all' } };
}

for (const face of FACES) {
  fs.writeFileSync(path.join(OUT_MODEL, `pipe_anchor_${face}.json`),
    JSON.stringify(model(...STUB[face]), null, 2) + '\n');
}

for (const id of ['pipe_anchor', 'exhaust_pipe_anchor']) {
  const multipart = FACES.map((face) => ({
    when: { facing: face },
    apply: { model: `hbm1201machine:block/pipe_anchor_${face}` },
  }));
  fs.writeFileSync(path.join(OUT_BS, `${id}.json`),
    JSON.stringify({ multipart }, null, 2) + '\n');
  fs.writeFileSync(path.join(OUT_ITEM, `${id}.json`), JSON.stringify({
    parent: 'minecraft:item/generated',
    textures: { layer0: 'hbm1201machine:block/pipe_anchor' },
  }, null, 2) + '\n');
}
console.log('anchors: 6 facing models + 2 blockstates/items');
