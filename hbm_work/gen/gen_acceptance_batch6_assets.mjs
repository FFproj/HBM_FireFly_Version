#!/usr/bin/env node
// Batch 1096: rock mill model/port/footprint assets.
// - render/machines/machine_rockmill.json: static groups Wheel/Frame/Base, so the block model
//   uses the pre-split grouped path (models/machines/static/machine_rockmill.obj) instead of the
//   whole multi-group OBJ path.
// - blockstates/machine_rockmill.json: old RenderRockMill yaw map (north 0 / east 90 / south 180
//   / west 270). The old preview used the standard map, which was 180 degrees off.
// - machine_part_machine_rockmill: blockstate/model/item for the 5x3x5 manual shell.
// Run: node hbm_work/gen/gen_acceptance_batch6_assets.mjs && node hbm_work/gen/gen_group_models.mjs machine_rockmill
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const write = (f, s) => { fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, s.endsWith('\n') ? s : s + '\n'); };
const writeJson = (f, o) => write(f, JSON.stringify(o, null, 2));

writeJson(path.join(RES, 'render/machines/machine_rockmill.json'), {
  schema_version: 1,
  machine: 'hbm1201machine:machine_rockmill',
  backend: 'STATIC',
  model: 'hbm1201machine:models/machines/rockmill.obj',
  anchor: 'MASTER',
  materials: {
    hbm: {
      texture: 'hbm1201machine:block/rockmill',
      render_type: 'cutout',
      cull: true
    }
  },
  static_groups: ['Wheel', 'Frame', 'Base'],
  animated_groups: [],
  item_model: 'hbm1201machine:models/item/machine_rockmill.json',
  item_pose: {
    pose: 'static',
    groups: 'all'
  }
});

// Old RenderRockMill: metadata 2(N)/4(W)/3(S)/5(E) yaw 0/90/180/270 -> blockstate y = -yaw.
const ROCKMILL_Y = { north: 0, east: 90, south: 180, west: 270 };
writeJson(path.join(RES, 'blockstates/machine_rockmill.json'), {
  variants: Object.fromEntries(Object.entries(ROCKMILL_Y).map(([facing, y]) => [
    `facing=${facing}`, { model: 'hbm1201machine:block/machine_rockmill', y }
  ]))
});

const partName = 'machine_part_machine_rockmill';
const textureId = 'hbm1201machine:block/rockmill';
writeJson(path.join(RES, `blockstates/${partName}.json`), {
  variants: {
    'facing=north': { model: `hbm1201machine:block/${partName}`, y: 180 },
    'facing=east': { model: `hbm1201machine:block/${partName}`, y: 270 },
    'facing=south': { model: `hbm1201machine:block/${partName}`, y: 0 },
    'facing=west': { model: `hbm1201machine:block/${partName}`, y: 90 }
  }
});
writeJson(path.join(RES, `models/block/${partName}.json`), {
  textures: { particle: textureId }
});
writeJson(path.join(RES, `models/item/${partName}.json`), {
  parent: 'minecraft:block/cube_all',
  textures: { all: textureId }
});

execFileSync(process.execPath, [path.join(ROOT, 'hbm_work/gen/gen_group_models.mjs'), 'machine_rockmill'],
  { stdio: 'inherit' });
console.log('batch 1096 rockmill assets generated');
