#!/usr/bin/env node
// Batch 1048: collision shell assets for the four 1047 machines
// (supercomputer / bigasstank / annihilator / soldering station).
// The shell cells are added in ManualSliceManifests.java; the part blocks need the same
// textures-only block model / cube_all item model / four-facing blockstate as the other
// manual shells (zirnox, exposure_chamber, ...).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const write = (f, s) => { fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, s.endsWith('\n') ? s : s + '\n'); };
const writeJson = (f, o) => write(f, JSON.stringify(o, null, 2));

const MACHINES = {
  machine_supercomputer: 'supercomputer',
  machine_bigasstank: 'bigasstank',
  machine_annihilator: 'annihilator',
  machine_soldering_station: 'machine_soldering_station'
};

const FACING_Y = { north: 180, east: 270, south: 0, west: 90 };

for (const [machine, texture] of Object.entries(MACHINES)) {
  const textureId = `hbm1201machine:block/${texture}`;
  const texFile = path.join(RES, `textures/block/${texture}.png`);
  if (!fs.existsSync(texFile)) throw new Error(`missing texture ${texFile}`);
  const partName = `machine_part_${machine}`;
  const variants = {};
  for (const [facing, y] of Object.entries(FACING_Y)) {
    variants[`facing=${facing}`] = { model: `hbm1201machine:block/${partName}`, y };
  }
  writeJson(path.join(RES, `blockstates/${partName}.json`), { variants });
  writeJson(path.join(RES, `models/block/${partName}.json`), {
    textures: { particle: textureId }
  });
  writeJson(path.join(RES, `models/item/${partName}.json`), {
    parent: 'minecraft:block/cube_all',
    textures: { all: textureId }
  });
}

console.log('batch 1048 shell part assets generated');
