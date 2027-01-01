// Full-cube gauge / paintable duct and cable models.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(process.argv[2] ?? '.');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const OUT_MODEL = path.join(RES, 'models/block');
const OUT_ITEM = path.join(RES, 'models/item');
const OUT_BS = path.join(RES, 'blockstates');

const BLOCKS = [
  ['fluid_duct_gauge', 'pipe_gauge'],
  ['fluid_duct_paintable', 'fluid_duct_paintable'],
  ['red_cable_gauge', 'cable_gauge'],
  ['red_cable_paintable', 'red_cable_base'],
];

for (const [id, texture] of BLOCKS) {
  const model = {
    parent: 'minecraft:block/cube_all',
    textures: { all: `hbm1201machine:block/${texture}` },
  };
  fs.writeFileSync(path.join(OUT_MODEL, `${id}.json`), JSON.stringify(model, null, 2) + '\n');
  fs.writeFileSync(path.join(OUT_BS, `${id}.json`), JSON.stringify({
    multipart: [{ apply: { model: `hbm1201machine:block/${id}` } }],
  }, null, 2) + '\n');
  fs.writeFileSync(path.join(OUT_ITEM, `${id}.json`), JSON.stringify({
    parent: 'minecraft:item/generated',
    textures: { layer0: `hbm1201machine:block/${texture}` },
  }, null, 2) + '\n');
}
console.log('gauge/paintable: 4 cube models/blockstates/items');
