#!/usr/bin/env node
// Dry-run of FluidTankSurfaceController.resolve() over the whole legacy fluid table:
//   antimatter | corrosiveRating > 50        -> tank_danger.png
//   otherwise tank_<name>.png when present   -> named sheet
//   otherwise                                -> tank_none.png x fluid tint
//   foreign / unregistered fluid             -> tank_none.png x fluid tint
// Usage: node hbm_work/gen/check_tank_surfaces.mjs [--all]
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const FLUID_DATA = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/fluid/FluidData.java');
const TEX_DIR = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/models/tank');

const ANTIMATTER = 1 << 5;
const present = new Set(fs.readdirSync(TEX_DIR));

const rows = [];
for (const match of fs.readFileSync(FLUID_DATA, 'utf8').matchAll(/new FluidInfo\(([^)]*)\)/g)) {
  const args = match[1].split(',').map((arg) => arg.trim());
  rows.push({ id: args[0].replace(/"/g, ''), name: args[1].replace(/"/g, ''), traits: args[4], corrosive: args[8] });
}

const buckets = { danger: [], named: [], none: [] };
for (const row of rows) {
  const antimatter = /ANTIMATTER|AMAT\b/.test(row.traits);
  const corrosive = Number(row.corrosive);
  if (antimatter || corrosive > 50) {
    buckets.danger.push(row);
    if (!present.has('tank_danger.png')) console.log(`  FAIL tank_danger.png missing`);
    continue;
  }
  const file = `tank_${row.name.toLowerCase()}.png`;
  if (present.has(file)) buckets.named.push(row);
  else buckets.none.push({ ...row, file });
}

console.log(`fluids=${rows.length} danger=${buckets.danger.length} named=${buckets.named.length} none=${buckets.none.length}`);
console.log('danger:', buckets.danger.map((row) => row.id).join(', '));
console.log('tank_none x tint:', buckets.none.map((row) => `${row.id} (${row.file})`).join(', '));
if (!present.has('tank_none.png')) console.log('  FAIL tank_none.png missing');
